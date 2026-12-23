package com.melonhu.indexrecord.plugin.parser

import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.ParcelFileDescriptor
import android.os.Process
import android.util.Log
import com.google.gson.Gson
import com.melonhu.indexrecord.plugin.api.PluginItemResultDto
import com.melonhu.indexrecord.plugin.api.PluginParseBatchRequestDto
import com.melonhu.indexrecord.plugin.api.PluginParseBatchResponseDto
import com.melonhu.indexrecord.plugin.api.PluginProtocol
import com.melonhu.indexrecord.plugin.api.PluginRawItemDto
import com.melonhu.indexrecord.plugin.ipc.IPluginParserService
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import java.io.File
import java.io.FileInputStream
import java.nio.charset.StandardCharsets
import java.util.Base64
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

data class RawCaptureItem(
    val rawId: Long,
    val url: String,
    val cleanUrl: String,
    val hostApp: String,
    val contentType: String,
    val timestamp: Long,
    val payloadBytes: ByteArray
) {
    fun payloadUtf8(): String = String(payloadBytes, StandardCharsets.UTF_8)
}

data class ParseContext(
    val pluginId: String,
    val settings: Map<String, String>
)

/**
 * Process-level holder for this plugin's own LSPosed service binding so it can report
 * accurate framework & scope status back to the host app's Plugin Manager UI.
 */
object PluginXposedMonitor {
    private val initialized = AtomicBoolean(false)
    private val firstBindLatch = CountDownLatch(1)

    @Volatile
    var boundService: XposedService? = null
        private set

    fun init() {
        if (!initialized.compareAndSet(false, true)) return
        try {
            XposedServiceHelper.registerListener(object : XposedServiceHelper.OnServiceListener {
                override fun onServiceBind(service: XposedService) {
                    boundService = service
                    firstBindLatch.countDown()
                }

                override fun onServiceDied(service: XposedService) {
                    if (boundService === service) boundService = null
                }
            })
        } catch (_: Throwable) {
            firstBindLatch.countDown()
        }
    }

    fun awaitService(timeoutMs: Long = 450L): XposedService? {
        init()
        boundService?.let { return it }
        try {
            firstBindLatch.await(timeoutMs, TimeUnit.MILLISECONDS)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
        return boundService
    }
}

/**
 * Base AIDL service for Index Record plugins.
 * Handles calling-UID authorization, PFD large-payload transfer, and LSPosed runtime status.
 */
abstract class PluginParserService : Service() {
    companion object {
        private const val TAG = "PluginParserService"
    }

    protected val gson = Gson()

    override fun onCreate() {
        super.onCreate()
        PluginXposedMonitor.init()
    }

    open fun prepareBatch(items: List<RawCaptureItem>, ctx: ParseContext) {}

    abstract fun parseItem(item: RawCaptureItem, ctx: ParseContext): PluginItemResultDto

    open fun parseBatchItems(items: List<RawCaptureItem>, ctx: ParseContext): List<PluginItemResultDto> {
        prepareBatch(items, ctx)
        return items.map { item ->
            try {
                parseItem(item, ctx)
            } catch (e: Exception) {
                Log.e(TAG, "parseItem failed for rawId=${item.rawId}", e)
                PluginItemResultDto.failure(item.rawId, "plugin.parse", e.message ?: e.javaClass.simpleName)
            }
        }
    }

    /**
     * Pure-JDK-signature entrypoint (String + Map<String, ByteArray> -> String) enabling
     * isolated PathClassLoader invocation inside the host app on ROMs (MIUI/HyperOS/ColorOS)
     * whose WakePathChecker blocks cross-app bindService() without manual AutoStart permission.
     */
    fun invokeParseBatchInProcess(requestJson: String, payloads: Map<String, ByteArray>): String {
        val reqDto = gson.fromJson(requestJson, PluginParseBatchRequestDto::class.java)
            ?: PluginParseBatchRequestDto()
        val items = reqDto.items.map { wire ->
            val bytes = when {
                !wire.pfdKey.isNullOrEmpty() -> payloads[wire.pfdKey] ?: ByteArray(0)
                !wire.inlinePayloadBase64.isNullOrEmpty() -> Base64.getDecoder().decode(wire.inlinePayloadBase64)
                else -> ByteArray(0)
            }
            RawCaptureItem(
                rawId = wire.rawId,
                url = wire.url,
                cleanUrl = wire.cleanUrl.ifBlank { wire.url.substringBefore("?") },
                hostApp = wire.hostApp,
                contentType = wire.contentType,
                timestamp = wire.timestamp,
                payloadBytes = bytes
            )
        }
        val results = parseBatchItems(items, ParseContext(reqDto.pluginId, reqDto.settings))
        return gson.toJson(
            PluginParseBatchResponseDto(
                protocolVersion = PluginProtocol.PROTOCOL_VERSION,
                results = results
            )
        )
    }

    private fun enforceHostCaller() {
        val uid = Binder.getCallingUid()
        if (uid == Process.myUid()) return
        val pkgs = packageManager.getPackagesForUid(uid).orEmpty()
        if (PluginProtocol.HOST_PACKAGE !in pkgs) {
            throw SecurityException("Caller UID $uid is not ${PluginProtocol.HOST_PACKAGE}")
        }
    }

    private val binder = object : IPluginParserService.Stub() {
        override fun getRuntimeStatus(): Bundle {
            enforceHostCaller()
            val svc = PluginXposedMonitor.awaitService(450L)
            return Bundle().apply {
                if (svc != null) {
                    putBoolean(PluginProtocol.KEY_LSPOSED_ACTIVE, true)
                    putString(PluginProtocol.KEY_LSPOSED_FRAMEWORK, runCatching { svc.frameworkName }.getOrNull() ?: "LSPosed")
                    putString(PluginProtocol.KEY_LSPOSED_VERSION, runCatching { svc.frameworkVersion }.getOrNull())
                    val scopes = ArrayList(runCatching { svc.scope?.toList() }.getOrNull().orEmpty())
                    putStringArrayList(PluginProtocol.KEY_ACTIVE_SCOPES, scopes)
                } else {
                    putBoolean(PluginProtocol.KEY_LSPOSED_ACTIVE, false)
                }
            }
        }

        override fun prepareBatch(request: Bundle?): Bundle {
            enforceHostCaller()
            if (request == null) return Bundle()
            val (ctx, items) = decodeRequest(request)
            this@PluginParserService.prepareBatch(items, ctx)
            return Bundle().apply { putInt(PluginProtocol.KEY_PROTOCOL_VERSION, PluginProtocol.PROTOCOL_VERSION) }
        }

        override fun parseBatch(request: Bundle?): Bundle {
            enforceHostCaller()
            if (request == null) return Bundle()
            val (ctx, items) = decodeRequest(request)
            val results = parseBatchItems(items, ctx)
            val response = PluginParseBatchResponseDto(
                protocolVersion = PluginProtocol.PROTOCOL_VERSION,
                results = results
            )
            return encodeResponse(response)
        }
    }

    private val recentResponsePfds = java.util.concurrent.ConcurrentLinkedQueue<ParcelFileDescriptor>()

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onDestroy() {
        while (true) {
            val pfd = recentResponsePfds.poll() ?: break
            runCatching { pfd.close() }
        }
        super.onDestroy()
    }

    private fun readBoundedPfd(pfd: ParcelFileDescriptor, maxBytes: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        FileInputStream(pfd.fileDescriptor).use { input ->
            val buf = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val n = input.read(buf)
                if (n == -1) break
                total += n
                if (total > maxBytes) {
                    throw java.io.IOException("Incoming PFD payload exceeds $maxBytes bytes")
                }
                out.write(buf, 0, n)
            }
        }
        return out.toByteArray()
    }

    @Suppress("DEPRECATION")
    private fun decodeRequest(request: Bundle): Pair<ParseContext, List<RawCaptureItem>> {
        request.classLoader = classLoader
        val reqJson = request.getString(PluginProtocol.KEY_REQUEST_JSON).orEmpty()
        val reqDto = gson.fromJson(reqJson, PluginParseBatchRequestDto::class.java)
            ?: PluginParseBatchRequestDto()
        val pfdBundle = request.getBundle(PluginProtocol.KEY_PAYLOAD_PFDS)
        pfdBundle?.classLoader = classLoader

        val items = reqDto.items.map { wire: PluginRawItemDto ->
            val bytes = when {
                !wire.inlinePayloadBase64.isNullOrEmpty() -> Base64.getDecoder().decode(wire.inlinePayloadBase64)
                !wire.pfdKey.isNullOrEmpty() && pfdBundle != null -> {
                    val pfd = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pfdBundle.getParcelable(wire.pfdKey, ParcelFileDescriptor::class.java)
                    } else {
                        pfdBundle.getParcelable(wire.pfdKey)
                    }
                    pfd?.use { readBoundedPfd(it, PluginProtocol.MAX_SINGLE_PAYLOAD_BYTES) } ?: ByteArray(0)
                }
                else -> ByteArray(0)
            }
            RawCaptureItem(
                rawId = wire.rawId,
                url = wire.url,
                cleanUrl = wire.cleanUrl.ifBlank { wire.url.substringBefore("?") },
                hostApp = wire.hostApp,
                contentType = wire.contentType,
                timestamp = wire.timestamp,
                payloadBytes = bytes
            )
        }
        return ParseContext(reqDto.pluginId, reqDto.settings) to items
    }

    private fun encodeResponse(response: PluginParseBatchResponseDto): Bundle {
        // Reclaim older response PFDs (Binder has already dup'd previous replies during transact).
        while (recentResponsePfds.size > 4) {
            runCatching { recentResponsePfds.poll()?.close() }
        }
        val json = gson.toJson(response)
        val bytes = json.toByteArray(StandardCharsets.UTF_8)
        return Bundle().apply {
            putInt(PluginProtocol.KEY_PROTOCOL_VERSION, PluginProtocol.PROTOCOL_VERSION)
            if (bytes.size <= PluginProtocol.MAX_INLINE_RESPONSE_BYTES) {
                putString(PluginProtocol.KEY_RESPONSE_JSON, json)
            } else {
                val dir = File(cacheDir, "ipc_resp").apply { mkdirs() }
                // Clean old response files opportunistically
                dir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 60_000L }?.forEach { it.delete() }
                val file = File(dir, "resp_${UUID.randomUUID()}.json")
                file.writeBytes(bytes)
                val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                recentResponsePfds.add(pfd)
                putParcelable(PluginProtocol.KEY_RESPONSE_PFD, pfd)
            }
        }
    }
}

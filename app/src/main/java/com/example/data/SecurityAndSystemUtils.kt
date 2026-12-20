package com.example.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Environment
import android.os.StatFs
import android.util.Base64
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.Executors
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.pow

object SecurityAndSystemUtils {

    data class StorageInfo(
        val totalGb: Float,
        val availableGb: Float,
        val usedPct: Int,
        val appCacheMb: Float
    )

    fun getStorageInfo(context: Context): StorageInfo {
        val stat = StatFs(Environment.getDataDirectory().path)
        val totalBytes = stat.blockCountLong * stat.blockSizeLong
        val availBytes = stat.availableBlocksLong * stat.blockSizeLong
        val usedBytes = (totalBytes - availBytes).coerceAtLeast(0L)
        val gb = 1024f * 1024f * 1024f
        val mb = 1024f * 1024f
        val cacheBytes = dirSizeBytes(context.cacheDir) + (context.externalCacheDir?.let { dirSizeBytes(it) } ?: 0L)
        return StorageInfo(
            totalGb = totalBytes / gb,
            availableGb = availBytes / gb,
            usedPct = if (totalBytes > 0) ((usedBytes * 100L) / totalBytes).toInt() else 0,
            appCacheMb = cacheBytes / mb
        )
    }

    fun clearAppCache(context: Context): Float {
        val before = dirSizeBytes(context.cacheDir) + (context.externalCacheDir?.let { dirSizeBytes(it) } ?: 0L)
        deleteChildren(context.cacheDir)
        context.externalCacheDir?.let { deleteChildren(it) }
        val after = dirSizeBytes(context.cacheDir) + (context.externalCacheDir?.let { dirSizeBytes(it) } ?: 0L)
        return ((before - after).coerceAtLeast(0L)) / (1024f * 1024f)
    }

    private fun dirSizeBytes(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        var size = 0L
        dir.listFiles()?.forEach { f ->
            size += if (f.isDirectory) dirSizeBytes(f) else f.length()
        }
        return size
    }

    private fun deleteChildren(dir: File?) {
        dir?.listFiles()?.forEach { it.deleteRecursively() }
    }

    fun isShizukuInstalled(context: Context): Boolean {
        return try {
            context.packageManager.getPackageInfo("moe.shizuku.privileged.api", PackageManager.GET_ACTIVITIES)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun readFromClipboard(context: Context): String {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return ""
        val clip = cm.primaryClip ?: return ""
        return if (clip.itemCount > 0) clip.getItemAt(0).coerceToText(context).toString() else ""
    }

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun hashPin(pin: String, salt: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun generateTotpCode(base32Secret: String, timeSeconds: Long = System.currentTimeMillis() / 1000L): Pair<String, Int> {
        val key = decodeBase32(base32Secret)
        if (key.isEmpty()) return "000000" to 30
        val timeStep = 30L
        val counter = timeSeconds / timeStep
        val remaining = (timeStep - (timeSeconds % timeStep)).toInt()
        val data = ByteBuffer.allocate(8).putLong(counter).array()
        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec(key, "HmacSHA1"))
        val hash = mac.doFinal(data)
        val offset = hash.last().toInt() and 0x0F
        val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
            ((hash[offset + 1].toInt() and 0xFF) shl 16) or
            ((hash[offset + 2].toInt() and 0xFF) shl 8) or
            (hash[offset + 3].toInt() and 0xFF)
        val otp = binary % 10.0.pow(6).toInt()
        return otp.toString().padStart(6, '0') to remaining
    }

    fun generateBase32Secret(): String {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
        val random = SecureRandom()
        return (1..16).map { alphabet[random.nextInt(alphabet.length)] }.joinToString("")
    }

    private fun decodeBase32(input: String): ByteArray {
        val clean = input.uppercase().replace("=", "").filter { it in 'A'..'Z' || it in '2'..'7' }
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
        val out = mutableListOf<Byte>()
        var buffer = 0
        var bitsLeft = 0
        for (c in clean) {
            val valIdx = alphabet.indexOf(c)
            if (valIdx < 0) continue
            buffer = (buffer shl 5) or valIdx
            bitsLeft += 5
            if (bitsLeft >= 8) {
                out.add(((buffer shr (bitsLeft - 8)) and 0xFF).toByte())
                bitsLeft -= 8
            }
        }
        return out.toByteArray()
    }

    private val proxyExecutor by lazy { Executors.newSingleThreadExecutor() }
    @Volatile private var proxyOverrideApplied = false

    fun applyWebViewProxy(host: String, port: Int, protocol: ProxyProtocol, onDone: (Boolean, String) -> Unit) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            onDone(false, "ProxyOverride no soportado en esta versión de WebView; usa el comando Shizuku.")
            return
        }
        val scheme = if (protocol == ProxyProtocol.SOCKS5) "socks5" else "http"
        val config = ProxyConfig.Builder()
            .addProxyRule("$scheme://$host:$port")
            .addDirect()
            .build()
        runCatching {
            ProxyController.getInstance().setProxyOverride(config, proxyExecutor) {
                proxyOverrideApplied = true
                onDone(true, "Proxy $scheme://$host:$port aplicado al motor WebView.")
            }
        }.onFailure {
            onDone(false, "No se pudo aplicar proxy: ${it.message}")
        }
    }

    fun clearWebViewProxy(onDone: (Boolean, String) -> Unit) {
        if (!proxyOverrideApplied) {
            onDone(true, "Conexión directa activa.")
            return
        }
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            onDone(false, "WebView ProxyOverride no disponible.")
            return
        }
        runCatching {
            ProxyController.getInstance().clearProxyOverride(proxyExecutor) {
                proxyOverrideApplied = false
                onDone(true, "Proxy WebView restaurado a conexión directa.")
            }
        }.onFailure {
            onDone(false, "No se pudo limpiar proxy: ${it.message}")
        }
    }

    fun encodeTouchProfile(profile: TouchProfile): String {
        val obj = JSONObject()
        obj.put("n", profile.name)
        obj.put("jx", profile.joystickX)
        obj.put("jy", profile.joystickY)
        val arr = JSONArray()
        profile.buttons.forEach { b ->
            arr.put(JSONObject().apply {
                put("i", b.id)
                put("l", b.label)
                put("x", b.xPct)
                put("y", b.yPct)
                put("c", b.colorHex)
            })
        }
        obj.put("b", arr)
        return "VC-" + Base64.encodeToString(obj.toString().toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    }

    fun decodeTouchProfile(code: String): TouchProfile? {
        return runCatching {
            val clean = code.trim().removePrefix("VC-")
            val raw = String(Base64.decode(clean, Base64.DEFAULT), Charsets.UTF_8)
            val obj = JSONObject(raw)
            val btns = mutableListOf<TouchButtonConfig>()
            val arr = obj.optJSONArray("b")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val b = arr.getJSONObject(i)
                    btns.add(
                        TouchButtonConfig(
                            id = b.getString("i"),
                            label = b.getString("l"),
                            xPct = b.getDouble("x").toFloat().coerceIn(0.05f, 0.95f),
                            yPct = b.getDouble("y").toFloat().coerceIn(0.10f, 0.92f),
                            colorHex = b.optString("c", "#00E5FF")
                        )
                    )
                }
            }
            TouchProfile(
                name = obj.optString("n", "Perfil Importado"),
                joystickX = obj.optDouble("jx", 0.16).toFloat().coerceIn(0.08f, 0.85f),
                joystickY = obj.optDouble("jy", 0.72).toFloat().coerceIn(0.20f, 0.90f),
                buttons = if (btns.isNotEmpty()) btns else TouchProfile().buttons
            )
        }.getOrNull()
    }

    fun encodeMacroSteps(steps: List<MacroStep>): String {
        val arr = JSONArray()
        steps.forEach { s ->
            arr.put(JSONObject().apply {
                put("action", s.action)
                put("xPct", s.xPct)
                put("yPct", s.yPct)
                put("delayMs", s.delayMs)
            })
        }
        return arr.toString()
    }

    fun decodeMacroSteps(json: String): List<MacroStep> {
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                MacroStep(
                    action = o.optString("action", "TAP"),
                    xPct = o.optDouble("xPct", 0.5).toFloat(),
                    yPct = o.optDouble("yPct", 0.5).toFloat(),
                    delayMs = o.optLong("delayMs", 800L)
                )
            }
        }.getOrDefault(emptyList())
    }
}

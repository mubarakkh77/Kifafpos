package com.example.util

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import com.example.cloud.DEFAULT_KIFAF_COMPANY_ID
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class IntercomCallDto(
    val id: String,
    val senderName: String,
    val senderRole: String,
    val targetRole: String,
    val targetName: String,
    val message: String,
    val orderRef: String = "",
    val audioB64: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val dateIso: String = "",
    val isReply: Boolean = false
)

object IntercomManager {
    private const val PREFS_NAME = "kifaf_intercom_prefs"
    private const val KEY_CALLS = "intercom_calls_json"
    private const val KEY_PHONES = "intercom_phones_json"

    private var activeRecorder: MediaRecorder? = null
    private var recordingFile: File? = null
    private var activePlayer: MediaPlayer? = null

    private fun scopeSuffix(companyId: String): String {
        val clean = companyId.trim().ifBlank { "default" }
        return clean.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
    }

    private fun callsKey(companyId: String): String = "calls_${scopeSuffix(companyId)}"
    private fun phonesKey(companyId: String): String = "phones_${scopeSuffix(companyId)}"
    private fun allowLegacyFallback(companyId: String): Boolean =
        companyId.trim() == DEFAULT_KIFAF_COMPANY_ID

    fun loadCalls(context: Context, companyId: String = "default"): List<IntercomCallDto> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(callsKey(companyId), null)
            ?: if (allowLegacyFallback(companyId)) prefs.getString(KEY_CALLS, null) else null
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").trim()
                    if (id.isEmpty()) continue
                    add(
                        IntercomCallDto(
                            id = id,
                            senderName = o.optString("senderName", "Staff"),
                            senderRole = o.optString("senderRole", "front_desk"),
                            targetRole = o.optString("targetRole", "cutting_master"),
                            targetName = o.optString("targetName", "Cutting Master"),
                            message = o.optString("message", "Calling"),
                            orderRef = o.optString("orderRef", ""),
                            audioB64 = o.optString("audioB64", ""),
                            createdAtMillis = o.optLong("createdAtMillis", 0L),
                            dateIso = o.optString("dateIso", ""),
                            isReply = o.optBoolean("isReply", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveCalls(context: Context, list: List<IntercomCallDto>, companyId: String = "default") {
        val arr = JSONArray()
        list.take(30).forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("senderName", c.senderName)
                    put("senderRole", c.senderRole)
                    put("targetRole", c.targetRole)
                    put("targetName", c.targetName)
                    put("message", c.message)
                    put("orderRef", c.orderRef)
                    put("audioB64", c.audioB64)
                    put("createdAtMillis", c.createdAtMillis)
                    put("dateIso", c.dateIso)
                    put("isReply", c.isReply)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(callsKey(companyId), arr.toString())
            .apply()
    }

    fun loadPhones(context: Context, companyId: String = "default"): Map<String, String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(phonesKey(companyId), null)
            ?: if (allowLegacyFallback(companyId)) prefs.getString(KEY_PHONES, null) else null
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { k ->
                    val v = obj.optString(k).trim()
                    if (v.isNotEmpty()) put(k, v)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun savePhone(
        context: Context,
        key: String,
        phone: String,
        companyId: String = "default"
    ) {
        val current = loadPhones(context, companyId).toMutableMap()
        val clean = phone.trim()
        if (clean.isEmpty()) current.remove(key) else current[key] = clean
        val obj = JSONObject()
        current.forEach { (k, v) -> obj.put(k, v) }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(phonesKey(companyId), obj.toString())
            .apply()
    }

    fun startRecording(context: Context): Boolean {
        cancelRecording()
        return runCatching {
            val outFile = File(context.cacheDir, "ic_rec_${System.currentTimeMillis()}.m4a")
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioChannels(1)
                setAudioSamplingRate(12000)
                setAudioEncodingBitRate(14000)
                setMaxDuration(11_000)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            activeRecorder = rec
            recordingFile = outFile
            true
        }.getOrDefault(false)
    }

    fun stopRecordingToDataUri(): String? {
        val rec = activeRecorder
        val file = recordingFile
        activeRecorder = null
        recordingFile = null
        if (rec == null || file == null) return null
        return runCatching {
            runCatching { rec.stop() }
            runCatching { rec.release() }
            if (!file.exists() || file.length() < 250L) {
                file.delete()
                return@runCatching null
            }
            val bytes = file.readBytes()
            file.delete()
            if (bytes.size > 34_000) {
                // Keep well under Google Sheets 50k char cell cap
                return@runCatching null
            }
            "data:audio/mp4;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        }.getOrNull()
    }

    fun cancelRecording() {
        runCatching { activeRecorder?.stop() }
        runCatching { activeRecorder?.release() }
        activeRecorder = null
        runCatching { recordingFile?.delete() }
        recordingFile = null
    }

    fun playAudio(context: Context, audioB64: String, onFinished: () -> Unit): Boolean {
        stopPlayback()
        if (audioB64.isBlank()) return false
        return runCatching {
            val ext = when {
                audioB64.contains("audio/webm", ignoreCase = true) -> ".webm"
                audioB64.contains("audio/ogg", ignoreCase = true) -> ".ogg"
                audioB64.contains("audio/wav", ignoreCase = true) -> ".wav"
                else -> ".m4a"
            }
            val rawB64 = audioB64.substringAfter("base64,", audioB64).trim()
            val bytes = Base64.decode(rawB64, Base64.DEFAULT)
            val tmp = File(context.cacheDir, "ic_play_${System.currentTimeMillis()}$ext")
            tmp.writeBytes(bytes)
            val mp = MediaPlayer().apply {
                setDataSource(tmp.absolutePath)
                setOnCompletionListener {
                    stopPlayback()
                    runCatching { tmp.delete() }
                    onFinished()
                }
                setOnErrorListener { _, _, _ ->
                    stopPlayback()
                    runCatching { tmp.delete() }
                    onFinished()
                    true
                }
                prepare()
                start()
            }
            activePlayer = mp
            true
        }.getOrElse {
            onFinished()
            false
        }
    }

    fun stopPlayback() {
        runCatching { activePlayer?.stop() }
        runCatching { activePlayer?.release() }
        activePlayer = null
    }
}

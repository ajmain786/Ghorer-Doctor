package com.example.utils

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import android.widget.Toast
import java.io.File
import java.util.Locale

class VoiceHelper(private val context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var onSpeechStatusChanged: ((Boolean) -> Unit)? = null
    private var onProgressCallback: ((Float) -> Unit)? = null

    init {
        tts = TextToSpeech(context.applicationContext, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val localeBnIn = Locale("bn", "IN")
            var result = tts?.setLanguage(localeBnIn)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                val localeBnBd = Locale("bn", "BD")
                result = tts?.setLanguage(localeBnBd)
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    val localeBn = Locale("bn")
                    result = tts?.setLanguage(localeBn)
                    if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                        Log.e("VoiceHelper", "Bengali language is not supported on this device.")
                    } else {
                        isInitialized = true
                    }
                } else {
                    isInitialized = true
                }
            } else {
                isInitialized = true
            }

            // Attempt to find a high-quality female Indian/Bengali voice to sound warm and charming
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                tts?.voices?.forEach { voice ->
                    if (voice.locale.language == "bn") {
                        val voiceName = voice.name.lowercase()
                        // Prioritize local Indian female voices (e.g. bn-in-x-e-local, etc.)
                        if (voiceName.contains("in") && (voiceName.contains("female") || voiceName.contains("f-") || voiceName.contains("local"))) {
                            tts?.voice = voice
                            Log.d("VoiceHelper", "Selected premium voice: ${voice.name}")
                            return@forEach
                        }
                    }
                }
            }

            // Set Speech Rate for a warm, cheerful, and natural young girl pace (not robotic)
            tts?.setSpeechRate(0.92f)
            // Set Pitch for a sweet, charming young female voice
            tts?.setPitch(1.22f)

            // Setup listeners
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    onSpeechStatusChanged?.invoke(true)
                }

                override fun onDone(utteranceId: String?) {
                    onSpeechStatusChanged?.invoke(false)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    onSpeechStatusChanged?.invoke(false)
                }
            })
        } else {
            Log.e("VoiceHelper", "Initialization of TTS failed.")
        }
    }

    fun speak(text: String, onStatusChanged: (Boolean) -> Unit) {
        this.onSpeechStatusChanged = onStatusChanged
        if (!isInitialized) {
            Toast.makeText(context, "ভয়েস ইঞ্জিন প্রস্তুত হচ্ছে, অনুগ্রহ করে আবার চেষ্টা করুন", Toast.LENGTH_SHORT).show()
            return
        }
        val cleanText = sanitizeBengaliText(text)
        val params = android.os.Bundle()
        params.putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "GhorerDaktarSpeech")
        tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, "GhorerDaktarSpeech")
    }

    fun stop() {
        if (tts?.isSpeaking == true) {
            tts?.stop()
            onSpeechStatusChanged?.invoke(false)
        }
    }

    fun isSpeaking(): Boolean {
        return tts?.isSpeaking == true
    }

    /**
     * Synthesizes Bengali text into an MP3 (or WAV) file and saves it directly to the device Downloads folder.
     */
    fun downloadVoiceAsMp3(text: String, fileName: String = "ডাক্তার_সিনথিয়া_পরামর্শ.mp3") {
        if (!isInitialized) {
            Toast.makeText(context, "ভয়েস ইঞ্জিন প্রস্তুত হচ্ছে, একটু অপেক্ষা করুন", Toast.LENGTH_SHORT).show()
            return
        }

        val cleanText = sanitizeBengaliText(text)
        val cacheFile = File(context.cacheDir, "temp_voice.wav")
        if (cacheFile.exists()) cacheFile.delete()

        val params = android.os.Bundle()
        params.putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "GhorerDaktarDownload")

        // Track synthesis done, then copy to public downloads
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                onSpeechStatusChanged?.invoke(true)
            }

            override fun onDone(utteranceId: String?) {
                onSpeechStatusChanged?.invoke(false)
                if (utteranceId == "GhorerDaktarDownload") {
                    saveFileToDownloads(cacheFile, fileName)
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                onSpeechStatusChanged?.invoke(false)
                Log.e("VoiceHelper", "Synthesis failed")
            }
        })

        val result = tts?.synthesizeToFile(cleanText, params, cacheFile, "GhorerDaktarDownload")
        if (result == TextToSpeech.SUCCESS) {
            Toast.makeText(context, "ডাউনলোড শুরু হয়েছে...", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "ডাউনলোড ব্যর্থ হয়েছে", Toast.LENGTH_SHORT).show()
        }
    }

    private fun saveFileToDownloads(sourceFile: File, displayName: String) {
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, "audio/mpeg")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
            if (uri != null) {
                try {
                    resolver.openOutputStream(uri)?.use { outputStream ->
                        sourceFile.inputStream().use { inputStream ->
                            inputStream.copyTo(outputStream)
                        }
                    }
                    // Show success on main thread
                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        Toast.makeText(context, "ডাউনলোড সম্পূর্ণ! ডাউনলোড ফোল্ডারে 'ডাক্তার_সিনথিয়া_পরামর্শ.mp3' নামে সংরক্ষিত হয়েছে।", Toast.LENGTH_LONG).show()
                    }
                } catch (e: Exception) {
                    Log.e("VoiceHelper", "Error saving to downloads: ${e.message}")
                }
            }
        } else {
            // Pre-Q fallback
            val targetDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val targetFile = File(targetDir, displayName)
            try {
                sourceFile.copyTo(targetFile, overwrite = true)
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    Toast.makeText(context, "ডাউনলোড সম্পূর্ণ! ডাউনলোড ফোল্ডারে সংরক্ষিত হয়েছে।", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Log.e("VoiceHelper", "Error saving to downloads: ${e.message}")
            }
        }
    }

    /**
     * Sanitizes complex medical notation so standard TTS can read it aloud elegantly in Bengali.
     */
    private fun sanitizeBengaliText(input: String): String {
        return input
            .replace("*", "")
            .replace("#", "")
            .replace("Endocrinologist", "এন্ডোক্রাইনোলজিস্ট")
            .replace("Cardiologist", "কার্ডিওলজিস্ট")
            .replace("Hematologist", "হেমাটোলজিস্ট")
            .replace("Urologist", "ইউরোলজিস্ট")
            .replace("Nephrologist", "নেফ্রোলজিস্ট")
            .replace("Neurologist", "নিউরোলজিস্ট")
            .replace("Gastroenterologist", "গ্যাস্ট্রোএন্টারোলজিস্ট")
            .replace("Pulmonologist", "পালমোনোলজিস্ট")
            .replace("Pediatrician", "পেডিয়াট্রিশিয়ান")
            .replace("Gynecologist", "গাইনোকোলজিস্ট")
            .replace("General Physician", "জেনারেল ফিজিশিয়ান")
    }

    fun shutdown() {
        tts?.shutdown()
    }
}

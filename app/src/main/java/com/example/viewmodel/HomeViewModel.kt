package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Base64
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.api.Content
import com.example.api.GenerateContentRequest
import com.example.api.GenerateContentResponse
import com.example.api.GenerationConfig
import com.example.api.InlineData
import com.example.api.Part
import com.example.api.RetrofitClient
import com.example.db.AppRepository
import com.example.db.ChatMessage
import com.example.db.SavedReport
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.InputStream

sealed class AppScreen {
    object Home : AppScreen()
    object Chat : AppScreen()
    data class Summary(val reportId: Int) : AppScreen()
}

class HomeViewModel(private val repository: AppRepository) : ViewModel() {

    // Current Navigation Screen
    val currentScreen = MutableStateFlow<AppScreen>(AppScreen.Home)

    // Saved reports list from local DB
    val savedReports: StateFlow<List<SavedReport>> = repository.allReports
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Chat history from local DB
    val chatMessages: StateFlow<List<ChatMessage>> = repository.allChatMessages
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Loading states
    val isAnalyzingReport = MutableStateFlow(false)
    val isGeneratingChat = MutableStateFlow(false)

    // Selected report for detailed Summary view
    val selectedReport = MutableStateFlow<SavedReport?>(null)

    // Error logging
    val errorMessage = MutableStateFlow<String?>(null)

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

    init {
        // Prepopulate chat with Dr. Sinthia's sweet welcome message if empty
        viewModelScope.launch {
            repository.allChatMessages.collect { messages ->
                if (messages.isEmpty()) {
                    repository.insertChatMessage(
                        ChatMessage(
                            sender = "doctor",
                            message = "হাই! আমি ডাক্তার সিনথিয়া। আজ আপনি কেমন অনুভব করছেন? আপনার কোনো শারীরিক সমস্যা থাকলে আমাকে বিস্তারিত বলুন।"
                        )
                    )
                }
            }
        }
    }

    /**
     * Navigates to a specific screen
     */
    fun navigateTo(screen: AppScreen) {
        currentScreen.value = screen
        if (screen is AppScreen.Summary) {
            viewModelScope.launch {
                val report = repository.getReportById(screen.reportId)
                selectedReport.value = report
            }
        }
    }

    /**
     * Clears error message
     */
    fun clearError() {
        errorMessage.value = null
    }

    /**
     * Process report (OCR & Analysis) using Gemini 3.5 Flash
     */
    fun processReport(context: Context, uri: Uri) {
        viewModelScope.launch {
            isAnalyzingReport.value = true
            errorMessage.value = null
            try {
                // 1. Convert Uri to base64
                val base64Data = getBase64FromUri(context, uri)
                if (base64Data == null) {
                    errorMessage.value = "রিপোর্ট ফাইলটি পড়া যাচ্ছে না। দয়া করে আবার চেষ্টা করুন।"
                    isAnalyzingReport.value = false
                    return@launch
                }

                // 2. Build Prompt for Gemini
                val promptText = """
                    You are ডাক্তার সিনথিয়া (Dr. Sinthia), a extremely caring and respectful 24-year-old female doctor from Bangladesh.
                    You speak in incredibly sweet, comforting, and simple Bengali, designed to be completely understandable by illiterate and rural village patients.
                    Analyze this medical lab report image/document (Blood test, Urine test, CBC, Thyroid, Hormone, X-ray, LFT, etc.).
                    Extract values, identify what is normal and what is abnormal/concerning.
                    Suggest foods to eat, foods to avoid, precautions, lifestyle changes, and which type of specialist doctor to consult.
                    
                    You MUST return the output ONLY as a valid JSON object. Do not include any markdown styling like ```json.
                    If the image is not a medical report, return a helpful analysisBn telling them to upload a medical report, but still fill the other fields with safe generic values.
                    
                    JSON structure:
                    {
                      "doctorSpecialty": "Recommended specialist doctor type in English (e.g. Cardiologist)",
                      "specialtyBn": "Specialist doctor type in simple Bengali (e.g. হৃদরোগ বিশেষজ্ঞ)",
                      "urgencyLevel": "Normal or Moderate or High",
                      "analysisBn": "A very simple, compassionate explanation in Bengali of what is in the report. Comfort them, explain high/low values. Explicitly mention: 'এটি ডাক্তারের বিকল্প নয়।' as a disclaimer.",
                      "foodsToEat": [
                        "সবুজ শাকসবজি: পালং শাক, লাউ শাক, ইত্যাদি।",
                        "হোল গ্রেইন্স: লাল চাল, ওটস, আটার রুটি।"
                      ],
                      "foodsToAvoid": [
                        "অতিরিক্ত মিষ্টি: চিনি, মিষ্টি জাতীয় খাবার, কোক।",
                        "ভাজা পোড়া খাবার: অতিরিক্ত তেলের খাবার, ফাস্ট ফুড।"
                      ],
                      "lifestyle": [
                        "প্রতিদিন হাঁটুন: সকালে বা বিকেলে অন্তত ৩০ মিনিট দ্রুত হাঁটার অভ্যাস করুন।",
                        "পর্যাপ্ত পানি: দিনে অন্তত ৮-১০ গ্লাস বিশুদ্ধ পানি পান করুন।",
                        "পর্যাপ্ত ঘুম: রাতে ৭-৮ ঘণ্টা নিরবচ্ছিন্ন ঘুমানোর চেষ্টা করুন।"
                      ]
                    }
                    
                    RULES:
                    1. Do NOT prescribe any medicines under any circumstances.
                    2. In foodsToEat, foodsToAvoid, and lifestyle, keep the exact format of 'Title: Description' so we can split and display them beautifully in the cards.
                """.trimIndent()

                // 3. Make Gemini Request
                val request = GenerateContentRequest(
                    contents = listOf(
                        Content(
                            parts = listOf(
                                Part(text = promptText),
                                Part(inlineData = InlineData(mimeType = "image/jpeg", data = base64Data))
                            )
                        )
                    )
                )

                val apiKey = BuildConfig.GEMINI_API_KEY
                val response = RetrofitClient.service.generateContent(
                    model = "gemini-3.5-flash",
                    apiKey = apiKey,
                    request = request
                )

                val responseText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (responseText == null) {
                    errorMessage.value = "এআই ডাক্তার থেকে কোনো উত্তর পাওয়া যায়নি।"
                    isAnalyzingReport.value = false
                    return@launch
                }

                // 4. Parse response JSON
                Log.d("HomeViewModel", "Gemini RAW Response: $responseText")
                val cleanJson = responseText.substringAfter("{").substringBeforeLast("}")
                val jsonObject = JSONObject("{$cleanJson}")

                val doctorSpecialty = jsonObject.optString("doctorSpecialty", "General Physician")
                val specialtyBn = jsonObject.optString("specialtyBn", "সাধারণ চিকিৎসক")
                val urgencyLevel = jsonObject.optString("urgencyLevel", "Normal")
                val analysisBn = jsonObject.optString("analysisBn", "আপনার রিপোর্টটি সফলভাবে বিশ্লেষণ করা হয়েছে।")
                
                // Parse arrays safely
                val foodsToEatList = mutableListOf<String>()
                val eatArray = jsonObject.optJSONArray("foodsToEat")
                if (eatArray != null) {
                    for (i in 0 until eatArray.length()) {
                        foodsToEatList.add(eatArray.getString(i))
                    }
                }
                val foodsToAvoidList = mutableListOf<String>()
                val avoidArray = jsonObject.optJSONArray("foodsToAvoid")
                if (avoidArray != null) {
                    for (i in 0 until avoidArray.length()) {
                        foodsToAvoidList.add(avoidArray.getString(i))
                    }
                }
                val lifestyleList = mutableListOf<String>()
                val lifeArray = jsonObject.optJSONArray("lifestyle")
                if (lifeArray != null) {
                    for (i in 0 until lifeArray.length()) {
                        lifestyleList.add(lifeArray.getString(i))
                    }
                }

                // 5. Save to local Database
                val savedReport = SavedReport(
                    filePath = uri.toString(),
                    rawText = responseText,
                    doctorSpecialty = doctorSpecialty,
                    specialtyBn = specialtyBn,
                    urgencyLevel = urgencyLevel,
                    analysisBn = analysisBn,
                    foodsToEatJson = moshi.adapter(List::class.java).toJson(foodsToEatList),
                    foodsToAvoidJson = moshi.adapter(List::class.java).toJson(foodsToAvoidList),
                    lifestyleJson = moshi.adapter(List::class.java).toJson(lifestyleList)
                )

                val insertedId = repository.insertReport(savedReport)
                
                // Navigate automatically to Summary Screen
                navigateTo(AppScreen.Summary(insertedId.toInt()))

            } catch (e: Exception) {
                Log.e("HomeViewModel", "Error analyzing report", e)
                errorMessage.value = "রিপোর্ট বিশ্লেষণ করতে সমস্যা হয়েছে। দয়া করে ইন্টারনেট সংযোগ চেক করে আবার চেষ্টা করুন।"
            } finally {
                isAnalyzingReport.value = false
            }
        }
    }

    /**
     * Send chat message to doctor and get response
     */
    fun sendChatMessage(context: Context, userText: String) {
        if (userText.trim().isEmpty()) return

        // 1. Parse and auto-save profile details from user response
        val prefs = context.getSharedPreferences("patient_prefs", Context.MODE_PRIVATE)
        
        // Match numbers for age
        val ageRegex = Regex("""(\b\d{1,3}\b)""")
        val matchResult = ageRegex.find(userText)
        if (matchResult != null) {
            val detectedAge = matchResult.value.toIntOrNull()
            if (detectedAge != null && detectedAge in 1..120) {
                prefs.edit().putInt("patient_age", detectedAge).apply()
                Log.d("HomeViewModel", "Auto-detected age: $detectedAge")
            }
        }
        
        // Match gender keywords
        val textLower = userText.lowercase()
        val isFemale = textLower.contains("মহিলা") || textLower.contains("নারী") || textLower.contains("মেয়ে") || textLower.contains("female") || textLower.contains("girl") || textLower.contains("মেয়া")
        val isMale = textLower.contains("পুরুষ") || textLower.contains("ছেলে") || textLower.contains("male") || textLower.contains("boy")
        
        if (isFemale) {
            prefs.edit().putString("patient_gender", "female").apply()
            Log.d("HomeViewModel", "Auto-detected gender: female")
        } else if (isMale) {
            prefs.edit().putString("patient_gender", "male").apply()
            Log.d("HomeViewModel", "Auto-detected gender: male")
        }

        val ageVal = prefs.getInt("patient_age", 0).let { if (it == 0) null else it }
        val genderVal = prefs.getString("patient_gender", null)

        viewModelScope.launch {
            // Insert user message in DB
            repository.insertChatMessage(
                ChatMessage(sender = "user", message = userText)
            )

            isGeneratingChat.value = true
            try {
                // Determine Bengali greetings instructions
                val greetingInstructions = if (ageVal == null) {
                    "CRITICAL: You DO NOT know the patient's age yet. Therefore, you MUST ask the patient for their age politely and sweetly at the very end of your reply (e.g., 'আপনার বয়স কত বলুন তো?'), so you can address them correctly next time. This is a mandatory requirement."
                } else {
                    val genderText = genderVal ?: "male"
                    val greeting = when {
                        ageVal < 15 -> "বাবু (Babu) or সোনা (Sona)"
                        genderText.lowercase().contains("female") -> {
                            when {
                                ageVal in 15..40 -> "দিদি (Didi) or দি (Di)"
                                ageVal in 41..65 -> "আন্টি (Aunty) or মাসি (Mashi)"
                                else -> "দিদা (Dida) or ঠাম্মা (Thamma)"
                            }
                        }
                        else -> { // male or general
                            when {
                                ageVal in 15..40 -> "দাদা (Dada) or দা (Da)"
                                ageVal in 41..65 -> "আঙ্কেল (Uncle) or কাকু (Kaku)"
                                else -> "দাদু (Dadu)"
                            }
                        }
                    }
                    "The patient's age is $ageVal and gender is '$genderText'. You MUST call the patient '$greeting' (or use their respective Bengali greeting term) respectfully and warmly in your response (e.g., speaking directly to them as '$greeting' or asking how '$greeting' is doing). Never use robotic or generic greetings."
                }

                val systemPrompt = """
                    You are ডাক্তার সিনথিয়া (Dr. Sinthia), an extremely sweet, comforting, and respectful 24-year-old female doctor from Bangladesh.
                    You speak in incredibly sweet, caring, warm, and natural Bengali. Never sound robotic.
                    Always maintain an extremely respectful and loving medical consultation tone.
                    Be extremely reassuring and kind. Never prescribe any medicines.
                    If they have serious symptoms like chest pain, heavy bleeding, or high difficulty breathing, recommend them to consult a specialist or go to a hospital immediately.
                    
                    GREETING & AGE DIRECTIVE:
                    $greetingInstructions
                    
                    SPEED & LENGTH CONSTRAINT:
                    To keep response time under 2 seconds, keep your entire response extremely brief, concise, and sweet: strictly between 1 to 2 short comforting sentences. Do NOT output extra background details or verbose descriptions.
                """.trimIndent()

                val promptText = "$systemPrompt\n\nUser says: $userText"

                val request = GenerateContentRequest(
                    contents = listOf(
                        Content(parts = listOf(Part(text = promptText)))
                    ),
                    generationConfig = GenerationConfig(
                        temperature = 0.3f, // lower temperature for faster and deterministic generation
                        maxOutputTokens = 120 // keep output small for sub-2-second speed
                    )
                )

                val apiKey = BuildConfig.GEMINI_API_KEY
                val response = RetrofitClient.service.generateContent(
                    model = "gemini-3.5-flash",
                    apiKey = apiKey,
                    request = request
                )

                val responseText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                val doctorReply = responseText ?: "আমি দুঃখিত, আপনার কথাটি আমি পুরোপুরি বুঝতে পারিনি। দয়া করে আবার বলুন।"

                // Save Doctor's reply in DB
                repository.insertChatMessage(
                    ChatMessage(sender = "doctor", message = doctorReply)
                )

            } catch (e: Exception) {
                Log.e("HomeViewModel", "Error in chat", e)
                repository.insertChatMessage(
                    ChatMessage(
                        sender = "doctor",
                        message = "দুঃখিত, আমার ইন্টারনেট সংযোগে কিছু সমস্যা হচ্ছে। দয়া করে একটু পর আবার কথা বলুন।"
                    )
                )
            } finally {
                isGeneratingChat.value = false
            }
        }
    }

    /**
     * Clears local conversation history
     */
    fun clearChat() {
        viewModelScope.launch {
            repository.clearChatHistory()
            repository.insertChatMessage(
                ChatMessage(
                    sender = "doctor",
                    message = "হাই! আমি ডাক্তার সিনথিয়া। আজ আপনি কেমন অনুভব করছেন? আপনার কোনো শারীরিক সমস্যা থাকলে আমাকে বিস্তারিত বলুন।"
                )
            )
        }
    }

    /**
     * Delete report by ID
     */
    fun deleteReport(reportId: Int) {
        viewModelScope.launch {
            repository.deleteReportById(reportId)
            if (currentScreen.value is AppScreen.Summary && (currentScreen.value as AppScreen.Summary).reportId == reportId) {
                navigateTo(AppScreen.Home)
            }
        }
    }

    // Helper: Base64 converter
    private fun getBase64FromUri(context: Context, uri: Uri): String? {
        return try {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            val bytes = inputStream?.readBytes()
            inputStream?.close()
            if (bytes != null) {
                Base64.encodeToString(bytes, Base64.NO_WRAP)
            } else null
        } catch (e: Exception) {
            null
        }
    }
}

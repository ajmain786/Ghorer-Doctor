package com.example.ui

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.db.ChatMessage
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.DarkTeal
import com.example.ui.theme.LightBg
import com.example.ui.theme.LightTeal
import com.example.ui.theme.TealPrimary
import com.example.utils.VoiceHelper
import com.example.viewmodel.AppScreen
import com.example.viewmodel.HomeViewModel
import android.speech.SpeechRecognizer
import android.speech.RecognitionListener
import android.os.Bundle
import android.widget.Toast
import android.util.Log
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Face
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import android.content.Context
import androidx.compose.ui.text.style.TextAlign

@Composable
fun ChatView(
    viewModel: HomeViewModel,
    voiceHelper: VoiceHelper,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val messagesList by viewModel.chatMessages.collectAsState()
    val isGenerating by viewModel.isGeneratingChat.collectAsState()

    var textInput by remember { mutableStateOf("") }
    val lazyListState = rememberLazyListState()

    // Track active speaking utterance/text index to highlight waveform
    var currentlyPlayingIndex by remember { mutableStateOf<Int?>(null) }

    // Scroll to the bottom whenever a new message is added
    LaunchedEffect(messagesList.size) {
        if (messagesList.isNotEmpty()) {
            lazyListState.animateScrollToItem(messagesList.size - 1)
        }
    }

    // Native Speech To Text Setup (Lightning fast catch speed with robust system fallback)
    var isListening by remember { mutableStateOf(false) }
    var listeningText by remember { mutableStateOf("") }

    val speechRecognizer = remember { SpeechRecognizer.createSpeechRecognizer(context) }

    DisposableEffect(Unit) {
        onDispose {
            try {
                speechRecognizer.destroy()
            } catch (e: Exception) {
                Log.e("ChatView", "Error destroying speech recognizer", e)
            }
        }
    }

    // Google Speech to Text Recognizer Intent Launcher as a solid fallback
    val voiceIntentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenTexts = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val recognizedText = spokenTexts?.firstOrNull()
            if (!recognizedText.isNullOrEmpty()) {
                viewModel.sendChatMessage(context, recognizedText)
            }
        }
    }

    fun launchSystemSpeechFallback() {
        try {
            voiceHelper.stop()
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
                putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, "bn-BD")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "ডাক্তার সিনথিয়ার সাথে কথা বলুন...")
            }
            voiceIntentLauncher.launch(intent)
        } catch (e: Exception) {
            Log.e("ChatView", "Fallback launch failed", e)
            Toast.makeText(context, "স্পিচ সার্ভিস উপলব্ধ নেই", Toast.LENGTH_SHORT).show()
        }
    }

    val recognitionListener = remember {
        object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                listeningText = "শুনছি... বলুন"
            }
            override fun onBeginningOfSpeech() {
                listeningText = "শব্দ ধরা পড়েছে..."
            }
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                listeningText = "বিশ্লেষণ করা হচ্ছে..."
            }
            override fun onError(error: Int) {
                isListening = false
                val errorMsg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "অডিও রেকর্ড সমস্যা"
                    SpeechRecognizer.ERROR_CLIENT -> "ডিভাইস ক্লায়েন্ট সমস্যা"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "রেকর্ড পারমিশন প্রয়োজন"
                    SpeechRecognizer.ERROR_NETWORK -> "ইন্টারনেট সংযোগ নেই"
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "ইন্টারনেট সংযোগ টাইমআউট"
                    SpeechRecognizer.ERROR_NO_MATCH -> "শব্দ বোঝা যায়নি"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "ব্যস্ত আছে, একটু পর বলুন"
                    SpeechRecognizer.ERROR_SERVER -> "সার্ভার রেসপন্স করছে না"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "কোনো শব্দ শোনা যায়নি"
                    else -> "সমস্যা হয়েছে"
                }
                
                Log.e("ChatView", "SpeechRecognizer error: $error ($errorMsg)")
                
                // If it is client, network, server, timeout, or busy issue, fall back seamlessly to the system voice popup
                if (error == SpeechRecognizer.ERROR_CLIENT || 
                    error == SpeechRecognizer.ERROR_NETWORK || 
                    error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT || 
                    error == SpeechRecognizer.ERROR_SERVER ||
                    error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                    
                    Toast.makeText(context, "অনলাইন স্পিচ সার্ভিস চালু হচ্ছে...", Toast.LENGTH_SHORT).show()
                    launchSystemSpeechFallback()
                } else {
                    Toast.makeText(context, errorMsg, Toast.LENGTH_SHORT).show()
                }
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val recognizedText = matches?.firstOrNull()
                if (!recognizedText.isNullOrEmpty()) {
                    viewModel.sendChatMessage(context, recognizedText)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        }
    }

    fun startSpeechToText() {
        try {
            voiceHelper.stop()
            isListening = true
            listeningText = "শুনছি..."
            
            // Wait 250ms for the TTS audio hardware track to release focus, preventing mic conflicts
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                try {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD") // Default Bangladesh locale for native accuracy
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
                        putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, "bn-BD")
                        putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
                        
                        // Add fast silence timeout settings
                        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
                        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
                        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1500L)
                    }
                    speechRecognizer.setRecognitionListener(recognitionListener)
                    speechRecognizer.startListening(intent)
                } catch (e: Exception) {
                    Log.e("ChatView", "Speech recognizer delay start error", e)
                    launchSystemSpeechFallback()
                }
            }, 250)
        } catch (e: Exception) {
            Log.e("ChatView", "Speech recognizer start error", e)
            launchSystemSpeechFallback()
        }
    }

    fun stopSpeechToText() {
        try {
            speechRecognizer.stopListening()
        } catch (e: Exception) {
            Log.e("ChatView", "Speech recognizer stop error", e)
        }
        isListening = false
    }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(LightBg)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color(0xFFF1F5F9), CircleShape)
                        .clickable {
                            voiceHelper.stop()
                            viewModel.navigateTo(AppScreen.Home)
                        }
                        .testTag("chat_back_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "ফিরে যান",
                        tint = DarkTeal,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                DrSinthiaAvatar(modifier = Modifier.size(46.dp))

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ডাক্তার সিনথিয়া",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkTeal
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(Color(0xFF22C55E), CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "অনলাইনে আছেন",
                            fontSize = 11.sp,
                            color = Color(0xFF22C55E),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Three Dots Actions (Clear Chat Option)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color(0xFFF1F5F9), CircleShape)
                        .clickable { viewModel.clearChat() }
                        .testTag("clear_chat_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "চ্যাট মুছুন",
                        tint = Color.Gray,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        },
        containerColor = LightBg
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // ------------------ PATIENT PROFILE BANNER ------------------
            var showProfileEdit by remember { mutableStateOf(false) }
            val sharedPrefs = context.getSharedPreferences("patient_prefs", Context.MODE_PRIVATE)
            var currentAge by remember { mutableStateOf(sharedPrefs.getInt("patient_age", 0).let { if (it == 0) "" else it.toString() }) }
            var currentGender by remember { mutableStateOf(sharedPrefs.getString("patient_gender", "") ?: "") }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF0FDF4)), // light green matching the natural aesthetic
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFDCFCE7)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Face,
                                contentDescription = "রোগীর প্রোফাইল",
                                tint = Color(0xFF15803D),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (currentAge.isNotEmpty() && currentGender.isNotEmpty()) {
                                    val genderText = if (currentGender == "female") "মহিলা" else "পুরুষ"
                                    "রোগীর বয়স: $currentAge বছর ($genderText)"
                                } else {
                                    "আপনার বয়স ও লিঙ্গ যুক্ত করুন"
                                },
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF15803D),
                                fontSize = 13.sp
                            )
                        }
                        
                        Text(
                            text = if (showProfileEdit) "সম্পন্ন" else "পরিবর্তন করুন",
                            color = TealPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    if (showProfileEdit) {
                                        // Save
                                        val ageVal = currentAge.toIntOrNull()
                                        val editor = sharedPrefs.edit()
                                        if (ageVal != null) editor.putInt("patient_age", ageVal) else editor.remove("patient_age")
                                        if (currentGender.isNotEmpty()) editor.putString("patient_gender", currentGender) else editor.remove("patient_gender")
                                        editor.apply()
                                    }
                                    showProfileEdit = !showProfileEdit
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    if (showProfileEdit) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Age TextField
                            OutlinedTextField(
                                value = currentAge,
                                onValueChange = { currentAge = it.filter { char -> char.isDigit() } },
                                label = { Text("রোগীর বয়স", fontSize = 11.sp) },
                                placeholder = { Text("উদা: ২৫", fontSize = 11.sp) },
                                modifier = Modifier
                                    .width(100.dp)
                                    .height(52.dp),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            
                            Spacer(modifier = Modifier.width(12.dp))
                            
                            // Gender Selection Chips
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("male" to "পুরুষ", "female" to "মহিলা").forEach { (key, label) ->
                                    val isSelected = currentGender == key
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isSelected) Color(0xFF15803D) else Color(0xFFF1F5F9))
                                            .clickable { currentGender = key }
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (isSelected) Color.White else Color.DarkGray,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ------------------ SPEECH LISTENING OVERLAY ------------------
            AnimatedVisibility(visible = isListening) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFEF3C7)) // soft amber/yellow representing warm attention
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "সিনথিয়া শুনছেন",
                            tint = AccentOrange,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = listeningText,
                            color = Color(0xFF78350F),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Button(
                            onClick = { stopSpeechToText() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text("থামুন", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Chat Message List
            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { Spacer(modifier = Modifier.height(10.dp)) }

                itemsIndexed(messagesList) { index, msg ->
                    if (msg.sender == "doctor") {
                        DoctorMessageBubble(
                            message = msg,
                            isPlaying = currentlyPlayingIndex == index,
                            onPlayClick = {
                                if (currentlyPlayingIndex == index) {
                                    voiceHelper.stop()
                                    currentlyPlayingIndex = null
                                } else {
                                    currentlyPlayingIndex = index
                                    voiceHelper.speak(msg.message) { isSpeaking ->
                                        if (!isSpeaking) {
                                            if (currentlyPlayingIndex == index) {
                                                currentlyPlayingIndex = null
                                            }
                                        }
                                    }
                                }
                            },
                            onDownloadClick = {
                                voiceHelper.downloadVoiceAsMp3(
                                    text = msg.message,
                                    fileName = "ডাক্তার_সিনথিয়া_পরামর্শ_${msg.id}.mp3"
                                )
                            }
                        )
                    } else {
                        UserMessageBubble(message = msg)
                    }
                }

                if (isGenerating) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 12.dp)
                        ) {
                            DrSinthiaAvatar(modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "সিনথিয়া ভাবছেন...",
                                fontSize = 12.sp,
                                color = Color.Gray,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(20.dp)) }
            }

            // Bottom Panel: Quick Chips & Inputs
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(top = 10.dp, bottom = 12.dp)
            ) {
                // Quick Suggestion Chips (Image 2 style)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val quickReplies = listOf(
                        "🌡️ জ্বর ১০২ ডিগ্রি",
                        "🤢 খুব দুর্বল লাগছে",
                        "❌ জ্বর মাপিনি"
                    )
                    quickReplies.forEach { text ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                                .background(Color(0xFFF8FAFC))
                                .clickable {
                                    val cleanText = text.substring(2) // remove emoji
                                    viewModel.sendChatMessage(context, cleanText)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("quick_reply_chip")
                        ) {
                            Text(
                                text = text,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Input Row: camera icon, text input, big speak button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Camera icon
                    IconButton(
                        onClick = { startSpeechToText() },
                        modifier = Modifier
                            .size(46.dp)
                            .background(Color(0xFFF1F5F9), CircleShape)
                            .testTag("chat_camera_icon")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "কথা বলুন",
                            tint = Color.Gray,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Middle Text Input
                    OutlinedTextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        placeholder = { Text("এখানে লিখুন...", color = Color.Gray, fontSize = 14.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("chat_text_input"),
                        shape = RoundedCornerShape(25.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFFF1F5F9),
                            unfocusedContainerColor = Color(0xFFF1F5F9),
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (textInput.trim().isNotEmpty()) {
                                viewModel.sendChatMessage(context, textInput)
                                textInput = ""
                            }
                        }),
                        singleLine = true,
                        trailingIcon = {
                            if (textInput.trim().isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        viewModel.sendChatMessage(context, textInput)
                                        textInput = ""
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Send,
                                        contentDescription = "পাঠান",
                                        tint = TealPrimary
                                    )
                                }
                            }
                        }
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    // Right Peach "কথা বলুন" (Speak) Button - with active Stop toggle
                    Row(
                        modifier = Modifier
                            .height(46.dp)
                            .clip(RoundedCornerShape(23.dp))
                            .background(if (isListening) Color(0xFFFEE2E2) else Color(0xFFFED7AA))
                            .clickable {
                                if (isListening) {
                                    stopSpeechToText()
                                } else {
                                    startSpeechToText()
                                }
                            }
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = if (isListening) "থামুন" else "কথা বলুন",
                            tint = if (isListening) Color.Red else AccentOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isListening) "থামুন" else "কথা বলুন",
                            color = if (isListening) Color.Red else AccentOrange,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DoctorMessageBubble(
    message: ChatMessage,
    isPlaying: Boolean,
    onPlayClick: () -> Unit,
    onDownloadClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = 40.dp),
        horizontalArrangement = Arrangement.Start
    ) {
        DrSinthiaAvatar(modifier = Modifier.size(36.dp))
        Spacer(modifier = Modifier.width(10.dp))

        Column {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(
                    topStart = 0.dp,
                    topEnd = 24.dp,
                    bottomStart = 24.dp,
                    bottomEnd = 24.dp
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF1F5F9)),
                modifier = Modifier.testTag("doctor_message_card")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = message.message,
                        fontSize = 14.sp,
                        color = Color(0xFF1E293B),
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Audio Waveform Progress Bar
                    WaveformProgress(
                        isPlaying = isPlaying,
                        durationText = if (isPlaying) "কথা বলছেন..." else "শুনুন",
                        onPlayPauseClick = onPlayClick,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "সকাল ১০:৩০", // matching mockup style
                    fontSize = 11.sp,
                    color = Color.Gray
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { onDownloadClick() }
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = "ভয়েস ডাউনলোড",
                        tint = TealPrimary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "ভয়েস ডাউনলোড করুন",
                        fontSize = 11.sp,
                        color = TealPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun UserMessageBubble(
    message: ChatMessage
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 50.dp),
        horizontalArrangement = Arrangement.End
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = TealPrimary),
            shape = RoundedCornerShape(
                topStart = 24.dp,
                topEnd = 24.dp,
                bottomStart = 24.dp,
                bottomEnd = 0.dp
            ),
            modifier = Modifier.testTag("user_message_card")
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = message.message,
                    fontSize = 14.sp,
                    color = Color.White,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

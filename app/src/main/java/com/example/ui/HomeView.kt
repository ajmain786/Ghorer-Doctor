package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.db.SavedReport
import com.example.ui.theme.*
import com.example.utils.VoiceHelper
import com.example.viewmodel.AppScreen
import com.example.viewmodel.HomeViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeView(
    viewModel: HomeViewModel,
    voiceHelper: VoiceHelper,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val savedReportsList by viewModel.savedReports.collectAsState()
    val isAnalyzing by viewModel.isAnalyzingReport.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    var isIntroSpeaking by remember { mutableStateOf(false) }
    var isTipSpeaking by remember { mutableStateOf(false) }

    // Helpers to create temporary file for camera captures
    val tempPhotoUri = remember {
        val file = File(context.cacheDir, "camera_report_capture.jpg")
        if (file.exists()) file.delete()
        FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    }

    // Gallery Picker launcher
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.processReport(context, uri)
        }
    }

    // Camera Capture launcher
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            viewModel.processReport(context, tempPhotoUri)
        }
    }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(LightBg)
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "ঘরের ডাক্তার",
                        color = DarkTeal,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("app_title")
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "আপনার সেবায় ডাক্তার সিনথিয়া",
                        color = TextGray,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(Color(0xFFE3F2FD), CircleShape)
                        .border(2.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "👤", fontSize = 22.sp)
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.navigateTo(AppScreen.Chat) },
                containerColor = AccentOrange,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier
                    .size(64.dp)
                    .testTag("floating_mic_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "ডাক্তারের সাথে কথা বলুন",
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        containerColor = LightBg
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { Spacer(modifier = Modifier.height(4.dp)) }

                // 1. Warm Greeting Intro Card
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = WarmCardBg),
                        shape = RoundedCornerShape(32.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                isIntroSpeaking = !isIntroSpeaking
                                if (isIntroSpeaking) {
                                    voiceHelper.speak(
                                        "হাই! আমি ডাক্তার সিনথিয়া। আপনার মেডিকেল রিপোর্টটি আমাকে দেখান, আমি সহজ বাংলায় বুঝিয়ে দিচ্ছি।"
                                    ) { isSpeaking ->
                                        isIntroSpeaking = isSpeaking
                                    }
                                } else {
                                    voiceHelper.stop()
                                }
                            }
                            .testTag("intro_card")
                    ) {
                        Column(
                            modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(modifier = Modifier.padding(bottom = 12.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(96.dp)
                                        .background(Color.White, CircleShape)
                                        .border(4.dp, Color(0xFFBBDEFB), CircleShape)
                                        .padding(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color(0xFFBBDEFB), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(text = "👩‍⚕️", fontSize = 48.sp)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .background(Color(0xFF22C55E), CircleShape)
                                        .border(2.dp, Color.White, CircleShape)
                                        .align(Alignment.BottomEnd)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "ডাক্তার সিনথিয়া",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkTeal
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.VolumeUp,
                                    contentDescription = "শুনুন",
                                    tint = if (isIntroSpeaking) AccentOrange else TealPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "“হাই! আমি ডাক্তার সিনথিয়া। আপনার মেডিকেল রিপোর্টটি আমাকে দেখান, আমি সহজ বাংলায় বুঝিয়ে দিচ্ছি।”",
                                fontSize = 14.sp,
                                color = TealSecondary,
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    }
                }

                // 2. Twin Interactive Action Buttons (Camera & Upload)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Action A: Take photo (Camera)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(28.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(160.dp)
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(28.dp))
                                .clickable { cameraLauncher.launch(tempPhotoUri) }
                                .testTag("camera_card"),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .background(TealPrimary, RoundedCornerShape(16.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = "ক্যামেরা",
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "রিপোর্ট তুলুন",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DarkTeal
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    IconButton(
                                        onClick = {
                                            voiceHelper.speak("পরিষ্কার আলোতে আপনার ল্যাব রিপোর্টের ছবি তুলতে এই বাটনটি ক্লিক করুন।") {}
                                        },
                                        modifier = Modifier.size(18.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.VolumeUp,
                                            contentDescription = "শুনুন",
                                            tint = TealPrimary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "CAMERA",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextGray
                                )
                            }
                        }

                        // Action B: Upload file / gallery
                        Card(
                            colors = CardDefaults.cardColors(containerColor = LightTeal),
                            shape = RoundedCornerShape(28.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(160.dp)
                                .border(1.dp, Color(0xFFDCFCE7), RoundedCornerShape(28.dp))
                                .clickable { galleryLauncher.launch("image/*") }
                                .testTag("upload_card"),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .background(AccentOrange, RoundedCornerShape(16.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FolderOpen,
                                        contentDescription = "আপলোড",
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "আপলোড করুন",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DarkTeal
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    IconButton(
                                        onClick = {
                                            voiceHelper.speak("আপনার ফোনের ফাইল বা গ্যালারি থেকে রিপোর্টের ছবি আপলোড করতে এখানে ক্লিক করুন।") {}
                                        },
                                        modifier = Modifier.size(18.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.VolumeUp,
                                            contentDescription = "শুনুন",
                                            tint = AccentOrange,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "GALLERY",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = AccentOrange
                                )
                            }
                        }
                    }
                }

                // 3. Today's Tip Card
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFFF1F5F9), RoundedCornerShape(24.dp))
                            .clickable {
                                isTipSpeaking = !isTipSpeaking
                                if (isTipSpeaking) {
                                    voiceHelper.speak("পরিষ্কার আলোতে রিপোর্টের ছবি তুলুন যাতে লেখাগুলো স্পষ্ট বোঝা যায়।") { isSpeaking ->
                                        isTipSpeaking = isSpeaking
                                    }
                                } else {
                                    voiceHelper.stop()
                                }
                            }
                            .testTag("todays_tip_card"),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(Color(0xFFFFEDD5), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "💡", fontSize = 24.sp)
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "সাহায্য দরকার?",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextGray
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "পরিষ্কার আলোতে রিপোর্টের ছবি তুলুন যাতে লেখাগুলো স্পষ্ট বোঝা যায়।",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = DarkTeal
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(Color(0xFFF1F5F9), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VolumeUp,
                                    contentDescription = "শুনুন",
                                    tint = if (isTipSpeaking) AccentOrange else TealPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // 4. Safety Disclaimer Banner
                item {
                    DisclaimerBar(modifier = Modifier.fillMaxWidth())
                }

                // 5. Saved/Previous Reports List (Header)
                if (savedReportsList.isNotEmpty()) {
                    item {
                        Text(
                            text = "পূর্বের রিপোর্ট সমূহ (${savedReportsList.size})",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealPrimary,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    items(savedReportsList) { report ->
                        SavedReportItemCard(
                            report = report,
                            onClick = { viewModel.navigateTo(AppScreen.Summary(report.id)) },
                            onDelete = { viewModel.deleteReport(report.id) }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(80.dp)) } // gap at bottom
            }

            // Loader overlay
            if (isAnalyzing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xAA000000))
                        .clickable(enabled = false) {},
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(color = TealPrimary)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "ডাক্তার সিনথিয়া রিপোর্টটি পড়ছেন...",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "অনুগ্রহ করে ১ মিনিট অপেক্ষা করুন, আমরা বিশ্লেষণ তৈরি করছি।",
                                fontSize = 13.sp,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Error Toast layout if any
            errorMessage?.let { errorText ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFEE2E2)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 90.dp, start = 16.dp, end = 16.dp)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = errorText,
                            color = Color(0xFF991B1B),
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { viewModel.clearError() },
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                        ) {
                            Text("ঠিক আছে", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SavedReportItemCard(
    report: SavedReport,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val dateString = remember(report.timestamp) {
        try {
            val sdf = SimpleDateFormat("dd MMMM, yyyy - hh:mm a", Locale("bn", "BD"))
            sdf.format(Date(report.timestamp))
        } catch (e: Exception) {
            "আজ"
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("saved_report_item"),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "রিপোর্ট: ${report.specialtyBn}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = TealPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = dateString,
                    fontSize = 12.sp,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "ঝুঁকি স্তর: ",
                        fontSize = 12.sp,
                        color = Color.DarkGray
                    )
                    Text(
                        text = if (report.urgencyLevel == "High") "উচ্চ" else if (report.urgencyLevel == "Moderate") "মাঝারি" else "স্বাভাবিক",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (report.urgencyLevel == "High") Color(0xFFDC2626) else if (report.urgencyLevel == "Moderate") AccentOrange else TealPrimary
                    )
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_report_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "মুছুন",
                    tint = Color(0xFFEF4444),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

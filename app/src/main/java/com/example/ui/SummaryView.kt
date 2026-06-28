package com.example.ui

import android.widget.Toast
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Icecream
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.LocalMall
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.db.SavedReport
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.DarkTeal
import com.example.ui.theme.LightBg
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.WarmCardBg
import com.example.utils.VoiceHelper
import com.example.viewmodel.AppScreen
import com.example.viewmodel.HomeViewModel
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@Composable
fun SummaryView(
    viewModel: HomeViewModel,
    voiceHelper: VoiceHelper,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val report by viewModel.selectedReport.collectAsState()

    var isOverallSpeaking by remember { mutableStateOf(false) }
    var isEatSpeaking by remember { mutableStateOf(false) }
    var isAvoidSpeaking by remember { mutableStateOf(false) }
    var isLifeSpeaking by remember { mutableStateOf(false) }

    val moshi = remember { Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build() }
    val listAdapter = remember { moshi.adapter(List::class.java) }

    if (report == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("রিপোর্ট লোড করা হচ্ছে...", color = TealPrimary)
        }
        return
    }

    val currentReport = report!!

    // Parse foods and lifestyle lists safely
    val eatList = remember(currentReport.foodsToEatJson) {
        try {
            (listAdapter.fromJson(currentReport.foodsToEatJson) as? List<*>)?.map { it.toString() } ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    val avoidList = remember(currentReport.foodsToAvoidJson) {
        try {
            (listAdapter.fromJson(currentReport.foodsToAvoidJson) as? List<*>)?.map { it.toString() } ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    val lifeList = remember(currentReport.lifestyleJson) {
        try {
            (listAdapter.fromJson(currentReport.lifestyleJson) as? List<*>)?.map { it.toString() } ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(LightBg)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color(0xFFF1F5F9), CircleShape)
                        .clickable {
                            voiceHelper.stop()
                            viewModel.navigateTo(AppScreen.Home)
                        }
                        .testTag("summary_back_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "ফিরে যান",
                        tint = DarkTeal,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = "ঘরের ডাক্তার",
                    color = DarkTeal,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color(0xFFE3F2FD), CircleShape)
                        .border(2.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "👤", fontSize = 20.sp)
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
                    .testTag("summary_floating_mic")
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "ডাক্তারের সাথে চ্যাট করুন",
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        containerColor = LightBg
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // 1. Overall Screen Title with Big Audio Playback Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("summary_header"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "হাই, পরামর্শ এবং জীবনযাত্রা",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E293B)
                    )
                }
                IconButton(
                    onClick = {
                        isOverallSpeaking = !isOverallSpeaking
                        if (isOverallSpeaking) {
                            val fullExplanation = "${currentReport.analysisBn}। আপনার জন্য সাজেস্ট করা হয়েছে ${currentReport.specialtyBn} এর সাথে যোগাযোগ করতে।"
                            voiceHelper.speak(fullExplanation) { isSpeaking ->
                                isOverallSpeaking = isSpeaking
                            }
                        } else {
                            voiceHelper.stop()
                        }
                    },
                    modifier = Modifier
                        .size(46.dp)
                        .background(Color(0xFFE0EFF1), CircleShape)
                        .testTag("summary_overall_volume_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = "সব শুনুন",
                        tint = if (isOverallSpeaking) AccentOrange else TealPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2. Main Analysis text card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFF1F5F9), RoundedCornerShape(24.dp))
                    .padding(bottom = 14.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "ল্যাব রিপোর্ট বিশ্লেষণ",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = currentReport.analysisBn,
                        fontSize = 14.sp,
                        color = Color(0xFF334155),
                        lineHeight = 20.sp
                    )
                }
            }

            // 3. Recommended Specialist Doctor Card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFF1F5F9), RoundedCornerShape(24.dp))
                    .padding(bottom = 16.dp)
                    .testTag("suggested_doctor_card"),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Medical stethoscope icon
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .background(Color(0xFFE0EFF1), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.SupportAgent,
                            contentDescription = "ডাক্তার",
                            tint = TealPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "সাজেস্ট করা ডাক্তার",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "একজন ${currentReport.specialtyBn} (${currentReport.doctorSpecialty}) এর পরামর্শ নেওয়া উচিত।",
                            fontSize = 13.sp,
                            color = Color(0xFF334155)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Appointment booking button (Mock call action)
                    Button(
                        onClick = {
                            Toast.makeText(context, "ডাক্তারের চেম্বারে বুকিং শুরু হচ্ছে...", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("book_appointment_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = "বুকিং",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("বুক করুন", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 4. Two-Column Layout (What to Eat vs What to Avoid)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Column 1: কি খাবেন (Foods to Eat)
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, Color(0xFFF1F5F9), RoundedCornerShape(24.dp))
                        .testTag("foods_to_eat_card"),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(Color(0xFFE0EFF1), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Eco,
                                        contentDescription = "খাবেন",
                                        tint = TealPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "কি খাবেন",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TealPrimary
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.VolumeUp,
                                contentDescription = "শুনুন",
                                tint = if (isEatSpeaking) AccentOrange else TealPrimary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable {
                                        isEatSpeaking = !isEatSpeaking
                                        if (isEatSpeaking) {
                                            val listText = "যা খাবেন: " + eatList.joinToString("। ")
                                            voiceHelper.speak(listText) { isEatSpeaking = it }
                                        } else {
                                            voiceHelper.stop()
                                        }
                                    }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (eatList.isEmpty()) {
                            FoodListItemMock(
                                icon = Icons.Default.Eco,
                                color = TealPrimary,
                                title = "সবুজ শাকসবজি",
                                desc = "পালং শাক, লাউ শাক, লাল শাক ইত্যাদি।"
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FoodListItemMock(
                                icon = Icons.Default.Grain,
                                color = TealPrimary,
                                title = "হোল গ্রেইন্স",
                                desc = "লাল চাল, ওটস, আটার রুটি।"
                            )
                        } else {
                            eatList.forEachIndexed { idx, item ->
                                val split = item.split(":")
                                val title = split.firstOrNull()?.trim() ?: "সুপার ফুড"
                                val desc = split.getOrNull(1)?.trim() ?: item
                                FoodListItemMock(
                                    icon = if (idx == 0) Icons.Default.Eco else Icons.Default.Grain,
                                    color = TealPrimary,
                                    title = title,
                                    desc = desc
                                )
                                if (idx < eatList.size - 1) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                            }
                        }
                    }
                }

                // Column 2: কি বর্জন করবেন (Foods to Avoid)
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, Color(0xFFF1F5F9), RoundedCornerShape(24.dp))
                        .testTag("foods_to_avoid_card"),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(Color(0xFFFDEEE8), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Block,
                                        contentDescription = "বর্জন",
                                        tint = AccentOrange,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "কি বর্জন করবেন",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AccentOrange
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.VolumeUp,
                                contentDescription = "শুনুন",
                                tint = if (isAvoidSpeaking) AccentOrange else TealPrimary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable {
                                        isAvoidSpeaking = !isAvoidSpeaking
                                        if (isAvoidSpeaking) {
                                            val listText = "যা বর্জন করবেন: " + avoidList.joinToString("। ")
                                            voiceHelper.speak(listText) { isAvoidSpeaking = it }
                                        } else {
                                            voiceHelper.stop()
                                        }
                                    }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (avoidList.isEmpty()) {
                            FoodListItemMock(
                                icon = Icons.Default.Icecream,
                                color = AccentOrange,
                                title = "অতিরিক্ত মিষ্টি",
                                desc = "চিনি, মিষ্টি জাতীয় খাবার, কোক।"
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FoodListItemMock(
                                icon = Icons.Default.Fastfood,
                                color = AccentOrange,
                                title = "ভাজা পোড়া খাবার",
                                desc = "অতিরিক্ত তেলের খাবার, ফাস্ট ফুড।"
                            )
                        } else {
                            avoidList.forEachIndexed { idx, item ->
                                val split = item.split(":")
                                val title = split.firstOrNull()?.trim() ?: "ক্ষতিকর খাবার"
                                val desc = split.getOrNull(1)?.trim() ?: item
                                FoodListItemMock(
                                    icon = if (idx == 0) Icons.Default.Icecream else Icons.Default.Fastfood,
                                    color = AccentOrange,
                                    title = title,
                                    desc = desc
                                )
                                if (idx < avoidList.size - 1) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 5. Lifestyle Card (at the bottom)
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFF1F5F9), RoundedCornerShape(24.dp))
                    .padding(bottom = 16.dp)
                    .testTag("lifestyle_card"),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(Color(0xFFFEF3C7), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DirectionsRun,
                                    contentDescription = "জীবনযাত্রা",
                                    tint = AccentOrange,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "জীবনযাত্রা (Lifestyle)",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E293B)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.VolumeUp,
                            contentDescription = "শুনুন",
                            tint = if (isLifeSpeaking) AccentOrange else TealPrimary,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable {
                                    isLifeSpeaking = !isLifeSpeaking
                                    if (isLifeSpeaking) {
                                        val listText = "সুন্দর জীবনযাত্রার পরামর্শ: " + lifeList.joinToString("। ")
                                        voiceHelper.speak(listText) { isLifeSpeaking = it }
                                    } else {
                                        voiceHelper.stop()
                                    }
                                }
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Row of 3 items
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Col A: Walking
                        val walkText = lifeList.firstOrNull() ?: "প্রতিদিন হাঁটুন: ৩০ মিনিট দ্রুত হাঁটুন।"
                        val walkTitle = walkText.split(":").firstOrNull()?.trim() ?: "হাঁটুন"
                        val walkDesc = walkText.split(":").getOrNull(1)?.trim() ?: walkText
                        LifestyleItemCol(
                            icon = Icons.Default.DirectionsWalk,
                            title = walkTitle,
                            desc = walkDesc,
                            modifier = Modifier.weight(1f)
                        )

                        // Col B: Water
                        val waterText = lifeList.getOrNull(1) ?: "পর্যাপ্ত পানি: দিনে ৮-১০ গ্লাস পানি।"
                        val waterTitle = waterText.split(":").firstOrNull()?.trim() ?: "বিশুদ্ধ পানি"
                        val waterDesc = waterText.split(":").getOrNull(1)?.trim() ?: waterText
                        LifestyleItemCol(
                            icon = Icons.Default.WaterDrop,
                            title = waterTitle,
                            desc = waterDesc,
                            modifier = Modifier.weight(1f)
                        )

                        // Col C: Sleep
                        val sleepText = lifeList.getOrNull(2) ?: "পর্যাপ্ত ঘুম: রাতে ৭-৮ ঘণ্টা ঘুমান।"
                        val sleepTitle = sleepText.split(":").firstOrNull()?.trim() ?: "ভালো ঘুম"
                        val sleepDesc = sleepText.split(":").getOrNull(1)?.trim() ?: sleepText
                        LifestyleItemCol(
                            icon = Icons.Default.NightsStay,
                            title = sleepTitle,
                            desc = sleepDesc,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 6. Disclaimer Bar at bottom
            DisclaimerBar(modifier = Modifier.fillMaxWidth())

            Spacer(modifier = Modifier.height(84.dp)) // Floating button spacer
        }
    }
}

@Composable
fun FoodListItemMock(
    icon: ImageVector,
    color: Color,
    title: String,
    desc: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(color.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E293B)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = desc,
                fontSize = 10.sp,
                color = Color.Gray,
                lineHeight = 14.sp
            )
        }
    }
}

@Composable
fun LifestyleItemCol(
    icon: ImageVector,
    title: String,
    desc: String,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = LightBg),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = AccentOrange,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E293B),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = desc,
                fontSize = 9.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center,
                lineHeight = 12.sp
            )
        }
    }
}

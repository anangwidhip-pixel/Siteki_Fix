package com.example.sitekiver01.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sitekiver01.DataManager
import com.example.sitekiver01.OrbitronFontFamily
import com.example.sitekiver01.components.SciFiBackground
import com.example.sitekiver01.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onTimeout: () -> Unit) {
    val progress by animateFloatAsState(targetValue = DataManager.loadProgress)

    LaunchedEffect(Unit) {
        // Start background refresh
        DataManager.refreshAll {
            onTimeout()
        }
        
        // Safety timeout in case server is extremely slow
        delay(8000)
        onTimeout()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GlassBase),
        contentAlignment = Alignment.Center
    ) {
        SciFiBackground()

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "SITEKI",
                fontSize = 42.sp,
                fontWeight = FontWeight.ExtraBold,
                color = SciFiCyan,
                fontFamily = OrbitronFontFamily,
                letterSpacing = 4.sp
            )

            Text(
                text = "SYSTEM INITIALIZATION...",
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.5f),
                fontFamily = OrbitronFontFamily,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.height(40.dp))

            // Progress Bar based on actual loading
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.size(60.dp),
                    color = SciFiCyan,
                    strokeWidth = 4.dp,
                    trackColor = SciFiCyan.copy(alpha = 0.1f)
                )
                Text(
                    text = "${(progress * 100).toInt()}%",
                    fontSize = 10.sp,
                    color = Color.White,
                    fontFamily = OrbitronFontFamily
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = if (DataManager.isInitialLoading) "FETCHING SYSTEM DATA..." else "VERIFIKASI SERVER...",
                fontSize = 9.sp,
                color = SciFiTextMuted,
                fontFamily = OrbitronFontFamily
            )
            
            if (DataManager.isInitialLoading) {
                Text(
                    text = "Synchronizing with Spreadsheet Cloud",
                    fontSize = 8.sp,
                    color = SciFiCyan.copy(alpha = 0.7f),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

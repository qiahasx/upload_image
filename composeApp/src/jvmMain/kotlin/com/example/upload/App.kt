package com.example.upload

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class Screen {
    Home, DocxUpload, History
}

@Composable
fun App() {
    var currentScreen by remember { mutableStateOf(Screen.Home) }

    MaterialTheme {
        Row(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .width(64.dp)
                    .fillMaxHeight()
                    .background(Color(0xFF1E293B))
                    .padding(top = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                NavIcon(
                    icon = Icons.Default.Cloud,
                    selected = currentScreen == Screen.Home,
                    onClick = { currentScreen = Screen.Home },
                )
                Spacer(Modifier.height(8.dp))
                NavIcon(
                    icon = Icons.Default.Description,
                    selected = currentScreen == Screen.DocxUpload,
                    onClick = { currentScreen = Screen.DocxUpload },
                )
                Spacer(Modifier.height(8.dp))
                NavIcon(
                    icon = Icons.AutoMirrored.Filled.List,
                    selected = currentScreen == Screen.History,
                    onClick = { currentScreen = Screen.History },
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                when (currentScreen) {
                    Screen.Home -> HomePage()
                    Screen.DocxUpload -> DocxUploadPage()
                    Screen.History -> HistoryPage()
                }
            }
        }
    }
}

@Composable
private fun NavIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val modifier = if (selected) {
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color(0xFF334155))
    } else {
        Modifier.size(48.dp)
    }

    IconButton(
        onClick = onClick,
        modifier = modifier,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color.White else Color(0xFF64748B),
            modifier = Modifier.size(24.dp),
        )
    }
}

package com.example.gitwatch.presentation.theme

import androidx.compose.runtime.Composable
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import com.example.gitwatch.presentation.screens.GwColors

@Composable
fun GitwatchTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        content = content
    )
}

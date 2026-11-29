package com.aoooa.adb.ui

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
internal fun ScrollableDialogText(text: String) {
    Text(text = text, modifier = Modifier.verticalScroll(rememberScrollState()))
}

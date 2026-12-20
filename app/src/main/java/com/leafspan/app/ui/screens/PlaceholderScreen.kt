package com.leafspan.app.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leafspan.app.ui.components.FadeSlideIn
import com.leafspan.app.ui.theme.InkSoft
import com.leafspan.app.ui.theme.LeafGreen

/** Temporary screen for tabs that are not built yet (History, Library, Settings...). */
@Composable
fun PlaceholderScreen(title: String, message: String, onBack: (() -> Unit)? = null) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = LeafGreen)
                }
            } else {
                Box(Modifier.padding(start = 12.dp))
            }
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
        }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            FadeSlideIn {
                Text(message, color = InkSoft, textAlign = TextAlign.Center, modifier = Modifier.padding(32.dp))
            }
        }
    }
}

package com.leafspan.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leafspan.app.data.DiseaseInfo
import com.leafspan.app.ui.theme.InkSoft
import com.leafspan.app.ui.theme.LeafGreen
import com.leafspan.app.ui.theme.LeafMint

private const val DISCLAIMER =
    "General guidance only. Please confirm with your local agriculturist or Department of Agriculture office before applying any chemicals."

/** Full page for one disease, opened from the Disease Library. */
@Composable
fun DiseaseDetailScreen(info: DiseaseInfo?, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = LeafGreen)
            }
            Text(info?.let { "${it.plant}: ${it.name}" } ?: "Disease", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        }
        if (info == null) {
            Text("This entry was not found.", modifier = Modifier.padding(16.dp), color = InkSoft)
        } else {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                DiseaseDetails(info, showSymptoms = true)
            }
        }
    }
}

/** The summary, symptoms and care advice. Also used on the result screen. */
@Composable
fun DiseaseDetails(info: DiseaseInfo, showSymptoms: Boolean) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(LeafMint)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("About ${info.name}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(info.summary, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)

        if (showSymptoms && info.symptoms.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text("What to look for", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            info.symptoms.forEach { Text("• $it", fontSize = 13.sp) }
        }

        if (info.advice.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text("What to do", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            info.advice.forEach { Text("• $it", fontSize = 13.sp) }
        }

        Spacer(Modifier.height(6.dp))
        Text(DISCLAIMER, fontSize = 11.sp, color = InkSoft)
    }
}

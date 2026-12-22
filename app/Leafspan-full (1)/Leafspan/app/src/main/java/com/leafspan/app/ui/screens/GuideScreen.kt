package com.leafspan.app.ui.screens

import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leafspan.app.ui.components.FadeSlideIn
import com.leafspan.app.ui.components.IconTile
import com.leafspan.app.ui.components.pressScale
import com.leafspan.app.ui.theme.InkSoft
import com.leafspan.app.ui.theme.LeafGreen

private data class GuideStep(val icon: ImageVector, val title: String, val body: String)

private val steps = listOf(
    GuideStep(Icons.Filled.CameraAlt, "Capture a Single Leaf", "Position a single leaf flat within the camera frame."),
    GuideStep(Icons.Filled.WbSunny, "Ensure Clear Lighting", "Avoid harsh shadows, blurry focus, or messy backgrounds."),
    GuideStep(Icons.Filled.AutoAwesome, "AI Recognition & Warning", "Our offline model analyzes symptoms and assesses health."),
    GuideStep(Icons.Filled.Description, "Get Early Treatment Advice", "View early diagnosis, severity, and prevention tips."),
)

@Composable
fun GuideScreen(onBack: () -> Unit, onStart: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = LeafGreen)
            }
            Text("How to Use Leafspan", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            FadeSlideIn(0, Modifier.fillMaxWidth()) {
                Text(
                    "Simple 4-Step Scanning Guide",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                )
            }
            // Cards appear one after another
            steps.forEachIndexed { i, step ->
                FadeSlideIn(i + 1, Modifier.fillMaxWidth()) { StepCard(step) }
            }
            Spacer(Modifier.height(4.dp))
        }

        val startSource = remember { MutableInteractionSource() }
        FadeSlideIn(5, Modifier.fillMaxWidth()) {
            Button(
                onClick = onStart,
                interactionSource = startSource,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(52.dp)
                    .pressScale(startSource),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = LeafGreen),
            ) {
                Text("Got It, Start Scanning", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun StepCard(step: GuideStep) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(step.icon, size = 64.dp)
            Column(Modifier.padding(start = 14.dp)) {
                Text(step.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.height(2.dp))
                Text(step.body, fontSize = 12.sp, color = InkSoft)
            }
        }
    }
}

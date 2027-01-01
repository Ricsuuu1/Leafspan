package com.leafspan.app.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import com.leafspan.app.data.DataSource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leafspan.app.data.DiseaseInfo
import com.leafspan.app.data.ResultKind
import com.leafspan.app.data.ScanResult
import com.leafspan.app.ui.components.FadeSlideIn
import com.leafspan.app.ui.components.pressScale
import com.leafspan.app.ui.theme.InkSoft
import com.leafspan.app.ui.theme.LeafGreen
import com.leafspan.app.ui.theme.WarningAmber

private val AlertRed = Color(0xFFC62828)

private data class Banner(
    val color: Color,
    val icon: ImageVector,
    val title: String,
    val body: String,
)

private fun bannerFor(result: ScanResult): Banner {
    if (result.dataSource == DataSource.Online) {
        val title = if (result.isUnsure) "Online AI: Unsure" else "Online AI: ${result.label}"
        val body = if (!result.onlineDescription.isNullOrBlank()) {
            result.onlineDescription
        } else {
            "Plant: ${result.plant}. Condition: ${result.label}."
        }
        val color = if (result.isUnsure) InkSoft else if (result.isHealthy) LeafGreen else WarningAmber
        return Banner(color, Icons.Filled.ErrorOutline, title, body)
    }
    return when (result.kind) {
    ResultKind.NotALeaf -> Banner(
        InkSoft, Icons.Filled.ErrorOutline,
        "No leaf detected",
        "We could not find a leaf to check. Retake the photo with a single leaf filling the square, in good light.",
    )
    ResultKind.LowConfidence -> Banner(
        InkSoft, Icons.Filled.ErrorOutline,
        "Not sure, retake the photo",
        "The model could not identify the plant or condition with high confidence (${result.confidencePercent}%). Please retake the photo in clear light.",
    )
    ResultKind.Healthy -> Banner(
        LeafGreen, Icons.Filled.CheckCircle,
        "Looks healthy",
        "No disease detected on this ${result.plant} leaf (${result.confidencePercent}% confidence). Keep checking your plants regularly.",
    )
    ResultKind.Possible -> Banner(
        WarningAmber, Icons.Filled.ErrorOutline,
        "Possible ${result.label}",
        "The result is not certain (${result.confidencePercent}% confidence). Retake the photo in clear light and keep monitoring the plant.",
    )
    ResultKind.EarlyWarning -> {
        val bodyText = when (result.severity) {
            "High" -> "High severity: This disease can spread quickly. Isolate the plant from healthy ones and start treatment."
            "Moderate" -> "Moderate severity: Monitor the plant closely and follow care recommendations to prevent spread."
            else -> "Low severity: Mild condition. Follow general care advice to keep the plant healthy."
        }
        Banner(
            AlertRed, Icons.Filled.Warning,
            "Early Warning: ${result.label}",
            bodyText,
        )
    }
}}

@Composable
fun ResultScreen(photo: Bitmap?, result: ScanResult?, info: DiseaseInfo? = null, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = LeafGreen)
            }
            Text("Scan Result", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        }

        if (result == null) {
            Text("No scan yet.", modifier = Modifier.padding(16.dp), color = InkSoft)
            return
        }

        val banner = bannerFor(result)

        val iconPulse by rememberInfiniteTransition(label = "bannerPulse").animateFloat(
            initialValue = 1f,
            targetValue = if (result.kind == ResultKind.EarlyWarning) 1.18f else 1f,
            animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "bannerPulseScale",
        )

        var confidenceTarget by remember { mutableIntStateOf(0) }
        LaunchedEffect(result) { confidenceTarget = result.confidencePercent }
        val confidenceShown by animateIntAsState(confidenceTarget, tween(1000), label = "confidenceCount")

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Box(
                    Modifier
                        .background(
                            color = if (result.dataSource == DataSource.Online) WarningAmber.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = result.dataSourceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (result.dataSource == DataSource.Online) WarningAmber else InkSoft,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            if (photo != null) {
                FadeSlideIn(0, Modifier.fillMaxWidth()) {
                    Image(
                        bitmap = photo.asImageBitmap(),
                        contentDescription = "Scanned leaf",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.4f)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                }
            }

            FadeSlideIn(2, Modifier.fillMaxWidth()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(banner.color.copy(alpha = 0.12f))
                        .padding(14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        banner.icon,
                        contentDescription = null,
                        tint = banner.color,
                        modifier = Modifier
                            .size(28.dp)
                            .graphicsLayer {
                                scaleX = iconPulse
                                scaleY = iconPulse
                            },
                    )
                    Column(Modifier.padding(start = 12.dp)) {
                        Text(banner.title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = banner.color)
                        Spacer(Modifier.height(4.dp))
                        Text(banner.body, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            if (result.kind == ResultKind.LowConfidence && result.topCandidates.isNotEmpty()) {
                FadeSlideIn(3, Modifier.fillMaxWidth()) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            "Possible matches (not confirmed)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        result.topCandidates.forEach { candidate ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "${candidate.plant}: ${candidate.label}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    "${candidate.confidencePercent}%",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InkSoft,
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "These may all be wrong. Ask an agriculturist before treating your plant.",
                            fontSize = 12.sp,
                            color = InkSoft,
                            lineHeight = 15.sp,
                        )
                    }
                }
            }

            if (result.kind != ResultKind.NotALeaf && result.kind != ResultKind.LowConfidence) {
                FadeSlideIn(4, Modifier.fillMaxWidth()) { DetailRow("Plant", result.plant) }
                FadeSlideIn(5, Modifier.fillMaxWidth()) { DetailRow("Condition", result.label) }
                FadeSlideIn(6, Modifier.fillMaxWidth()) { DetailRow("Confidence", "$confidenceShown%") }
                FadeSlideIn(7, Modifier.fillMaxWidth()) { DetailRow("Severity", result.severity) }
                if (info != null) {
                    FadeSlideIn(8, Modifier.fillMaxWidth()) { DiseaseDetails(info, showSymptoms = false) }
                }
            }
        }

        val againSource = remember { MutableInteractionSource() }
        Button(
            onClick = onBack,
            interactionSource = againSource,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .height(52.dp)
                .pressScale(againSource),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = LeafGreen),
        ) {
            Text("Scan Another Leaf", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = InkSoft, fontSize = 14.sp)
        Text(value, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

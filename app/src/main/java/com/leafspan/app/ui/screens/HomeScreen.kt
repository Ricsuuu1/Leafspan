package com.leafspan.app.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.leafspan.app.data.db.ScanEntity
import com.leafspan.app.data.loadUprightBitmap
import com.leafspan.app.data.newPhotoUri
import com.leafspan.app.ui.components.FadeSlideIn
import com.leafspan.app.ui.components.IconTile
import com.leafspan.app.ui.components.LeafspanWordmark
import com.leafspan.app.ui.components.pressScale
import com.leafspan.app.ui.theme.InkSoft
import com.leafspan.app.ui.theme.LeafGreen
import com.leafspan.app.ui.theme.LeafMint
import com.leafspan.app.ui.theme.WarningAmber

@Composable
fun HomeScreen(
    onPhoto: (Bitmap) -> Unit,
    onOpenGuide: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenCare: () -> Unit,
    latest: ScanEntity?,
    onOpenLatest: () -> Unit,
    classifierError: String? = null,
) {
    val context = LocalContext.current

    var pendingUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val uri = pendingUri
        pendingUri = null
        if (saved && uri != null) loadUprightBitmap(context, uri)?.let(onPhoto)
    }
    val launchCamera: () -> Unit = {
        val uri = newPhotoUri(context)
        pendingUri = uri
        try {
            camera.launch(uri)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "No camera app found on this phone", Toast.LENGTH_LONG).show()
        }
    }

    var showRationale by remember { mutableStateOf(false) }
    var showDenied by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchCamera() else showDenied = true
    }
    val onScan: () -> Unit = {
        if (classifierError != null) {
            Toast.makeText(context, "Scanning disabled: Model failed to load", Toast.LENGTH_SHORT).show()
        } else {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
            if (granted) launchCamera() else showRationale = true
        }
    }

    if (showRationale) {
        AlertDialog(
            onDismissRequest = { showRationale = false },
            title = { Text("Allow camera access") },
            text = { Text("Leafspan uses your camera to take a photo of the leaf so it can check for early symptoms. Photos are checked offline or sent securely to Google when Online AI is enabled.") },
            confirmButton = {
                TextButton(onClick = {
                    showRationale = false
                    permission.launch(Manifest.permission.CAMERA)
                }) { Text("Continue") }
            },
            dismissButton = { TextButton(onClick = { showRationale = false }) { Text("Not now") } },
        )
    }
    if (showDenied) {
        AlertDialog(
            onDismissRequest = { showDenied = false },
            title = { Text("Camera permission needed") },
            text = { Text("Allow the camera in Settings to take photos, or use Upload from Gallery instead.") },
            confirmButton = {
                TextButton(onClick = {
                    showDenied = false
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")),
                    )
                }) { Text("Open Settings") }
            },
            dismissButton = { TextButton(onClick = { showDenied = false }) { Text("Cancel") } },
        )
    }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && classifierError == null) loadUprightBitmap(context, uri)?.let(onPhoto)
    }

    val pulse = rememberInfiniteTransition(label = "scanPulse")
    val pulseScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = if (classifierError == null) 1.03f else 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scanPulseScale",
    )
    val scanSource = remember { MutableInteractionSource() }
    val gallerySource = remember { MutableInteractionSource() }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        FadeSlideIn(0, Modifier.fillMaxWidth()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LeafspanWordmark(Modifier.weight(1f))
                IconButton(onClick = onOpenAlerts) {
                    Icon(Icons.Filled.Notifications, contentDescription = "Notifications", tint = InkSoft)
                }
            }
        }

        if (classifierError != null) {
            FadeSlideIn(1, Modifier.fillMaxWidth()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = Color(0xFFC62828))
                        Spacer(Modifier.size(10.dp))
                        Text(
                            "Model Error: $classifierError\nScanning is disabled.",
                            color = Color(0xFFC62828),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        FadeSlideIn(1, Modifier.fillMaxWidth()) { HeroCard(onClick = onOpenGuide) }
        Spacer(Modifier.height(16.dp))

        FadeSlideIn(2, Modifier.fillMaxWidth()) {
            Button(
                onClick = onScan,
                enabled = classifierError == null,
                interactionSource = scanSource,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .graphicsLayer {
                        scaleX = pulseScale
                        scaleY = pulseScale
                    }
                    .pressScale(scanSource),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = LeafGreen),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.height(6.dp))
                    Text("Take Photo / Scan Leaf", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        FadeSlideIn(3, Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = {
                    if (classifierError == null) {
                        gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    } else {
                        Toast.makeText(context, "Scanning disabled: Model failed to load", Toast.LENGTH_SHORT).show()
                    }
                },
                enabled = classifierError == null,
                interactionSource = gallerySource,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .pressScale(gallerySource),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Icon(Icons.Outlined.Image, contentDescription = null, tint = if (classifierError == null) LeafGreen else InkSoft)
                Spacer(Modifier.size(8.dp))
                Text("Upload from Gallery", color = MaterialTheme.colorScheme.onSurface)
            }
        }
        Spacer(Modifier.height(16.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FadeSlideIn(4, Modifier.weight(1f)) {
                QuickTile("Scan History", Icons.Filled.History, onOpenHistory)
            }
            FadeSlideIn(5, Modifier.weight(1f)) {
                QuickTile("Disease Library", Icons.Filled.MenuBook, onOpenLibrary)
            }
            FadeSlideIn(6, Modifier.weight(1f)) {
                QuickTile("Warning Alerts", Icons.Filled.Warning, onOpenAlerts, tint = WarningAmber)
            }
            FadeSlideIn(7, Modifier.weight(1f)) {
                QuickTile("Care Guides", Icons.Filled.Spa, onOpenCare)
            }
        }
        Spacer(Modifier.height(16.dp))

        FadeSlideIn(8, Modifier.fillMaxWidth()) { RecentScanCard(latest, onOpenLatest) }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun HeroCard(onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }

    val sway by rememberInfiniteTransition(label = "sway").animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(2000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "swayAngle",
    )

    Row(
        Modifier
            .fillMaxWidth()
            .pressScale(source, pressedScale = 0.97f)
            .clip(RoundedCornerShape(16.dp))
            .background(LeafMint)
            .clickable(interactionSource = source, indication = LocalIndication.current, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "Scan your plant leaf for early symptoms.",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(6.dp))
            Text("Tap to see how to use Leafspan", fontSize = 12.sp, color = InkSoft)
        }
        Spacer(Modifier.size(12.dp))
        Box {
            Icon(
                Icons.Filled.Eco,
                contentDescription = null,
                tint = LeafGreen,
                modifier = Modifier
                    .size(64.dp)
                    .graphicsLayer {
                        rotationZ = sway
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    },
            )
            Icon(
                Icons.Filled.PhoneAndroid,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .size(52.dp)
                    .padding(start = 24.dp),
            )
        }
    }
}

@Composable
private fun QuickTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    tint: Color = LeafGreen,
) {
    val source = remember { MutableInteractionSource() }
    Card(
        onClick = onClick,
        interactionSource = source,
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(source, pressedScale = 0.92f),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
            Spacer(Modifier.height(4.dp))
            Text(
                label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                lineHeight = 13.sp,
            )
        }
    }
}

@Composable
private fun RecentScanCard(scan: ScanEntity?, onOpen: () -> Unit) {
    Card(
        onClick = onOpen,
        enabled = scan != null,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                if (scan == null) {
                    Text("No scans yet", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("Scan a leaf and your latest result shows up here.", fontSize = 12.sp, color = InkSoft)
                } else {
                    Text("Recent Scan: ${scan.plant}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("• ${scan.label} (${scan.confidencePercent}%)", fontSize = 12.sp, color = InkSoft)
                    Text("• Severity: ${scan.severity}", fontSize = 12.sp, color = InkSoft)
                }
            }
            IconTile(Icons.Filled.Eco, size = 64.dp)
        }
    }
}

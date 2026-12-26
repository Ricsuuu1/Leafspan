package com.leafspan.app.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leafspan.app.data.ResultKind
import com.leafspan.app.data.db.ScanEntity
import com.leafspan.app.ui.theme.InkSoft
import com.leafspan.app.ui.theme.LeafGreen
import com.leafspan.app.ui.theme.WarningAmber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Saved scans, newest first. Also used for Warning Alerts (a filtered list). */
@Composable
fun HistoryScreen(
    title: String,
    emptyMessage: String,
    scans: List<ScanEntity>,
    onOpen: (ScanEntity) -> Unit,
    onDelete: (ScanEntity) -> Unit,
    onBack: (() -> Unit)? = null,
) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = LeafGreen)
                }
            } else {
                Box(Modifier.padding(start = 12.dp))
            }
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
        }

        if (scans.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(emptyMessage, color = InkSoft, textAlign = TextAlign.Center, modifier = Modifier.padding(32.dp))
            }
        } else {
            LazyColumn(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(scans, key = { it.id }) { scan ->
                    ScanRow(scan, onOpen = { onOpen(scan) }, onDelete = { onDelete(scan) })
                }
            }
        }
    }
}

@Composable
private fun ScanRow(scan: ScanEntity, onOpen: () -> Unit, onDelete: () -> Unit) {
    val thumb by produceState<Bitmap?>(null, scan.photoPath) {
        value = withContext(Dispatchers.IO) {
            val options = BitmapFactory.Options().apply { inSampleSize = 4 }
            BitmapFactory.decodeFile(scan.photoPath, options)
        }
    }
    val kind = scan.toResult().kind
    val statusColor = when (kind) {
        ResultKind.EarlyWarning -> androidx.compose.ui.graphics.Color(0xFFC62828)
        ResultKind.Possible -> WarningAmber
        ResultKind.Healthy -> LeafGreen
        ResultKind.LowConfidence -> InkSoft
        ResultKind.NotALeaf -> InkSoft
    }
    val statusText = when (kind) {
        ResultKind.EarlyWarning -> "Early warning"
        ResultKind.Possible -> "Possible"
        ResultKind.Healthy -> "Healthy"
        ResultKind.LowConfidence -> "Not sure"
        ResultKind.NotALeaf -> "No leaf detected"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            val bitmap = thumb
            Box(
                Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(10.dp)),
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text("${scan.plant}: ${scan.label}", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text("$statusText · ${scan.confidencePercent}%", color = statusColor, fontSize = 12.sp)
                Text(formatDate(scan.timestamp), color = InkSoft, fontSize = 11.sp)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete scan", tint = InkSoft)
            }
        }
    }
}

private fun formatDate(millis: Long): String =
    SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault()).format(Date(millis))

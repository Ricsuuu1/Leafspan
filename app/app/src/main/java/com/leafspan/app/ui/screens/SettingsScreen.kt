package com.leafspan.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leafspan.app.ui.theme.InkSoft

@Composable
fun SettingsScreen(scanCount: Int, onClearHistory: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Settings", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)

        Text(
            "Your scans are saved only on this phone. Nothing is uploaded.",
            color = InkSoft,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 12.dp, bottom = 12.dp),
        )
        OutlinedButton(
            onClick = { confirm = true },
            enabled = scanCount > 0,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
        ) {
            Text(if (scanCount > 0) "Clear scan history ($scanCount)" else "Scan history is empty")
        }
        Text("Leafspan 1.0 · works offline", color = InkSoft, fontSize = 12.sp, modifier = Modifier.padding(top = 16.dp))
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Clear scan history?") },
            text = { Text("All saved scans and their photos will be removed from this phone.") },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    onClearHistory()
                }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
        )
    }
}

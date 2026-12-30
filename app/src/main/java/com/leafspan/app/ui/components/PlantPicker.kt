package com.leafspan.app.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leafspan.app.data.PlantChoice

private val plantNames = mapOf(
    "guava" to "Guava",
    "kamatis" to "Tomato (Kamatis)",
    "malunggay" to "Moringa (Malunggay)",
    "sili" to "Chili (Sili)",
    "sitaw" to "Yardlong Bean (Sitaw)",
    "talong" to "Eggplant (Talong)",
)

/** A row of chips, one for each plant found in assets/labels.txt. */
@Composable
fun PlantPicker(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val plants = remember {
        runCatching {
            context.assets.open("labels.txt").bufferedReader().use { it.readLines() }
                .map { it.trim() }
                .filter { it.isNotEmpty() && it != "not_a_leaf" }
                .map { it.substringBefore('_') }
                .distinct()
        }.getOrDefault(emptyList())
    }

    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Text("Which plant is this?", fontSize = 13.sp)
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            plants.forEach { plant ->
                FilterChip(
                    selected = PlantChoice.selected == plant,
                    onClick = { PlantChoice.selected = plant },
                    label = { Text(plantNames[plant] ?: plant.replaceFirstChar { it.uppercase() }) },
                )
            }
        }
    }
}

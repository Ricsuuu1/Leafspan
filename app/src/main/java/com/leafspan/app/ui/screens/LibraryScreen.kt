package com.leafspan.app.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leafspan.app.data.DiseaseInfo
import com.leafspan.app.data.DiseaseLibrary
import com.leafspan.app.ui.theme.InkSoft
import com.leafspan.app.ui.theme.LeafGreen
import com.leafspan.app.ui.theme.LeafMint

private const val HEALTHY_PREFIX = "healthy:"

/** The offline disease library, grouped by plant. */
@Composable
fun LibraryScreen(library: DiseaseLibrary, onOpen: (DiseaseInfo) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    // Every typed word must appear in the plant name, disease name or their other names
    val words = query.trim().split(" ").filter { it.isNotEmpty() }
    // A "Healthy" entry for each plant. It is made here and not in the JSON file,
    // because the app treats every entry in that file as a disease.
    val healthy = library.items.distinctBy { it.plant }.map {
        it.copy(
            id = "$HEALTHY_PREFIX${it.plant}",
            name = "Healthy",
            aliases = listOf("Healthy leaf"),
        )
    }
    val matches = (healthy + library.items).filter { info ->
        val text = (listOf(info.plant, info.name) + info.plantAliases + info.aliases).joinToString(" ")
        words.all { text.contains(it, ignoreCase = true) }
    }
    val grouped = matches.groupBy { it.plant }
    Column(Modifier.fillMaxSize()) {
        Text(
            "Disease Library",
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp),
        )
        if (library.items.isEmpty()) {
            Text("The library could not be loaded.", color = InkSoft, modifier = Modifier.padding(16.dp))
        } else {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search plant or disease") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            )
            if (matches.isEmpty()) {
                Text("No results for \"$query\".", color = InkSoft, modifier = Modifier.padding(16.dp))
            }
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                grouped.forEach { (plant, diseases) ->
                    item(key = "header_$plant") {
                        Text(plant, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(top = 8.dp))
                    }
                    items(diseases, key = { it.id }) { info ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !info.id.startsWith(HEALTHY_PREFIX)) { onOpen(info) },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        ) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                PlantPicture(info.id, info.plant)
                                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                    Text(info.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    val detail = if (info.id.startsWith(HEALTHY_PREFIX)) {
                                        "Even green colour, no spots, curling or holes"
                                    } else {
                                        "Severity: ${info.severity}"
                                    }
                                    Text(detail, color = InkSoft, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * A disease shows assets/plants/<disease id>.jpg, or else a leaf icon.
 * The Healthy entry shows the plant's picture (for example okra.jpg), or else a leaf icon.
 */
@Composable
private fun PlantPicture(id: String, plant: String) {
    val context = LocalContext.current
    // "Yardlong Bean (Sitaw)" becomes "yardlong_bean"
    val name = plant.substringBefore(" (").trim().lowercase().replace(" ", "_")
    val picture = remember(id, name) {
        // Only the Healthy entry may use the plant's picture
        val file = if (id.startsWith(HEALTHY_PREFIX)) name else id
        runCatching {
            context.assets.open("plants/$file.jpg").use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
        }.getOrNull()
    }
    val shape = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp))
    if (picture != null) {
        Image(picture, contentDescription = plant, contentScale = ContentScale.Crop, modifier = shape)
    } else {
        Box(shape.background(LeafMint), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Eco, contentDescription = null, tint = LeafGreen)
        }
    }
}
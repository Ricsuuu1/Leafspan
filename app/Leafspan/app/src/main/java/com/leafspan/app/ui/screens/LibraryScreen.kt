package com.leafspan.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leafspan.app.data.DiseaseInfo
import com.leafspan.app.data.DiseaseLibrary
import com.leafspan.app.ui.theme.InkSoft

/** The offline disease library, grouped by plant. */
@Composable
fun LibraryScreen(library: DiseaseLibrary, onOpen: (DiseaseInfo) -> Unit) {
    val grouped = library.items.groupBy { it.plant }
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
                                .clickable { onOpen(info) },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        ) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(info.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Text("Severity: ${info.severity}", color = InkSoft, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.leafspan.app.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** The plant the user picked before scanning, as the labels.txt prefix (for example "guava"). */
object PlantChoice {
    var selected by mutableStateOf<String?>(null)
}

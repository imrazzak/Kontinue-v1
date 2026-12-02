package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.SentimentDissatisfied
import androidx.compose.material.icons.rounded.SentimentNeutral
import androidx.compose.material.icons.rounded.SentimentSatisfied
import androidx.compose.material.icons.rounded.SentimentVerySatisfied
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.ui.graphics.vector.ImageVector

fun levelIconForKey(key: String): ImageVector = when (key) {
    "clown" -> Icons.Rounded.SentimentVerySatisfied
    "noob" -> Icons.Rounded.SentimentDissatisfied
    "novice" -> Icons.Rounded.SentimentNeutral
    "average" -> Icons.Rounded.SentimentSatisfied
    "advanced" -> Icons.Rounded.Shield
    "sigma" -> Icons.Rounded.Bolt
    "chad" -> Icons.Rounded.FitnessCenter
    "abschad" -> Icons.Rounded.LocalFireDepartment
    "giga" -> Icons.Rounded.AutoAwesome
    "mountain" -> Icons.Rounded.Landscape
    "crown" -> Icons.Rounded.WorkspacePremium
    else -> Icons.Rounded.PlayCircleOutline
}

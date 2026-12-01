package com.herberthorst.bibelquiz.ui.stories

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.herberthorst.bibelquiz.stories.Keyword
import com.herberthorst.bibelquiz.ui.theme.LocalQuizColors

/**
 * Stichwörter als Reihe kleiner Felder: getroffene grün mit Wort, offene grau mit „?“
 * (oder mit Wort, wenn [revealAll], z. B. nach dem Auflösen und im Editor).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeywordChips(keywords: List<Keyword>, found: Set<Int>, revealAll: Boolean, modifier: Modifier = Modifier) {
    if (keywords.isEmpty()) return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.testTag("keywords"),
    ) {
        keywords.forEachIndexed { i, keyword ->
            val hit = i in found
            val colors = LocalQuizColors.current
            val scheme = MaterialTheme.colorScheme
            val container by animateColorAsState(if (hit) colors.correctContainer else scheme.surfaceContainerHigh, label = "keyword")
            Surface(
                shape = CircleShape,
                color = container,
                contentColor = if (hit) colors.onCorrectContainer else scheme.onSurfaceVariant,
                border = if (hit) BorderStroke(1.5.dp, colors.correct) else null,
                modifier = Modifier.testTag(if (hit) "keywordFound_$i" else "keywordOpen_$i"),
            ) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (hit) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.correct, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        if (hit || revealAll) keyword.word else "?",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (keyword.core) FontWeight.Bold else FontWeight.Medium,
                        modifier = if (!hit && !revealAll) Modifier.padding(horizontal = 8.dp) else Modifier,
                    )
                }
            }
        }
    }
}

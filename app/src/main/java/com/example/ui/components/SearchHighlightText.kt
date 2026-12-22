package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.services.SearchExecutionResult
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VaultEmerald

/**
 * Returns an AnnotatedString highlighting all case-insensitive occurrences of [terms].
 */
fun buildHighlightedText(
    text: String,
    terms: List<String>,
    highlightTextColor: Color = ObsidianVoid,
    highlightBackground: Color = ElectricCyan.copy(alpha = 0.85f),
): AnnotatedString {
    if (text.isEmpty() || terms.isEmpty()) return AnnotatedString(text)
    val cleanTerms = terms.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct()
    if (cleanTerms.isEmpty()) return AnnotatedString(text)

    val lower = text.lowercase()
    val ranges = mutableListOf<IntRange>()
    for (term in cleanTerms) {
        var idx = 0
        while (idx < lower.length) {
            val found = lower.indexOf(term, idx)
            if (found == -1) break
            ranges += found until (found + term.length)
            idx = found + term.length
        }
    }
    if (ranges.isEmpty()) return AnnotatedString(text)

    // Merge overlapping/adjacent ranges so SpanStyle application stays crisp
    val sorted = ranges.sortedBy { it.first }
    val merged = mutableListOf<IntRange>()
    for (r in sorted) {
        val last = merged.lastOrNull()
        if (last == null || r.first > last.last + 1) {
            merged += r
        } else {
            merged[merged.lastIndex] = last.first..maxOf(last.last, r.last)
        }
    }

    return buildAnnotatedString {
        append(text)
        for (range in merged) {
            addStyle(
                style = SpanStyle(
                    color = highlightTextColor,
                    background = highlightBackground,
                    fontWeight = FontWeight.SemiBold,
                ),
                start = range.first,
                end = (range.last + 1).coerceAtMost(text.length),
            )
        }
    }
}

/**
 * Compact status strip shown beneath the search bar describing local RAM search results,
 * locked-note protection, and folder scope.
 */
@Composable
fun SearchStatusBar(
    result: SearchExecutionResult,
    visibleNoteCount: Int,
    onToggleAllFolders: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(visible = result.isActive || result.isSearching) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.04f))
                .padding(horizontal = 10.dp, vertical = 5.dp)
                .testTag("search_status_bar"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                if (result.isSearching) {
                    CircularProgressIndicator(
                        strokeWidth = 1.6.dp,
                        color = ElectricCyan,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = "Searching encrypted vault…",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = "Zero-disk local search",
                        tint = VaultEmerald,
                        modifier = Modifier.size(13.dp),
                    )
                    val summary = buildString {
                        append("$visibleNoteCount ")
                        append(if (visibleNoteCount == 1) "note" else "notes")
                        if (result.totalOccurrences > 0) {
                            append(" · ${result.totalOccurrences} ")
                            append(if (result.totalOccurrences == 1) "hit" else "hits")
                        }
                        if (result.skippedLockedBodies > 0) {
                            append(" · ${result.skippedLockedBodies} locked skipped")
                        }
                    }
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = if (result.skippedLockedBodies > 0) CyberViolet else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Surface(
                onClick = onToggleAllFolders,
                shape = RoundedCornerShape(8.dp),
                color = if (result.searchAllFolders) ElectricCyan.copy(alpha = 0.20f) else Color.Transparent,
                border = BorderStroke(
                    0.8.dp,
                    if (result.searchAllFolders) ElectricCyan else TextMuted.copy(alpha = 0.45f),
                ),
                modifier = Modifier.testTag("search_all_folders_toggle"),
            ) {
                Text(
                    text = if (result.searchAllFolders) "All folders" else "This folder",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = if (result.searchAllFolders) ElectricCyan else TextMuted,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                )
            }
        }
    }
}

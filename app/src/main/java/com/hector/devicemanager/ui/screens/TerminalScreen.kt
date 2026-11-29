package com.hector.devicemanager.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hector.devicemanager.components.GlassCommandCard
import com.hector.devicemanager.models.TerminalLevel
import com.hector.devicemanager.models.TerminalLogEntry
import com.hector.devicemanager.theme.JetBrainsMonoFontFamily
import com.hector.devicemanager.theme.LocalHectorColors
import com.hector.devicemanager.utilities.FormatUtils

@Composable
fun TerminalScreen(
    logs: List<TerminalLogEntry>,
    onClearLogs: () -> Unit
) {
    val context = LocalContext.current
    val hectorColors = LocalHectorColors.current
    var selectedLevel by remember { mutableStateOf<TerminalLevel?>(null) }

    val filtered = remember(logs, selectedLevel) {
        logs.filter { selectedLevel == null || it.level == selectedLevel }.asReversed()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("terminal_screen")
    ) {
        GlassCommandCard(accentColor = hectorColors.accentGreen) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "HECTOR TERMINAL",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = hectorColors.accentGreen
                    )
                    Text(
                        text = "Genuine application event log (non-root, no arbitrary shell)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        val text = logs.joinToString("\n") { entry ->
                            "[${FormatUtils.formatShortTime(entry.timestampMillis)}] [${entry.level.tag}] [${entry.source}] ${entry.message}"
                        }
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "HECTOR Terminal Event Log")
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Export HECTOR Log"))
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.Share, contentDescription = "Export terminal log")
                }
                IconButton(
                    onClick = onClearLogs,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("terminal_clear_button")
                ) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear terminal log")
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = selectedLevel == null,
                    onClick = { selectedLevel = null },
                    label = { Text("ALL (${logs.size})", style = MaterialTheme.typography.labelSmall) }
                )
            }
            items(TerminalLevel.entries) { level ->
                FilterChip(
                    selected = selectedLevel == level,
                    onClick = { selectedLevel = if (selectedLevel == level) null else level },
                    label = { Text(level.tag, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(filtered, key = { it.id }) { entry ->
                val tagColor = when (entry.level) {
                    TerminalLevel.OK -> hectorColors.accentGreen
                    TerminalLevel.INFO -> hectorColors.accentCyan
                    TerminalLevel.WARN -> hectorColors.warningOrange
                    TerminalLevel.SEC -> hectorColors.accentCyan
                    TerminalLevel.ERROR -> hectorColors.dangerRed
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = FormatUtils.formatShortTime(entry.timestampMillis),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = hectorColors.textMuted
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "[${entry.level.tag}]",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = tagColor
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "[${entry.source}] ${entry.message}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

package io.github.kolod.bridgeszp.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.kolod.bridgeszp.TrafficRules
import io.github.kolod.bridgeszp.statusLabel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val timeOnly = DateTimeFormatter.ofPattern("HH:mm")
private val dateTime = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")

/** "HH:mm" today, "dd.MM.yyyy HH:mm" otherwise, in the phone's time zone. */
fun formatMoment(epochMs: Long, zone: ZoneId = ZoneId.systemDefault()): String {
    val moment = Instant.ofEpochMilli(epochMs).atZone(zone)
    return if (moment.toLocalDate() == LocalDate.now(zone)) moment.format(timeOnly) else moment.format(dateTime)
}

@Composable
fun StatusChip(statusId: Int, status: String, modifier: Modifier = Modifier) {
    val colors = statusColors(TrafficRules.kindOf(statusId, status))
    Surface(color = colors.container, contentColor = colors.content, shape = MaterialTheme.shapes.small, modifier = modifier) {
        Text(
            text = statusLabel(LocalContext.current, statusId, status),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

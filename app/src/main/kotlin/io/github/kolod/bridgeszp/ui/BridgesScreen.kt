package io.github.kolod.bridgeszp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.kolod.bridgeszp.BridgesUiState
import io.github.kolod.bridgeszp.Location
import io.github.kolod.bridgeszp.R
import io.github.kolod.bridgeszp.StatusKind
import io.github.kolod.bridgeszp.TrafficRules

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BridgesScreen(
    state: BridgesUiState,
    onRefresh: () -> Unit,
    onHistory: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.title_bridges)) },
                actions = {
                    // Accessible alternative to pull-to-refresh.
                    IconButton(onClick = onRefresh, enabled = !state.refreshing) {
                        Icon(painterResource(R.drawable.ic_refresh), stringResource(R.string.action_refresh))
                    }
                    IconButton(onClick = onHistory) {
                        Icon(painterResource(R.drawable.ic_history), stringResource(R.string.action_history))
                    }
                },
            )
        },
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = onRefresh,
            modifier = Modifier.padding(innerPadding).fillMaxSize(),
        ) {
            val locations = state.stored.snapshot?.locations.orEmpty()
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                if (state.offline) {
                    item {
                        val checked = state.stored.lastCheckAt
                        Banner(
                            if (checked != null && locations.isNotEmpty()) stringResource(R.string.offline_with_data, formatMoment(checked))
                            else stringResource(R.string.offline_no_data),
                        )
                    }
                }
                if (locations.isEmpty()) {
                    if (!state.offline) item { Text(stringResource(R.string.loading), style = MaterialTheme.typography.bodyLarge) }
                } else {
                    item { Summary(locations) }
                    items(locations, key = { it.id }) { LocationCard(it) }
                    item { Footer(state.stored.lastCheckAt) }
                }
            }
        }
    }
}

@Composable
private fun Banner(text: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
        Text(text, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(16.dp))
    }
}

@Composable
private fun Summary(locations: List<Location>) {
    val closed = locations.count { TrafficRules.kindOf(it.statusId, it.status) == StatusKind.CLOSED }
    val kind = if (closed == 0) StatusKind.OPEN else StatusKind.CLOSED
    val colors = statusColors(kind)
    Card(colors = CardDefaults.cardColors(containerColor = colors.container, contentColor = colors.content)) {
        Text(
            text = if (closed == 0) stringResource(R.string.summary_all_open) else pluralStringResource(R.plurals.summary_closed, closed, closed),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.fillMaxWidth().padding(20.dp),
        )
    }
}

@Composable
private fun LocationCard(location: Location) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    location.location,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                StatusChip(location.statusId, location.status)
            }
            location.updateDate?.let {
                Text(stringResource(R.string.status_since, it), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Details(location.direction, location.detourDescription, location.comm)
        }
    }
}

@Composable
fun Details(direction: String?, detour: String?, comment: String?) {
    direction?.takeIf { it.isNotBlank() }?.let { Text(stringResource(R.string.direction, it), style = MaterialTheme.typography.bodyMedium) }
    detour?.takeIf { it.isNotBlank() }?.let { Text(stringResource(R.string.detour, it), style = MaterialTheme.typography.bodyMedium) }
    comment?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
}

@Composable
private fun Footer(lastCheckAt: Long?) {
    Column(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        lastCheckAt?.let {
            Text(stringResource(R.string.checked_at, formatMoment(it)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(stringResource(R.string.source), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

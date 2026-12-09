package com.solarsearch.ui.horizon

import com.solarsearch.ui.common.hm
import com.solarsearch.ui.common.dateLong
import com.solarsearch.ui.common.distance
import com.solarsearch.ui.common.degrees
import com.solarsearch.ui.common.res
import com.solarsearch.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.solarsearch.core.astro.Alignment as Passage
import com.solarsearch.core.astro.Body
import com.solarsearch.ui.AppState
import com.solarsearch.ui.AppViewModel
import com.solarsearch.ui.common.cardinal
import kotlin.math.abs


/** Panneau « Alignement » : choix de la cible et passages du soleil et de la lune sur 12 mois. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlignPanel(
    state: AppState,
    vm: AppViewModel,
    onPickOnHorizon: () -> Unit,
    onPassage: (Passage) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    Surface(
        modifier.widthIn(max = 380.dp),
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 3.dp,
        shadowElevation = 6.dp,
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.align_title), style = MaterialTheme.typography.titleSmall)
            val target = state.alignTarget
            if (target == null) {
                Text(
                    stringResource(R.string.align_intro),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("🎯 ${target.name}", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            stringResource(R.string.target_info, deg(target.azimuth), cardinal(target.azimuth), deg(target.elevation)) +
                                (target.distanceM?.let { " · ${distance(it)}" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = vm::clearTarget) { Text(stringResource(R.string.clear)) }
                }
                // Sommet choisi par son nom mais masqué par un relief plus proche.
                val horizon = state.horizon?.at(target.azimuth)
                if (target.distanceM != null && horizon != null && horizon > target.elevation + 0.2) {
                    Text(
                        stringResource(R.string.hidden_by_closer, deg(horizon)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onPickOnHorizon, enabled = state.horizon != null) { Text(stringResource(R.string.tap_terrain)) }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it; vm.searchTarget(it) },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.search_summit)) },
                trailingIcon = { if (state.targetSearching) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) },
                modifier = Modifier.fillMaxWidth(),
            )
            if (state.targetResults.isNotEmpty()) {
                LazyColumn(Modifier.heightIn(max = 180.dp)) {
                    items(state.targetResults) { p ->
                        Text(
                            p.name,
                            Modifier.fillMaxWidth().clickable { query = ""; vm.setTargetPlace(p) }.padding(vertical = 8.dp),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        HorizontalDivider()
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Body.entries.forEach { b ->
                    FilterChip(
                        selected = b in state.alignBodies,
                        onClick = {
                            val next = if (b in state.alignBodies) state.alignBodies - b else state.alignBodies + b
                            if (next.isNotEmpty()) vm.setAlignBodies(next)
                        },
                        label = { Text("${b.symbol} ${stringResource(b.res)}") },
                    )
                }
            }
            when {
                target == null -> Unit
                state.aligning -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("  " + stringResource(R.string.align_searching), style = MaterialTheme.typography.bodySmall)
                }
                state.alignments.isEmpty() -> Text(
                    stringResource(R.string.align_none),
                    style = MaterialTheme.typography.bodySmall,
                )
                else -> {
                    Text(
                        stringResource(R.string.align_count, state.alignments.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    LazyColumn(Modifier.heightIn(max = 300.dp)) {
                        items(state.alignments) { a -> PassageRow(a, state, onPassage) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PassageRow(a: Passage, state: AppState, onPassage: (Passage) -> Unit) {
    val t = a.time.atZone(state.zone)
    Row(
        Modifier.fillMaxWidth().clickable { onPassage(a) }.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(a.body.symbol, fontSize = 20.sp, modifier = Modifier.width(32.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "${t.format(dateLong())} · ${t.toLocalTime().hm()}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (a.touches) FontWeight.SemiBold else FontWeight.Normal,
            )
            Text(
                listOfNotNull(
                    stringResource(if (a.rising) R.string.rising else R.string.setting),
                    when {
                        abs(a.offset) <= a.radius * 0.4 -> stringResource(R.string.centered)
                        a.touches -> stringResource(R.string.disc_on_target)
                        a.offset > 0 -> stringResource(R.string.above, deg(a.offset))
                        else -> stringResource(R.string.below, deg(-a.offset))
                    },
                    a.illumination?.let { stringResource(R.string.illum_pct, (it * 100).toInt()) },
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = if (a.touches) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun deg(v: Double) = degrees(v)

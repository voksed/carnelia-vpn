package com.carnelia.vpn.ui

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carnelia.vpn.ProbeResultRow
import com.carnelia.vpn.R
import com.carnelia.vpn.core.BypassProbe
import com.carnelia.vpn.core.ProbeLog
import com.carnelia.vpn.core.desync.DesyncStrategy
import com.carnelia.vpn.utils.PrefsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val RANGE_RE = Regex("""^\d{1,4}(-\d{1,4})?$""")

private fun parseRange(text: String, min: Int, max: Int): IntRange? {
    if (!RANGE_RE.matches(text)) return null
    val parts = text.split("-").map { it.toInt() }
    if (parts.any { it !in min..max }) return null
    return if (parts.size == 1) parts[0]..parts[0] else if (parts[0] <= parts[1]) parts[0]..parts[1] else null
}

/**
 * Manual control over the bypass: which engine delivers the TLS hello (Xray fragmentation or the
 * desync proxy), every parameter of it, DNS over HTTPS and the QUIC drop. Changes are saved as
 * they are typed, and the "check" button runs the current configuration against the site list.
 */
@Composable
fun StrategyEditorCard(hosts: () -> List<String>, busy: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val storedDesync = PrefsManager.getDesyncStrategy(context)
    val initialDesync = remember { DesyncStrategy.decode(storedDesync) }
    var useDesync by remember { mutableStateOf(storedDesync.isNotEmpty()) }

    // Xray fragmentation
    var length by remember { mutableStateOf(PrefsManager.getProbedFragmentLength(context).ifEmpty { "10-30" }) }
    var interval by remember { mutableStateOf(PrefsManager.getProbedFragmentInterval(context).ifEmpty { "10-20" }) }

    // Desync proxy
    var recordSplit by remember { mutableStateOf(initialDesync?.recordSplit != null) }
    var recordAt by remember { mutableStateOf((initialDesync?.recordSplit?.offset ?: 1).toString()) }
    var tcpSplit by remember { mutableStateOf(initialDesync?.splits?.isNotEmpty() ?: true) }
    var tcpAt by remember { mutableStateOf((initialDesync?.splits?.firstOrNull()?.offset ?: 1).toString()) }
    var oob by remember { mutableStateOf(initialDesync?.oobAfterFirst ?: false) }
    var disorder by remember { mutableStateOf(initialDesync?.disorderFirst ?: false) }
    var delay by remember { mutableStateOf((initialDesync?.delayMs ?: 0).toString()) }

    var doh by remember { mutableStateOf(PrefsManager.isProbeDohNeeded(context)) }
    var blockQuic by remember { mutableStateOf(PrefsManager.isQuicBlockEnabled(context)) }

    var checking by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf(listOf<BypassProbe.SiteResult>()) }

    fun currentDesync(): DesyncStrategy = DesyncStrategy(
        recordSplit = if (recordSplit) DesyncStrategy.Pos(true, recordAt.toIntOrNull() ?: 1) else null,
        splits = if (tcpSplit) listOf(DesyncStrategy.Pos(true, tcpAt.toIntOrNull() ?: 1)) else emptyList(),
        oobAfterFirst = oob,
        disorderFirst = disorder,
        delayMs = (delay.toIntOrNull() ?: 0).coerceIn(0, 200)
    )

    /** Writes the form into preferences; invalid numbers are simply not saved until fixed. */
    fun save() {
        if (useDesync) {
            PrefsManager.setDesyncStrategy(context, currentDesync().encode())
        } else {
            PrefsManager.setDesyncStrategy(context, "")
            if (parseRange(length, 1, 1500) != null && parseRange(interval, 0, 500) != null) {
                PrefsManager.setProbedFragment(context, length, interval)
            }
        }
    }

    fun check() {
        val list = hosts()
        ProbeLog.attach(context.filesDir)
        BypassProbe.logger = ProbeLog::add
        ProbeLog.add("=== configuration check, ${if (useDesync) "desync " + currentDesync().encode() else "fragments $length / $interval"}, ${list.size} sites")
        checking = true
        results = emptyList()
        scope.launch {
            withContext(Dispatchers.IO) {
                val fragment = if (useDesync) null else {
                    val l = parseRange(length, 1, 1500)
                    val i = parseRange(interval, 0, 500)
                    if (l == null || i == null) null else BypassProbe.Strategy(l, i)
                }
                val desync = if (useDesync) currentDesync() else null
                BypassProbe.checkCurrent(list, fragment, desync) { results = results + it }
            }
            checking = false
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.se_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(stringResource(R.string.se_desc), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp)

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !useDesync,
                    onClick = { useDesync = false; save() },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text(stringResource(R.string.se_engine_xray), fontSize = 12.sp, maxLines = 1) }
                SegmentedButton(
                    selected = useDesync,
                    onClick = { useDesync = true; save() },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) { Text(stringResource(R.string.se_engine_desync), fontSize = 12.sp, maxLines = 1) }
            }

            if (!useDesync) {
                Text(stringResource(R.string.se_xray_hint), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = length, onValueChange = { length = it; save() },
                        label = { Text(stringResource(R.string.se_length)) },
                        isError = parseRange(length, 1, 1500) == null,
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = interval, onValueChange = { interval = it; save() },
                        label = { Text(stringResource(R.string.se_interval)) },
                        isError = parseRange(interval, 0, 500) == null,
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Text(stringResource(R.string.se_desync_hint), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                SwitchRow(stringResource(R.string.se_record_split), recordSplit) { recordSplit = it; save() }
                if (recordSplit) OffsetField(recordAt) { recordAt = it; save() }
                SwitchRow(stringResource(R.string.se_tcp_split), tcpSplit) { tcpSplit = it; save() }
                if (tcpSplit) OffsetField(tcpAt) { tcpAt = it; save() }
                SwitchRow(stringResource(R.string.se_oob), oob) { oob = it; save() }
                SwitchRow(stringResource(R.string.se_disorder), disorder) { disorder = it; save() }
                OutlinedTextField(
                    value = delay, onValueChange = { delay = it.filter(Char::isDigit).take(3); save() },
                    label = { Text(stringResource(R.string.se_delay)) },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                Text(
                    stringResource(R.string.se_encoded, currentDesync().encode()),
                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider()
            SwitchRow(stringResource(R.string.se_doh), doh) { doh = it; PrefsManager.setProbeDohNeeded(context, it) }
            SwitchRow(stringResource(R.string.se_quic), blockQuic) { blockQuic = it; PrefsManager.setQuicBlockEnabled(context, it) }

            Button(onClick = { check() }, enabled = !checking && !busy, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(if (checking) R.string.xbw_probe_running else R.string.se_check))
            }
            if (busy) {
                Text(stringResource(R.string.xbw_probe_vpn_on), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            results.sortedBy { it.host }.forEach { ProbeResultRow(it) }

            OutlinedButton(
                onClick = {
                    PrefsManager.resetBypassTuning(context)
                    Toast.makeText(context, context.getString(R.string.se_reset_done), Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.se_reset)) }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun OffsetField(value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.filter { c -> c.isDigit() || c == '-' }.take(4)) },
        label = { Text(stringResource(R.string.se_offset)) },
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}

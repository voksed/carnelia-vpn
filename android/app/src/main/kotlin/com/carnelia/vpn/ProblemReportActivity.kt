package com.carnelia.vpn

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carnelia.vpn.core.ConnectionDoctor
import com.carnelia.vpn.core.ProblemReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.launch
import com.carnelia.vpn.ui.theme.ChimeraTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Shows the masked problem report and lets the user copy it, share it or open a GitHub issue. */
class ProblemReportActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ChimeraTheme { ProblemReportScreen(onBack = { finish() }) }
        }
    }
}

private const val ISSUES_URL = "https://github.com/voksed/ChimeraWire/issues/new?template=bug_report.yml"

@Composable
private fun ProblemReportScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var report by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { report = withContext(Dispatchers.Default) { ProblemReport.build(context) } }

    val scope = rememberCoroutineScope()
    var steps by remember { mutableStateOf(listOf<ConnectionDoctor.Step>()) }
    var running by remember { mutableStateOf(false) }
    fun diagnose() {
        running = true
        steps = emptyList()
        scope.launch {
            val result = withContext(Dispatchers.IO) { ConnectionDoctor.run(context) { steps = steps + it } }
            val text = result.joinToString("\n") { "${it.stage}: ${it.status} ${it.detail}" }
            report = withContext(Dispatchers.Default) { ProblemReport.build(context, text) }
            running = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.report_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                stringResource(R.string.report_masked_note),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = { diagnose() }, enabled = !running, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(if (running) R.string.doc_running else R.string.doc_run))
                    }
                    steps.forEach { DoctorStepRow(it) }
                    steps.firstOrNull { it.status == ConnectionDoctor.Status.FAIL }?.let {
                        Text(
                            stringResource(doctorHint(it)),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    steps.filter { it.status == ConnectionDoctor.Status.WARN }.forEach {
                        Text(
                            stringResource(doctorHint(it)),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    if (!running && steps.isNotEmpty() && steps.none { it.status == ConnectionDoctor.Status.FAIL || it.status == ConnectionDoctor.Status.WARN }) {
                        Text(stringResource(R.string.doc_all_ok), fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                val text = report
                if (text == null) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    SelectionContainer {
                        Text(
                            text,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            lineHeight = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp).verticalScroll(rememberScrollState())
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    enabled = report != null,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val cm = context.getSystemService(ClipboardManager::class.java)
                        cm.setPrimaryClip(ClipData.newPlainText("report", report))
                        Toast.makeText(context, context.getString(R.string.report_copied), Toast.LENGTH_SHORT).show()
                    }
                ) { Text(stringResource(R.string.report_copy)) }
                OutlinedButton(
                    enabled = report != null,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, report)
                        }
                        context.startActivity(Intent.createChooser(send, null))
                    }
                ) { Text(stringResource(R.string.report_share)) }
            }
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ISSUES_URL))) } catch (_: Exception) {}
                }
            ) { Text(stringResource(R.string.report_open_issues)) }
        }
    }
}

private fun stageLabel(stage: ConnectionDoctor.Stage): Int = when (stage) {
    ConnectionDoctor.Stage.NETWORK -> R.string.doc_stage_network
    ConnectionDoctor.Stage.DNS     -> R.string.doc_stage_dns
    ConnectionDoctor.Stage.SERVER  -> R.string.doc_stage_server
    ConnectionDoctor.Stage.TLS     -> R.string.doc_stage_tls
    ConnectionDoctor.Stage.CORE    -> R.string.doc_stage_core
    ConnectionDoctor.Stage.DATA    -> R.string.doc_stage_data
}

private fun doctorHint(step: ConnectionDoctor.Step): Int = when (step.stage) {
    ConnectionDoctor.Stage.NETWORK -> R.string.doc_hint_network
    ConnectionDoctor.Stage.DNS     -> R.string.doc_hint_dns
    ConnectionDoctor.Stage.SERVER  -> R.string.doc_hint_server
    ConnectionDoctor.Stage.TLS     -> R.string.doc_hint_tls
    ConnectionDoctor.Stage.CORE    -> R.string.doc_hint_core
    ConnectionDoctor.Stage.DATA    -> if (step.cutoff) R.string.doc_hint_cutoff else R.string.doc_hint_data
}

@Composable
private fun DoctorStepRow(step: ConnectionDoctor.Step) {
    val color = when (step.status) {
        ConnectionDoctor.Status.OK -> MaterialTheme.colorScheme.primary
        ConnectionDoctor.Status.FAIL -> MaterialTheme.colorScheme.error
        ConnectionDoctor.Status.WARN -> MaterialTheme.colorScheme.tertiary
        ConnectionDoctor.Status.SKIPPED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Icon(
            if (step.status == ConnectionDoctor.Status.FAIL || step.status == ConnectionDoctor.Status.WARN) Icons.Default.Warning else Icons.Default.Check,
            contentDescription = null, tint = color, modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(stageLabel(step.stage)), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(step.detail, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

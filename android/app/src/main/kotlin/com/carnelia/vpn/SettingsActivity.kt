package com.carnelia.vpn

import android.os.Bundle
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.LocaleListCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.draw.scale
import com.carnelia.vpn.core.VpnGlobalState
import com.carnelia.vpn.ui.theme.ChimeraTheme
import com.carnelia.vpn.utils.AppLogger
import com.carnelia.vpn.utils.LogLevel
import com.carnelia.vpn.utils.PrefsManager
import kotlinx.coroutines.launch
import com.carnelia.vpn.ui.rememberWindowSize
import com.carnelia.vpn.ui.GroupRow
import com.carnelia.vpn.ui.GroupSection

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val startPage = intent.getStringExtra("page")
        setContent {
            SettingsScreen(startPage = startPage)
        }
    }
    
    companion object {
        fun reportBug(context: Context) {
            try {
                val logs = AppLogger.getLogsAsString()
                val deviceInfo = "Device: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}, Android: ${android.os.Build.VERSION.RELEASE}"
                val report = "Bug Report:\n$deviceInfo\n\nLogs:\n$logs"
                
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_EMAIL, arrayOf("carneliavpn@gmail.com")) 
                    putExtra(Intent.EXTRA_SUBJECT, "Bug Report ChimeraWire")
                    putExtra(Intent.EXTRA_TEXT, report)
                }
                context.startActivity(Intent.createChooser(intent, "Send Report"))
            } catch (e: Exception) {
                Toast.makeText(context, "Error sending report: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

fun changeLanguage(context: Context, languageCode: String) {
    val appLocale: LocaleListCompat = LocaleListCompat.forLanguageTags(languageCode)
    AppCompatDelegate.setApplicationLocales(appLocale)
}

enum class SettingsPage {
    MAIN,
    APPEARANCE,
    SECURITY,
    CONNECTION,
    CENSORSHIP_BYPASS,
    AUTO_CONNECT,
    TUNNEL,
    LANGUAGE,
    DONATION,
    SUBSCRIPTIONS,
    PRIVACY_POLICY
}

@Composable
fun SettingsScreen(startPage: String? = null) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var themeIndex by remember { mutableStateOf(PrefsManager.getThemeIndex(context)) }

    val initialPage = when (startPage) {
        "black_wall", "censorship" -> SettingsPage.CENSORSHIP_BYPASS
        "subscriptions" -> SettingsPage.SUBSCRIPTIONS
        else -> SettingsPage.MAIN
    }
    // Navigation State
    var currentScreen by remember { mutableStateOf(initialPage) }

    // Handle System Back Button
    BackHandler(enabled = currentScreen != SettingsPage.MAIN) {
        currentScreen = SettingsPage.MAIN
    }

    ChimeraTheme(themeIndex = themeIndex) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = when(currentScreen) {
                                SettingsPage.MAIN -> ""
                                SettingsPage.APPEARANCE -> stringResource(R.string.appearance_section)
                                SettingsPage.SECURITY -> stringResource(R.string.security_section)
                                SettingsPage.CONNECTION -> stringResource(R.string.connection_section)
                                SettingsPage.CENSORSHIP_BYPASS -> stringResource(R.string.bypass_advanced_section)
                                SettingsPage.AUTO_CONNECT -> stringResource(R.string.smart_auto_connect_title)
                                SettingsPage.TUNNEL -> stringResource(R.string.tunnel_settings_section)
                                SettingsPage.LANGUAGE -> stringResource(R.string.language_title)
                                SettingsPage.DONATION -> stringResource(R.string.donation_section_title)
                                SettingsPage.SUBSCRIPTIONS -> stringResource(R.string.subscriptions_title)
                                SettingsPage.PRIVACY_POLICY -> stringResource(R.string.privacy_policy_title)
                            },  
                            color = MaterialTheme.colorScheme.onSurface
                        ) 
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    navigationIcon = {
                        IconButton(onClick = {
                            if (currentScreen == SettingsPage.MAIN) {
                                (context as? android.app.Activity)?.finish()
                            } else {
                                currentScreen = SettingsPage.MAIN
                            }
                        }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                )
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { paddingValues ->
            val windowSize = rememberWindowSize()

            @Composable
            fun DetailContent() {
                when (currentScreen) {
                    SettingsPage.MAIN -> MainSettingsMenu(
                        context = context,
                        onNavigate = { page -> currentScreen = page }
                    )
                    SettingsPage.APPEARANCE -> AppearanceSettings(
                        themeIndex = themeIndex,
                        onThemeChange = { newIndex ->
                            themeIndex = newIndex
                            PrefsManager.setThemeIndex(context, newIndex)
                        }
                    )
                    SettingsPage.SECURITY -> SecuritySettings(context)
                    SettingsPage.CONNECTION -> ConnectionSettings(context)
                    SettingsPage.CENSORSHIP_BYPASS -> CensorshipBypassSettings(context)
                    SettingsPage.AUTO_CONNECT -> AutoConnectSettings(context)
                    SettingsPage.TUNNEL -> TunnelSettings(context)
                    SettingsPage.LANGUAGE -> LanguageSettings(context) { currentScreen = SettingsPage.MAIN }
                    SettingsPage.DONATION -> DonationSettings(context)
                    SettingsPage.SUBSCRIPTIONS -> SubscriptionsSettings(context)
                    SettingsPage.PRIVACY_POLICY -> PrivacyPolicyScreen(onBack = { currentScreen = SettingsPage.MAIN })
                }
            }

            if (windowSize.useTwoPane) {
                // ── Tablet: permanent two-pane (nav list | detail) ──
                Row(modifier = Modifier.padding(paddingValues).fillMaxSize()) {
                    // Left nav panel
                    Column(
                        modifier = Modifier
                            .width(if (windowSize.isLargeTablet) 300.dp else 260.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .verticalScroll(rememberScrollState())
                    ) {
                        val pages = listOf(
                            Triple(SettingsPage.APPEARANCE,       Icons.Default.Palette,   stringResource(R.string.appearance_section)),
                            Triple(SettingsPage.TUNNEL,           Icons.Default.Tune,      stringResource(R.string.tunnel_settings_section)),
                            Triple(SettingsPage.SECURITY,         Icons.Default.Security,  stringResource(R.string.security_section)),
                            Triple(SettingsPage.CONNECTION,       Icons.Default.Wifi,      stringResource(R.string.connection_section)),
                            Triple(SettingsPage.AUTO_CONNECT,     Icons.Default.Bolt,      stringResource(R.string.smart_auto_connect_title)),
                            Triple(SettingsPage.CENSORSHIP_BYPASS,Icons.Default.VpnLock,  stringResource(R.string.bypass_advanced_section)),
                            Triple(SettingsPage.DONATION,         Icons.Default.Favorite,  stringResource(R.string.donate_dev_title)),
                            Triple(SettingsPage.LANGUAGE,         Icons.Default.Language,  stringResource(R.string.language_title)),
                            Triple(SettingsPage.SUBSCRIPTIONS,    Icons.Default.Refresh,    stringResource(R.string.subscriptions_title)),
                            Triple(SettingsPage.PRIVACY_POLICY,   Icons.Default.PrivacyTip, stringResource(R.string.xset_privacy)),
                        )
                        Spacer(Modifier.height(8.dp))
                        pages.forEach { (page, icon, label) ->
                            val isSelected = currentScreen == page
                            NavigationDrawerItem(
                                label = { Text(label, fontSize = 14.sp) },
                                selected = isSelected,
                                icon = { Icon(icon, contentDescription = null) },
                                onClick = { currentScreen = page },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurface,
                                )
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    // Right detail panel
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        if (currentScreen == SettingsPage.MAIN) {
                            // On tablet, MAIN just shows placeholder — user selects from nav
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.Settings, contentDescription = null,
                                    modifier = Modifier.size(64.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
                                Spacer(Modifier.height(12.dp))
                                Text(stringResource(R.string.settings_title),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                    fontSize = 16.sp)
                            }
                        } else {
                            DetailContent()
                        }
                    }
                }
            } else {
                // ── Phone: original single-pane ──
                Box(modifier = Modifier.padding(paddingValues).fillMaxSize()) {
                    DetailContent()
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun MainSettingsMenu(
    context: Context,
    onNavigate: (SettingsPage) -> Unit
) {
    var showBackupDialog by remember { mutableStateOf(false) }
    if (showBackupDialog) {
        BackupDialog(context = context, onDismiss = { showBackupDialog = false })
    }

    val connection = listOf(
        GroupRow(Icons.Default.Tune, stringResource(R.string.tunnel_settings_section), stringResource(R.string.xset_sub_tunnel)) { onNavigate(SettingsPage.TUNNEL) },
        GroupRow(Icons.AutoMirrored.Filled.AltRoute, stringResource(R.string.xset_row_network), stringResource(R.string.xset_sub_network)) { onNavigate(SettingsPage.CONNECTION) },
        GroupRow(Icons.Default.Bolt, stringResource(R.string.smart_auto_connect_title), stringResource(R.string.xset_sub_autoconnect)) { onNavigate(SettingsPage.AUTO_CONNECT) },
        GroupRow(Icons.Default.VpnLock, stringResource(R.string.bypass_advanced_section), stringResource(R.string.fragmentation_title)) { onNavigate(SettingsPage.CENSORSHIP_BYPASS) },
    )
    val security = listOf(
        GroupRow(Icons.Default.Shield, stringResource(R.string.security_section), stringResource(R.string.netshield_title) + ", " + stringResource(R.string.kill_switch_internal)) { onNavigate(SettingsPage.SECURITY) },
        GroupRow(Icons.Default.Backup, stringResource(R.string.backup_section_title), stringResource(R.string.backup_section_desc)) { showBackupDialog = true },
    )
    val localeTag = androidx.core.os.LocaleListCompat.getAdjustedDefault().get(0)?.language?.uppercase() ?: "EN"
    val app = listOf(
        GroupRow(Icons.Default.Palette, stringResource(R.string.appearance_section), stringResource(R.string.xset_sub_appearance)) { onNavigate(SettingsPage.APPEARANCE) },
        GroupRow(Icons.Default.Language, stringResource(R.string.language_title), value = localeTag) { onNavigate(SettingsPage.LANGUAGE) },
        GroupRow(Icons.AutoMirrored.Filled.ReceiptLong, stringResource(R.string.show_app_logs)) { context.startActivity(Intent(context, LogsActivity::class.java)) },
        GroupRow(Icons.Default.PrivacyTip, stringResource(R.string.privacy_policy_title), stringResource(R.string.privacy_policy_tile_desc)) { context.startActivity(Intent(context, PrivacyPolicyActivity::class.java)) },
        GroupRow(Icons.Default.Favorite, stringResource(R.string.donate_dev_title), stringResource(R.string.donate_dev_desc)) { onNavigate(SettingsPage.DONATION) },
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 32.dp)
    ) {
        Text(
            stringResource(R.string.settings_title),
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 32.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 24.dp)
        )
        GroupSection(stringResource(R.string.xdrawer_section_connection), connection)
        Spacer(Modifier.height(24.dp))
        GroupSection(stringResource(R.string.security_section), security)
        Spacer(Modifier.height(24.dp))
        GroupSection(stringResource(R.string.xset_group_app), app)

        Spacer(Modifier.height(24.dp))

        // Report bug (filled tonal) + GitHub source (outlined)
        Button(
            onClick = { context.startActivity(Intent(context, ProblemReportActivity::class.java)) },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ),
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Icon(Icons.Default.BugReport, null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.report_bug))
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = {
                val shared = try { com.carnelia.vpn.utils.AppShare.shareInstalledApk(context) } catch (e: Exception) { false }
                if (!shared) Toast.makeText(context, context.getString(R.string.share_app_split), Toast.LENGTH_LONG).show()
            },
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Text(stringResource(R.string.share_app))
        }
        Text(
            stringResource(R.string.share_app_note),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 4.dp)
        )
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = {
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/voksed/ChimeraWire")))
                } catch (e: Exception) {}
            },
            shape = RoundedCornerShape(28.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Icon(Icons.Default.Code, null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.github_source))
        }

        Spacer(Modifier.height(20.dp))

        // Reset settings card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.RestartAlt, null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(stringResource(R.string.xset_reset_title), color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, lineHeight = 24.sp)
                        Text(stringResource(R.string.xset_reset_desc), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp, lineHeight = 20.sp)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { PrefsManager.resetSettings(context) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.align(Alignment.End).height(40.dp)
                ) {
                    Text(stringResource(R.string.xset_reset_btn), fontWeight = FontWeight.Medium)
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Footer version — preserves the 7-tap / long-press easter eggs
        val versionInfo = try {
            val pi = context.packageManager.getPackageInfo(context.packageName, 0)
            "${pi.versionName} (Build ${if (android.os.Build.VERSION.SDK_INT >= 28) pi.longVersionCode else pi.versionCode})"
        } catch (e: Exception) { com.carnelia.vpn.BuildConfig.VERSION_NAME }
        var clickCount by remember { mutableStateOf(0) }
        Text(
            text = stringResource(R.string.carnelia_vpn_title) + " · " + versionInfo,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            fontSize = 12.sp,
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = {
                        clickCount++
                        if (clickCount >= 7) {
                            clickCount = 0
                            context.startActivity(Intent(context, EasterEggActivity::class.java))
                        }
                    },
                    onLongClick = {
                        context.startActivity(Intent(context, com.carnelia.vpn.games.MinerActivity::class.java))
                    }
                ),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun SettingsCategoryItem(
    icon: ImageVector,
    title: String,
    description: String? = null,
    value: String? = null,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                if (description != null) {
                    Text(text = description, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
            if (value != null) {
                 Text(text = value, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                 Spacer(modifier = Modifier.width(8.dp))
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun TunnelSettings(context: Context) {
    Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
        
        Text(
            text = stringResource(R.string.mux_protocols_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        
        // Use Mux
        var muxEnabled by remember { mutableStateOf(PrefsManager.isMuxEnabled(context)) }
        var muxTcp by remember { mutableStateOf(PrefsManager.getMuxTcpConcurrency(context)) }
        var muxUdp by remember { mutableStateOf(PrefsManager.getMuxUdpConcurrency(context)) }
        var muxQuic by remember { mutableStateOf(PrefsManager.getMuxQuicMode(context)) }
        
        SettingsCategoryItem(
            icon = Icons.Default.Merge,
            title = stringResource(R.string.use_mux_title),
            value = if (muxEnabled) stringResource(R.string.enabled_status) else stringResource(R.string.disabled_status),
            onClick = { 
                muxEnabled = !muxEnabled
                PrefsManager.setMuxEnabled(context, muxEnabled)
            }
        )
        
        AnimatedVisibility(
            visible = muxEnabled,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(modifier = Modifier.padding(start = 16.dp)) {
                
                NumberPickerItem(
                    title = stringResource(R.string.mux_tcp_concurrency),
                    value = muxTcp,
                    range = -1..1024,
                    onValueChange = { 
                        muxTcp = it
                        PrefsManager.setMuxTcpConcurrency(context, it)
                    }
                )

                NumberPickerItem(
                    title = stringResource(R.string.mux_udp_concurrency),
                    value = muxUdp,
                    range = -1..1024,
                    onValueChange = { 
                        muxUdp = it
                        PrefsManager.setMuxUdpConcurrency(context, it)
                    }
                )

                val quicOptions = listOf(
                    stringResource(R.string.quic_mode_reject) to "reject",
                    stringResource(R.string.quic_mode_allow) to "allow"
                )
                val selectedQuicIdx = quicOptions.indexOfFirst { it.second == muxQuic }.coerceAtLeast(0)
                
                DropdownSettingItem(
                     title = stringResource(R.string.mux_quic_mode),
                     options = quicOptions,
                     selectedOptionIdx = selectedQuicIdx,
                     onOptionSelected = { idx ->
                         val newValue = quicOptions[idx].second
                         muxQuic = newValue
                         PrefsManager.setMuxQuicMode(context, newValue)
                     }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = stringResource(R.string.connectivity_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // Preferred IP
        var ipType by remember { mutableStateOf(PrefsManager.getPreferredIpType(context)) }
        SettingsCategoryItem(
            icon = Icons.Default.Dns,
            title = stringResource(R.string.preferred_ip_title),
            value = when(ipType) {
                "ipv4" -> stringResource(R.string.ip_type_ipv4)
                "ipv6" -> stringResource(R.string.ip_type_ipv6)
                else -> stringResource(R.string.ip_type_auto)
            },
            onClick = {
                // Cycle: auto -> ipv4 -> ipv6
                val newType = when(ipType) {
                    "auto" -> "ipv4"
                    "ipv4" -> "ipv6"
                    else -> "auto"
                }
                ipType = newType
                PrefsManager.setPreferredIpType(context, newType)
            }
        )
        
        // Allow LAN
        var lanEnabled by remember { mutableStateOf(PrefsManager.isAllowLanEnabled(context)) }
        SettingsCategoryItem(
            icon = Icons.Default.Lan,
            title = stringResource(R.string.allow_lan_title),
            description = stringResource(R.string.allow_lan_summary),
            value = if (lanEnabled) stringResource(R.string.enabled_status) else stringResource(R.string.disabled_status),
            onClick = { 
                lanEnabled = !lanEnabled
                PrefsManager.setAllowLanEnabled(context, lanEnabled)
            }
        )
        
        // Auto Start
        var autoStart by remember { mutableStateOf(PrefsManager.isAppAutoStartEnabled(context)) }
        SettingsCategoryItem(
            icon = Icons.Default.RocketLaunch,
            title = stringResource(R.string.auto_start_title),
            value = if (autoStart) stringResource(R.string.enabled_status) else stringResource(R.string.disabled_status),
            onClick = {
                autoStart = !autoStart
                PrefsManager.setAppAutoStartEnabled(context, autoStart)
            }
        )
    }
}

@Composable
fun AppearanceSettings(themeIndex: Int, onThemeChange: (Int) -> Unit) {
    val themes = com.carnelia.vpn.ui.theme.AppTheme.entries.toList()
    val context = androidx.compose.ui.platform.LocalContext.current
    var dynamicColor by remember { mutableStateOf(PrefsManager.isDynamicColorEnabled(context)) }

    Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(stringResource(R.string.app_theme_title), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(16.dp))
                
                themes.forEach { theme ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onThemeChange(theme.ordinal) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = themeIndex == theme.ordinal,
                            onClick = { onThemeChange(theme.ordinal) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = theme.colorScheme.primary,
                                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = stringResource(id = theme.displayNameResId),
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        // Preview colors
                        Row {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .background(theme.colorScheme.primary, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .background(theme.colorScheme.surface, CircleShape)
                                    .border(1.dp, theme.colorScheme.onSurface, CircleShape)
                            )
                        }
                    }
                }
            }
        }

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.xdyn_title), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.xdyn_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = dynamicColor,
                        onCheckedChange = {
                            dynamicColor = it
                            PrefsManager.setDynamicColorEnabled(context, it)
                            (context as? android.app.Activity)?.recreate()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun SecuritySettings(context: Context) {
    var netShieldEnabled by remember { mutableStateOf(PrefsManager.isNetShieldEnabled(context)) }
    var killSwitch by remember { mutableStateOf(PrefsManager.isKillSwitchEnabled(context)) }
    var fallbackEnabled by remember { mutableStateOf(PrefsManager.isFallbackEnabled(context)) }
    var disguise by remember { mutableStateOf(com.carnelia.vpn.core.IconDisguiseManager.current(context)) }
    var showPanicDialog by remember { mutableStateOf(false) }
    var wipeServersToo by remember { mutableStateOf(false) }

    Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
        
        // Fallback Auto-switch
        ToggleCard(
            title = stringResource(R.string.fallback_title),
            description = stringResource(R.string.fallback_desc),
            checked = fallbackEnabled,
            onCheckedChange = {
                fallbackEnabled = it
                PrefsManager.setFallbackEnabled(context, it)
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // AdGuard DNS (NetShield)
        ToggleCard(
            title = stringResource(R.string.netshield_title),
            description = stringResource(R.string.netshield_desc),
            checked = netShieldEnabled,
            onCheckedChange = { 
                netShieldEnabled = it
                PrefsManager.setNetShieldEnabled(context, it)
                VpnGlobalState.isNetShieldEnabled = it
            }
        )
        
        Spacer(modifier = Modifier.height(12.dp))

        // Internal Kill Switch
        ToggleCard(
            title = stringResource(R.string.kill_switch_internal),
            description = stringResource(R.string.kill_switch_internal_desc),
            checked = killSwitch,
            onCheckedChange = { 
                killSwitch = it 
                PrefsManager.setKillSwitchEnabled(context, it)
            }
        )

         Spacer(modifier = Modifier.height(16.dp))

        // System Kill Switch
        Button(
            onClick = {
                try {
                    val intent = Intent(android.provider.Settings.ACTION_VPN_SETTINGS)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    context.startActivity(intent)
                } catch (e: Exception) {
                    val intent = Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    context.startActivity(intent)
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.kill_switch_system), color = MaterialTheme.colorScheme.onSecondaryContainer)
        }

        Spacer(modifier = Modifier.height(24.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Spacer(modifier = Modifier.height(16.dp))

        // ── Маскировка иконки/названия ────────────────────────────────
        Text(
            stringResource(R.string.xset_disguise),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Text(
            stringResource(R.string.xset_disguise_desc),
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        val disguiseOptions = listOf(
            "ChimeraWire" to com.carnelia.vpn.core.DisguiseOption.REAL.name,
            stringResource(R.string.xdisguise_calculator) to com.carnelia.vpn.core.DisguiseOption.CALCULATOR.name,
            stringResource(R.string.xdisguise_notes) to com.carnelia.vpn.core.DisguiseOption.NOTES.name
        )
        val selectedDisguiseIdx = disguiseOptions.indexOfFirst { it.second == disguise.name }.coerceAtLeast(0)
        DropdownSettingItem(
            title = stringResource(R.string.home_screen_appearance),
            options = disguiseOptions,
            selectedOptionIdx = selectedDisguiseIdx,
            onOptionSelected = { idx ->
                val newOption = com.carnelia.vpn.core.DisguiseOption.entries[idx]
                disguise = newOption
                com.carnelia.vpn.core.IconDisguiseManager.apply(context, newOption)
            }
        )

        Spacer(modifier = Modifier.height(24.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Spacer(modifier = Modifier.height(16.dp))

        // ── Экстренная очистка ────────────────────────────────
        Text(
            stringResource(R.string.xset_panic_wipe),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Text(
            stringResource(R.string.xset_panic_wipe_desc),
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        Button(
            onClick = { showPanicDialog = true },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Warning, null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.xset_panic_wipe), color = MaterialTheme.colorScheme.onErrorContainer, fontWeight = FontWeight.Bold)
        }

        if (showPanicDialog) {
            AlertDialog(
                onDismissRequest = { showPanicDialog = false },
                title = { Text(stringResource(R.string.xset_panic_wipe_q), color = MaterialTheme.colorScheme.onSurface) },
                text = {
                    Column {
                        Text(
                            stringResource(R.string.xset_panic_wipe_warn),
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = wipeServersToo,
                                onCheckedChange = { wipeServersToo = it },
                                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.error)
                            )
                            Text(stringResource(R.string.xset_wipe_servers), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        com.carnelia.vpn.core.PanicManager.trigger(context, wipeServersToo)
                        showPanicDialog = false
                        wipeServersToo = false
                    }) { Text(stringResource(R.string.xset_wipe_btn), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { showPanicDialog = false }) { Text(stringResource(R.string.xset_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                },
                containerColor = MaterialTheme.colorScheme.surface
            )
        }
    }
}

@Composable
fun NumberPickerItem(
    title: String,
    value: Int,
    range: IntRange = -1..1024,
    onValueChange: (Int) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), // Change color to surfaceVariant
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { 
                        val newValue = value - 1
                        if (newValue >= range.first) onValueChange(newValue) 
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove, // Use internal check if imported
                        contentDescription = "Decrease",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                
                Text(
                    text = "$value",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                IconButton(
                    onClick = { 
                        val newValue = value + 1
                        if (newValue <= range.last) onValueChange(newValue) 
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add, // Ensure imports
                        contentDescription = "Increase",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun DropdownSettingItem(
    title: String,
    options: List<Pair<String, String>>, // Label, Value
    selectedOptionIdx: Int,
    onOptionSelected: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { expanded = true },
        shape = RoundedCornerShape(12.dp)
    ) {
        Box {
            Row(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                
                Text(
                    text = options.getOrNull(selectedOptionIdx)?.first ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(MaterialTheme.colorScheme.surface)
            ) {
                options.forEachIndexed { index, option ->
                    DropdownMenuItem(
                        text = { Text(option.first) },
                        onClick = {
                            onOptionSelected(index)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ConnectionSettings(context: Context) {
    // State
    var splitTunneling by remember { mutableStateOf(PrefsManager.isSplitTunnelingEnabled(context)) }
    var splitTunnelMode by remember { mutableStateOf(PrefsManager.getSplitTunnelMode(context)) }
    var dnsServer by remember { mutableStateOf(PrefsManager.getDnsServer(context)) }

    Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
        
        // Split Tunneling
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.split_tunneling_title), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.split_tunneling_summary), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = splitTunneling,
                        onCheckedChange = { 
                            splitTunneling = it 
                            PrefsManager.setSplitTunnelingEnabled(context, it)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.primary,
                            checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
                
                if (splitTunneling) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                         Button(
                            onClick = {
                                splitTunnelMode = "allow"
                                PrefsManager.setSplitTunnelMode(context, "allow")
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = if (splitTunnelMode == "allow") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                        ) { Text(stringResource(R.string.mode_allow), fontSize = 10.sp, color = if (splitTunnelMode == "allow") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface) }

                        Button(
                            onClick = {
                                splitTunnelMode = "disallow"
                                PrefsManager.setSplitTunnelMode(context, "disallow")
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = if (splitTunnelMode == "disallow") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                        ) { Text(stringResource(R.string.mode_disallow), fontSize = 10.sp, color = if (splitTunnelMode == "disallow") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface) }
                    }
                    Button(
                        onClick = { 
                            context.startActivity(Intent(context, AppSelectionActivity::class.java))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.select_apps), color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // DNS
        Card(
             colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
             modifier = Modifier.fillMaxWidth()
        ) {
             Column(modifier = Modifier.padding(16.dp)) {
                Text(stringResource(R.string.dns_server_label), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(12.dp))
                
                // DNS Presets Row 1
                 Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                     Button(
                        onClick = {
                            dnsServer = "8.8.8.8"
                            PrefsManager.setDnsServer(context, "8.8.8.8")
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = if (dnsServer == "8.8.8.8") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                    ) { Text("Google", fontSize = 10.sp) }
                    
                    Button(
                        onClick = {
                            dnsServer = "1.1.1.1"
                            PrefsManager.setDnsServer(context, "1.1.1.1")
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = if (dnsServer == "1.1.1.1") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                    ) { Text("Cloudflare", fontSize = 10.sp) }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // DNS Presets Row 2
                 Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                     Button(
                        onClick = {
                            dnsServer = "94.140.14.14" // AdGuard Default
                            PrefsManager.setDnsServer(context, "94.140.14.14")
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = if (dnsServer == "94.140.14.14") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                    ) { Text("AdGuard", fontSize = 10.sp) }
                    
                    Button(
                        onClick = {
                            dnsServer = "9.9.9.9" // Quad9
                            PrefsManager.setDnsServer(context, "9.9.9.9")
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = if (dnsServer == "9.9.9.9") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                    ) { Text("Quad9", fontSize = 10.sp) }
                }

                Spacer(modifier = Modifier.height(8.dp))
                
                OutlinedTextField(
                    value = dnsServer,
                    onValueChange = { 
                        dnsServer = it 
                        PrefsManager.setDnsServer(context, it)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = androidx.compose.ui.text.TextStyle(color = MaterialTheme.colorScheme.onSurface),
                    label = { Text(stringResource(R.string.dns_ip_label), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                )
             }
        }
    }
}

@Composable
fun CensorshipBypassSettings(context: Context) {
    var fragEnabled by remember { mutableStateOf(PrefsManager.isFragmentationEnabled(context)) }
    var fragMode by remember { mutableStateOf(PrefsManager.getFragmentationMode(context)) }
    var blackWallEnabled by remember { mutableStateOf(com.carnelia.vpn.core.BlackWallEngine.isEnabled(context)) }
    var blackWallLevel by remember { mutableStateOf(com.carnelia.vpn.core.BlackWallEngine.getLevel(context)) }
    var tlsFingerprint by remember { mutableStateOf(PrefsManager.getTlsFingerprint(context)) }
    var multiHopEnabled by remember { mutableStateOf(PrefsManager.isMultiHopEnabled(context)) }
    var multiHopEntryId by remember { mutableStateOf(PrefsManager.getMultiHopEntryServerId(context)) }
    val multiHopServers = remember { com.carnelia.vpn.data.ServerRepository(context).getServers() }

    // Custom Frag Values
    var customPackets by remember { mutableStateOf(PrefsManager.getFragmentPackets(context)) }
    var customLength by remember { mutableStateOf(PrefsManager.getFragmentLength(context)) }
    var customInterval by remember { mutableStateOf(PrefsManager.getFragmentInterval(context)) }

    Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {

        // ── BLACK WALL ────────────────────────────────────────────────
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (blackWallEnabled) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                                 else MaterialTheme.colorScheme.surfaceVariant
            ),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, null,
                        tint = if (blackWallEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("BLACK WALL",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (blackWallEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold)
                        Text("Anti-DPI Stealth Engine",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = blackWallEnabled,
                        onCheckedChange = {
                            blackWallEnabled = it
                            com.carnelia.vpn.core.BlackWallEngine.setEnabled(context, it)
                        }
                    )
                }

                if (blackWallEnabled) {
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(12.dp))

                    Text(stringResource(R.string.xset_protection_level), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp))

                    com.carnelia.vpn.core.BlackWallEngine.StealthLevel.entries
                        .filter { it != com.carnelia.vpn.core.BlackWallEngine.StealthLevel.OFF }
                        .forEach { level ->
                        val selected = blackWallLevel == level
                        Card(
                            onClick = {
                                blackWallLevel = level
                                com.carnelia.vpn.core.BlackWallEngine.setLevel(context, level)
                            },
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
                                                 else MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(level.label, fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.Bold
                                                                   else androidx.compose.ui.text.font.FontWeight.Normal,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                                else MaterialTheme.colorScheme.onSurface)
                                    Text(stringResource(level.descRes), fontSize = 11.sp,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                                else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (selected) Icon(Icons.Default.Check, null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        when (blackWallLevel) {
                            com.carnelia.vpn.core.BlackWallEngine.StealthLevel.GHOST ->
                                stringResource(R.string.xbw_ghost_details)
                            com.carnelia.vpn.core.BlackWallEngine.StealthLevel.PHANTOM ->
                                stringResource(R.string.xbw_phantom_details)
                            com.carnelia.vpn.core.BlackWallEngine.StealthLevel.WRAITH ->
                                stringResource(R.string.xbw_wraith_details)
                            else -> ""
                        },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        // TLS ClientHello (uTLS) fingerprint — какой браузер имитирует хендшейк
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("TLS ClientHello", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    stringResource(R.string.xset_tls_fp_desc),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                val fpOptions = listOf(
                    "Chrome" to "chrome",
                    "Firefox" to "firefox",
                    "Safari" to "safari",
                    "iOS" to "ios",
                    "Edge" to "edge",
                    stringResource(R.string.xset_random) to "randomized"
                )
                val selectedFpIdx = fpOptions.indexOfFirst { it.second == tlsFingerprint }.coerceAtLeast(0)
                DropdownSettingItem(
                    title = stringResource(R.string.profile_label),
                    options = fpOptions,
                    selectedOptionIdx = selectedFpIdx,
                    onOptionSelected = { idx ->
                        val newValue = fpOptions[idx].second
                        tlsFingerprint = newValue
                        PrefsManager.setTlsFingerprint(context, newValue)
                    }
                )
            }
        }

        // Мульти-хоп — трафик идёт через "входной" сервер, тот тоннелирует до основного.
        // Ни один узел не видит одновременно настоящий IP клиента и конечный сайт.
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.xset_multihop), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            stringResource(R.string.xset_multihop_desc),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = multiHopEnabled,
                        onCheckedChange = {
                            multiHopEnabled = it
                            PrefsManager.setMultiHopEnabled(context, it)
                        }
                    )
                }
                if (multiHopEnabled) {
                    Spacer(Modifier.height(12.dp))
                    if (multiHopServers.size < 2) {
                        Text(
                            stringResource(R.string.xset_multihop_need2),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        val entryOptions = multiHopServers.map { it.name to it.id }
                        val selectedEntryIdx = entryOptions.indexOfFirst { it.second == multiHopEntryId }.coerceAtLeast(0)
                        // Дропдаун и так показывает entryOptions[0] по умолчанию, когда ничего не
                        // сохранено (indexOfFirst=-1 -> coerceAtLeast(0)) — сохраняем этот дефолт
                        // сразу, иначе UI показывает сервер, который реально не записан в prefs.
                        LaunchedEffect(multiHopEnabled, multiHopServers) {
                            if (multiHopEntryId == null && entryOptions.isNotEmpty()) {
                                val defaultId = entryOptions[0].second
                                multiHopEntryId = defaultId
                                PrefsManager.setMultiHopEntryServerId(context, defaultId)
                            }
                        }
                        DropdownSettingItem(
                            title = stringResource(R.string.double_tunnel_first_server),
                            options = entryOptions,
                            selectedOptionIdx = selectedEntryIdx,
                            onOptionSelected = { idx ->
                                val newId = entryOptions[idx].second
                                multiHopEntryId = newId
                                PrefsManager.setMultiHopEntryServerId(context, newId)
                            }
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.xset_multihop_exit_desc),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Text(
            text = stringResource(R.string.advanced_anti_dpi_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Fragmentation (Expanded)
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.fragmentation_title), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.frag_desc_text), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = fragEnabled,
                        onCheckedChange = { 
                            fragEnabled = it 
                            PrefsManager.setFragmentationEnabled(context, it)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.primary,
                            checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
                
                if (fragEnabled) {
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Mode Selection
                    Text(stringResource(R.string.frag_mode_label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    val modes = listOf("light" to stringResource(R.string.frag_mode_light), "balanced" to stringResource(R.string.frag_mode_balanced), "aggressive" to stringResource(R.string.frag_mode_aggressive), "custom" to stringResource(R.string.custom_params_title))
                    
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        modes.forEach { (key, label) ->
                             Button(
                                onClick = {
                                    fragMode = key
                                    PrefsManager.setFragmentationMode(context, key)
                                    // Refresh custom values from prefs if switching back from preset
                                    if (key != "custom") {
                                        customPackets = PrefsManager.getFragmentPackets(context)
                                        customLength = PrefsManager.getFragmentLength(context)
                                        customInterval = PrefsManager.getFragmentInterval(context)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(0.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = if (fragMode == key) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                            ) { 
                                Text(label, fontSize = 10.sp, maxLines = 1) 
                            }
                        }
                    }

                    if (fragMode == "custom") {
                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Text(stringResource(R.string.custom_params_title), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = customPackets,
                            onValueChange = { 
                                customPackets = it
                                PrefsManager.setFragmentPackets(context, it)
                            },
                            label = { Text(stringResource(R.string.frag_packets_label)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = customLength,
                            onValueChange = { 
                                customLength = it
                                PrefsManager.setFragmentLength(context, it)
                            },
                            label = { Text(stringResource(R.string.frag_length_label)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = customInterval,
                            onValueChange = { 
                                customInterval = it
                                PrefsManager.setFragmentInterval(context, it)
                            },
                            label = { Text(stringResource(R.string.frag_interval_label)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AutoConnectSettings(context: Context) {
    var autoConnect by remember { mutableStateOf(PrefsManager.isAutoConnectEnabled(context)) }
    var autoConnectWifi by remember { mutableStateOf(PrefsManager.isAutoConnectWifiEnabled(context)) }
    var autoConnectMobile by remember { mutableStateOf(PrefsManager.isAutoConnectMobileEnabled(context)) }

    Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
         Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // On Boot
                 Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.auto_connect_title), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.auto_connect_summary), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = autoConnect,
                        onCheckedChange = { 
                            autoConnect = it 
                            PrefsManager.setAutoConnectEnabled(context, it)
                        },
                         colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.primary,
                            checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
                
                HorizontalDivider(color = MaterialTheme.colorScheme.outline, thickness = 1.dp, modifier = Modifier.padding(vertical = 12.dp))
                
                // On Wi-Fi
                 Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.auto_connect_wifi_title), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.auto_connect_wifi_summary), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = autoConnectWifi,
                        onCheckedChange = { 
                            autoConnectWifi = it 
                            PrefsManager.setAutoConnectWifiEnabled(context, it)
                        },
                         colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.primary,
                            checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
                
                HorizontalDivider(color = MaterialTheme.colorScheme.outline, thickness = 1.dp, modifier = Modifier.padding(vertical = 12.dp))

                // On Mobile
                 Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.auto_connect_mobile_title), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.auto_connect_mobile_summary), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = autoConnectMobile,
                        onCheckedChange = { 
                            autoConnectMobile = it 
                            PrefsManager.setAutoConnectMobileEnabled(context, it)
                        },
                         colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.primary,
                            checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun LanguageSettings(context: Context, onLanguageSelected: () -> Unit) {
    // Native name -> BCP-47 language tag. Must match the values-<code> resource folders.
    val languages = listOf(
        "English" to "en",
        "Русский" to "ru",
        "Español" to "es",
        "中文" to "zh",
        "العربية" to "ar",
        "Français" to "fr"
    )
    Column(modifier = Modifier.padding(16.dp)) {
        Card(
             colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
             modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                languages.forEachIndexed { index, (label, code) ->
                    Text(
                        label,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                changeLanguage(context, code)
                                onLanguageSelected()
                            }
                            .padding(16.dp),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    if (index < languages.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }
    }
}

@Composable
fun DonationSettings(context: Context) {
    val tonAddress = "UQAbDu4gRTfT814NWq-1E-ENhC57qGzR80WfOgaB_LXOsUN-"
    val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.Favorite,
            contentDescription = null,
            tint = Color(0xFFFF4081),
            modifier = Modifier.size(64.dp)
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = stringResource(R.string.donate_page_header),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            text = stringResource(R.string.donate_page_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))
        
        Card(
             colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
             modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                 Row(verticalAlignment = Alignment.CenterVertically) {
                     Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = Color(0xFF0088CC))
                     Spacer(modifier = Modifier.width(8.dp))
                     Text(stringResource(R.string.donate_ton_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                 }
                 Spacer(modifier = Modifier.height(8.dp))
                 
                 Box(
                     modifier = Modifier
                         .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                         .padding(12.dp)
                         .clickable {
                             val clip = android.content.ClipData.newPlainText("TON Address", tonAddress)
                             clipboardManager.setPrimaryClip(clip)
                             Toast.makeText(context, context.getString(R.string.address_copied_toast), Toast.LENGTH_SHORT).show()
                         }
                 ) {
                     Text(
                         text = tonAddress,
                         fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                         fontSize = 12.sp,
                         color = MaterialTheme.colorScheme.onSurfaceVariant,
                         textAlign = androidx.compose.ui.text.style.TextAlign.Center
                     )
                 }
                 
                 Spacer(modifier = Modifier.height(16.dp))
                 
                 Button(
                    onClick = {
                        val clip = android.content.ClipData.newPlainText("TON Address", tonAddress)
                        clipboardManager.setPrimaryClip(clip)
                         Toast.makeText(context, context.getString(R.string.address_copied_toast), Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.copy_address_btn))
                }
            }
        }
    }
}

@Composable
fun ToggleCard(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                Text(text = description, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    }
}

@Composable
fun LogViewerDialog(onDismiss: () -> Unit) { // Kept for reference, though moved to separate activity mostly
    // ... logic same as before if needed, but we now use LogsActivity
}

@Composable
fun SubscriptionsSettings(context: Context) {
    val scope = rememberCoroutineScope()
    val subManager = remember { com.carnelia.vpn.data.SubscriptionManager(context) }
    var subscriptions by remember { mutableStateOf(subManager.getSubscriptions()) }
    var showAddDialog by remember { mutableStateOf(false) }
    var newSubName by remember { mutableStateOf("") }
    var newSubUrl by remember { mutableStateOf("") }
    var updatingId by remember { mutableStateOf<String?>(null) }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(stringResource(R.string.add_subscription_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newSubName,
                        onValueChange = { newSubName = it },
                        label = { Text(stringResource(R.string.subscription_name_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newSubUrl,
                        onValueChange = { newSubUrl = it },
                        label = { Text(stringResource(R.string.subscription_url_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val name = newSubName.trim().ifBlank { newSubUrl.trim() }
                    val url = newSubUrl.trim()
                    if (url.isNotBlank()) {
                        subManager.addSubscription(name, url)
                        subscriptions = subManager.getSubscriptions()
                        scope.launch {
                            val id = subscriptions.firstOrNull { it.url == url }?.id
                            if (id != null) subManager.updateSubscription(id)
                            subscriptions = subManager.getSubscriptions()
                        }
                    }
                    newSubName = ""; newSubUrl = ""; showAddDialog = false
                }) { Text(stringResource(R.string.add_action)) }
            },
            dismissButton = {
                TextButton(onClick = { newSubName = ""; newSubUrl = ""; showAddDialog = false }) {
                    Text(stringResource(R.string.cancel_action))
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Button(
            onClick = { showAddDialog = true },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Icon(Icons.Default.Add, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.add_subscription_title), color = MaterialTheme.colorScheme.onPrimaryContainer)
        }

        Spacer(Modifier.height(16.dp))

        if (subscriptions.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.no_subscriptions_yet), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(subscriptions) { sub ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sub.name, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    "${sub.serverCount} servers",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (updatingId == sub.id) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                IconButton(onClick = {
                                    updatingId = sub.id
                                    scope.launch {
                                        subManager.updateSubscription(sub.id)
                                        subscriptions = subManager.getSubscriptions()
                                        updatingId = null
                                    }
                                }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Default.Refresh, null, modifier = Modifier.size(20.dp))
                                }
                            }
                            IconButton(onClick = {
                                subManager.removeSubscription(sub.id)
                                subscriptions = subManager.getSubscriptions()
                            }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─── Double Tunnel Settings ───────────────────────────────────────────────────

@Composable
fun DoubleTunnelSettings(context: Context) {
    val repository = remember { com.carnelia.vpn.data.ServerRepository(context) }
    var enabled by remember { mutableStateOf(com.carnelia.vpn.utils.PrefsManager.isDoubleTunnelEnabled(context)) }
    var selectedServerId by remember { mutableStateOf(com.carnelia.vpn.utils.PrefsManager.getDoubleTunnelServerId(context)) }
    var showPicker by remember { mutableStateOf(false) }

    val allServers = remember { repository.getServers() }
    val activeServer = remember { repository.getLastUsedServer() }
    val candidateServers = remember(allServers, activeServer) {
        allServers.filter { it.id != activeServer?.id }
    }
    val selectedName = remember(selectedServerId, candidateServers) {
        candidateServers.find { it.id == selectedServerId }?.name
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Warning card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.double_tunnel_warning),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Enable toggle
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.double_tunnel_title), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(stringResource(R.string.double_tunnel_desc), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { v ->
                        enabled = v
                        com.carnelia.vpn.utils.PrefsManager.setDoubleTunnelEnabled(context, v)
                    }
                )
            }
        }

        if (enabled) {
            Spacer(Modifier.height(16.dp))

            // First server label (current active)
            Text(
                stringResource(R.string.double_tunnel_first_server),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(4.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Language, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(activeServer?.name ?: stringResource(R.string.no_server_selected), color = MaterialTheme.colorScheme.onSurface)
                }
            }

            Spacer(Modifier.height(16.dp))

            // Second server selector
            Text(
                stringResource(R.string.double_tunnel_second_server),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(4.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showPicker = true }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.VpnLock, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        selectedName ?: stringResource(R.string.double_tunnel_not_selected),
                        modifier = Modifier.weight(1f),
                        color = if (selectedName != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
        }
    }

    // Server picker dialog
    if (showPicker) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text(stringResource(R.string.double_tunnel_select)) },
            text = {
                LazyColumn {
                    items(candidateServers) { server ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedServerId = server.id
                                    com.carnelia.vpn.utils.PrefsManager.setDoubleTunnelServerId(context, server.id)
                                    showPicker = false
                                }
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = server.id == selectedServerId,
                                onClick = null
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(server.name, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text(stringResource(R.string.cancel_action))
                }
            }
        )
    }
}

// ─── Noise Mode Settings ──────────────────────────────────────────────────────

@Composable
fun NoiseModeSettings(context: Context) {
    var enabled by remember { mutableStateOf(com.carnelia.vpn.utils.PrefsManager.isNoiseModeEnabled(context)) }
    var intensity by remember { mutableStateOf(com.carnelia.vpn.utils.PrefsManager.getNoiseModeIntensity(context)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Enable toggle
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.noise_mode_title), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(stringResource(R.string.noise_mode_desc), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { v ->
                        enabled = v
                        com.carnelia.vpn.utils.PrefsManager.setNoiseModeEnabled(context, v)
                        if (!v) com.carnelia.vpn.core.NoiseModeManager.stop()
                    }
                )
            }
        }

        if (enabled) {
            Spacer(Modifier.height(16.dp))

            Text(
                stringResource(R.string.noise_intensity_label),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(8.dp))

            listOf(
                "low" to R.string.noise_low,
                "medium" to R.string.noise_medium,
                "high" to R.string.noise_high
            ).forEach { (value, labelRes) ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (intensity == value)
                            MaterialTheme.colorScheme.primaryContainer
                        else
                            MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable {
                            intensity = value
                            com.carnelia.vpn.utils.PrefsManager.setNoiseModeIntensity(context, value)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = intensity == value,
                            onClick = null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(labelRes),
                            color = if (intensity == value)
                                MaterialTheme.colorScheme.onPrimaryContainer
                            else
                                MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BackupDialog(context: Context, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    var isWorking by remember { mutableStateOf(false) }
    val accentColor = MaterialTheme.colorScheme.primary

    val exportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null && password.length >= 4) {
            scope.launch {
                isWorking = true
                val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    com.carnelia.vpn.data.SecureBackupManager.exportToUri(context, uri, password)
                }
                isWorking = false
                status = if (result.error != null) context.getString(R.string.backup_error, result.error)
                         else context.getString(R.string.backup_exported_count, result.count)
            }
        }
    }

    val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && password.length >= 4) {
            scope.launch {
                isWorking = true
                val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    com.carnelia.vpn.data.SecureBackupManager.importFromUri(context, uri, password)
                }
                isWorking = false
                status = if (result.error != null) context.getString(R.string.backup_error, result.error)
                         else context.getString(R.string.backup_imported_count, result.count)
            }
        }
    }

    val strPasswordMin = stringResource(R.string.backup_password_min)
    val strExportedFmt = stringResource(R.string.backup_exported_count)
    val strImportedFmt = stringResource(R.string.backup_imported_count)
    val strErrorFmt = stringResource(R.string.backup_error)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.backup_dialog_title), color = MaterialTheme.colorScheme.onSurface) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.backup_dialog_desc), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; status = null },
                    label = { Text(stringResource(R.string.backup_password_label)) },
                    singleLine = true,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    enabled = !isWorking,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    )
                )
                if (isWorking) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = accentColor)
                }
                status?.let { msg ->
                    Text(msg, color = if (msg.startsWith("Error") || msg.startsWith("Ошибка")) MaterialTheme.colorScheme.error else Color(0xFF00CC66), fontSize = 12.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (password.length >= 4) {
                                val sdf = java.text.SimpleDateFormat("yyyyMMdd_HHmm", java.util.Locale.US)
                                exportLauncher.launch("chimera_${sdf.format(java.util.Date())}.chimera")
                            } else status = strPasswordMin
                        },
                        enabled = !isWorking,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) { Text(stringResource(R.string.backup_export_action), fontSize = 13.sp) }
                    Button(
                        onClick = {
                            if (password.length >= 4) {
                                importLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                            } else status = strPasswordMin
                        },
                        enabled = !isWorking,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) { Text(stringResource(R.string.backup_import_action), fontSize = 13.sp) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close_button), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        },
        containerColor = MaterialTheme.colorScheme.surface
    )
}

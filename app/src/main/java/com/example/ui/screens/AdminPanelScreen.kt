package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.auth.AuthOutcome
import com.example.data.auth.FirebaseAuthHelper
import com.example.data.local.SupportTicketEntity
import com.example.data.model.AdminCloudSyncState
import com.example.data.model.AdminManagedIso
import com.example.data.model.AdminManagedTool
import com.example.data.model.AdminSecuritySettings
import com.example.data.model.AnnouncementSeverity
import com.example.data.model.AppConfig
import com.example.data.model.SupportRequestDocument
import com.example.data.model.ToolkitItem
import com.example.data.model.UserAccount
import com.example.data.model.WindowsIso
import com.example.data.repository.AdminRepository
import com.example.ui.components.AdminConfirmResetDialog
import com.example.ui.components.AdminIsoEditorDialog
import com.example.ui.components.AdminSwitchRow
import com.example.ui.components.AdminToolEditorDialog
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.WinVerifiedGreen
import kotlinx.coroutines.launch

private enum class AdminTab(val label: String) {
    SITE_AND_UPDATES("Site & Updates"),
    ISOS("ISOs"),
    TOOLS("Tools"),
    PRO_AND_PRICING("Pro & Pricing"),
    REQUESTS_AND_SECURITY("Requests & Security")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminPanelScreen(
    appConfig: AppConfig,
    adminSecurity: AdminSecuritySettings,
    cloudSyncState: AdminCloudSyncState,
    currentUser: UserAccount,
    managedIsos: List<AdminManagedIso>,
    managedTools: List<AdminManagedTool>,
    localSupportTickets: List<SupportTicketEntity>,
    cloudSupportRequests: List<SupportRequestDocument>,
    feedbackMessage: String?,
    onClearFeedback: () -> Unit,
    onClose: () -> Unit,
    onGoogleAdminSignedIn: (displayName: String, email: String) -> Unit,
    onRefreshCloud: () -> Unit,
    onSaveConfig: (AppConfig) -> Unit,
    onSaveIso: (iso: WindowsIso, published: Boolean, isCustom: Boolean) -> Unit,
    onToggleIsoPublished: (AdminManagedIso) -> Unit,
    onDeleteOrResetIso: (String) -> Unit,
    onSaveTool: (tool: ToolkitItem, published: Boolean, isCustom: Boolean) -> Unit,
    onToggleToolPublished: (AdminManagedTool) -> Unit,
    onDeleteOrResetTool: (String) -> Unit,
    onUpdateTicketStatus: (refCode: String, cloudDocId: String?, newStatus: String, adminNote: String?) -> Unit,
    onToggleDevicePro: (Boolean) -> Unit,
    onUpdateSecurity: (pinEnabled: Boolean, pinCode: String) -> Unit,
    onResetAllDefaults: () -> Unit
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pinUnlocked by remember { mutableStateOf(!adminSecurity.pinEnabled) }
    LaunchedEffect(adminSecurity.pinEnabled) {
        if (!adminSecurity.pinEnabled) {
            pinUnlocked = true
        }
    }
    var pinEntry by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var isSigningInCloud by remember { mutableStateOf(false) }
    var cloudAuthMessage by remember { mutableStateOf<String?>(null) }

    var showAddIsoDialog by remember { mutableStateOf(false) }
    var editingIsoItem by remember { mutableStateOf<AdminManagedIso?>(null) }
    var showAddToolDialog by remember { mutableStateOf(false) }
    var editingToolItem by remember { mutableStateOf<AdminManagedTool?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_panel_screen"),
        topBar = {
            CenterAlignedTopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("admin_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Admin Control Panel", fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    IconButton(
                        onClick = onRefreshCloud,
                        modifier = Modifier.testTag("admin_refresh_cloud_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Cloud Sync")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (!pinUnlocked) {
                // Optional Admin PIN Gate
                Card(
                    modifier = Modifier
                        .widthIn(max = 440.dp)
                        .fillMaxWidth()
                        .padding(24.dp)
                        .testTag("admin_pin_gate_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text("Admin PIN Required", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "Enter your Admin PIN to open controls.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = pinEntry,
                            onValueChange = { pinEntry = it.filter { ch -> ch.isDigit() }.take(8); pinError = null },
                            label = { Text("PIN Code") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_pin_input")
                        )
                        if (pinError != null) {
                            Text(pinError!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                        }
                        Button(
                            onClick = {
                                if (pinEntry == adminSecurity.pinCode) {
                                    pinUnlocked = true
                                } else {
                                    pinError = "Incorrect PIN. Try again."
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_pin_unlock_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Unlock Admin Panel", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize()
                ) {
                    // Feedback Banner
                    val activeBannerText = feedbackMessage ?: cloudAuthMessage
                    if (activeBannerText != null) {
                        Surface(
                            color = WinVerifiedGreen.copy(alpha = 0.14f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, WinVerifiedGreen.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = activeBannerText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = WinVerifiedGreen,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = {
                                    onClearFeedback()
                                    cloudAuthMessage = null
                                }) {
                                    Text("OK", fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    // Live Firestore Cloud Sync Status Bar
                    AdminCloudSyncBanner(
                        cloudSyncState = cloudSyncState,
                        isSigningIn = isSigningInCloud,
                        onSignInWithGoogle = {
                            isSigningInCloud = true
                            cloudAuthMessage = null
                            scope.launch {
                                when (val outcome = FirebaseAuthHelper.signInWithGoogle(context)) {
                                    is AuthOutcome.Success -> {
                                        isSigningInCloud = false
                                        onGoogleAdminSignedIn(outcome.account.displayName, outcome.account.email)
                                        cloudAuthMessage = if (AdminRepository.isBootstrapAdminEmail(outcome.account.email)) {
                                            "Cloud Admin connected as ${outcome.account.email}"
                                        } else {
                                            "Signed in as ${outcome.account.email} (viewer mode; edits saved locally)"
                                        }
                                    }
                                    is AuthOutcome.Cancelled -> {
                                        isSigningInCloud = false
                                        cloudAuthMessage = outcome.message
                                    }
                                    is AuthOutcome.Error -> {
                                        isSigningInCloud = false
                                        cloudAuthMessage = outcome.message
                                    }
                                }
                            }
                        }
                    )

                    // 5 Admin Tabs
                    ScrollableTabRow(
                        selectedTabIndex = selectedTabIndex,
                        edgePadding = 12.dp,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        AdminTab.entries.forEachIndexed { idx, tab ->
                            Tab(
                                selected = selectedTabIndex == idx,
                                onClick = { selectedTabIndex = idx },
                                text = { Text(tab.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) },
                                modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}")
                            )
                        }
                    }

                    HorizontalDivider()

                    when (AdminTab.entries[selectedTabIndex]) {
                        AdminTab.SITE_AND_UPDATES -> SiteAndUpdatesTab(
                            appConfig = appConfig,
                            onSaveConfig = onSaveConfig
                        )
                        AdminTab.ISOS -> IsosManagerTab(
                            managedIsos = managedIsos,
                            onAddIso = { showAddIsoDialog = true },
                            onEditIso = { editingIsoItem = it },
                            onTogglePublished = onToggleIsoPublished,
                            onDeleteOrReset = onDeleteOrResetIso
                        )
                        AdminTab.TOOLS -> ToolsManagerTab(
                            managedTools = managedTools,
                            onAddTool = { showAddToolDialog = true },
                            onEditTool = { editingToolItem = it },
                            onTogglePublished = onToggleToolPublished,
                            onDeleteOrReset = onDeleteOrResetTool
                        )
                        AdminTab.PRO_AND_PRICING -> ProAndPricingTab(
                            appConfig = appConfig,
                            onSaveConfig = onSaveConfig
                        )
                        AdminTab.REQUESTS_AND_SECURITY -> RequestsAndSecurityTab(
                            currentUser = currentUser,
                            adminSecurity = adminSecurity,
                            localTickets = localSupportTickets,
                            cloudRequests = cloudSupportRequests,
                            onUpdateTicketStatus = onUpdateTicketStatus,
                            onToggleDevicePro = onToggleDevicePro,
                            onUpdateSecurity = onUpdateSecurity,
                            onRequestResetAll = { showResetConfirm = true }
                        )
                    }
                }
            }
        }
    }

    if (showAddIsoDialog) {
        AdminIsoEditorDialog(
            initialItem = null,
            onDismiss = { showAddIsoDialog = false },
            onSave = { iso, pub, custom ->
                onSaveIso(iso, pub, custom)
                showAddIsoDialog = false
            }
        )
    }

    editingIsoItem?.let { item ->
        AdminIsoEditorDialog(
            initialItem = item,
            onDismiss = { editingIsoItem = null },
            onSave = { iso, pub, custom ->
                onSaveIso(iso, pub, custom)
                editingIsoItem = null
            },
            onDeleteOrReset = { id ->
                onDeleteOrResetIso(id)
                editingIsoItem = null
            }
        )
    }

    if (showAddToolDialog) {
        AdminToolEditorDialog(
            initialItem = null,
            onDismiss = { showAddToolDialog = false },
            onSave = { tool, pub, custom ->
                onSaveTool(tool, pub, custom)
                showAddToolDialog = false
            }
        )
    }

    editingToolItem?.let { item ->
        AdminToolEditorDialog(
            initialItem = item,
            onDismiss = { editingToolItem = null },
            onSave = { tool, pub, custom ->
                onSaveTool(tool, pub, custom)
                editingToolItem = null
            },
            onDeleteOrReset = { id ->
                onDeleteOrResetTool(id)
                editingToolItem = null
            }
        )
    }

    if (showResetConfirm) {
        AdminConfirmResetDialog(
            onConfirm = {
                onResetAllDefaults()
                showResetConfirm = false
            },
            onDismiss = { showResetConfirm = false }
        )
    }
}

@Composable
private fun AdminCloudSyncBanner(
    cloudSyncState: AdminCloudSyncState,
    isSigningIn: Boolean,
    onSignInWithGoogle: () -> Unit
) {
    val (bgColor, icon, title, subtitle) = when (cloudSyncState) {
        is AdminCloudSyncState.LiveAdmin -> Quadruple(
            WinVerifiedGreen.copy(alpha = 0.12f),
            Icons.Default.CloudDone,
            "Live Cloud Admin Connected",
            "Signed in as ${cloudSyncState.adminEmail} • Changes publish live to Firestore"
        )
        is AdminCloudSyncState.LiveViewer -> Quadruple(
            Color(0xFFD97706).copy(alpha = 0.12f),
            Icons.Default.CloudOff,
            "Signed in as Viewer (${cloudSyncState.userEmail})",
            "Sign in with admin Google account to publish live to all devices"
        )
        is AdminCloudSyncState.Syncing -> Quadruple(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            Icons.Default.CloudDone,
            "Syncing with Firestore...",
            "Connecting realtime remote configuration listeners"
        )
        is AdminCloudSyncState.Error -> Quadruple(
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
            Icons.Default.CloudOff,
            "Cloud Sync Issue (Local Mode Active)",
            cloudSyncState.message
        )
        AdminCloudSyncState.LocalOnly -> Quadruple(
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            Icons.Default.CloudOff,
            "Local Device Mode",
            "Edits save immediately on this device. Sign in with Google Admin to sync live."
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag("admin_cloud_sync_banner"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (cloudSyncState is AdminCloudSyncState.LiveAdmin) WinVerifiedGreen else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (cloudSyncState !is AdminCloudSyncState.LiveAdmin) {
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onSignInWithGoogle,
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("admin_cloud_signin_btn")
                ) {
                    Text(if (isSigningIn) "..." else "Google Sign-In", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SiteAndUpdatesTab(
    appConfig: AppConfig,
    onSaveConfig: (AppConfig) -> Unit
) {
    var appTitle by remember(appConfig) { mutableStateOf(appConfig.appTitle) }
    var heroBadge by remember(appConfig) { mutableStateOf(appConfig.heroBadge) }
    var heroTitle by remember(appConfig) { mutableStateOf(appConfig.heroTitle) }
    var heroSubtitle by remember(appConfig) { mutableStateOf(appConfig.heroSubtitle) }

    var announcementEnabled by remember(appConfig) { mutableStateOf(appConfig.announcementEnabled) }
    var announcementTitle by remember(appConfig) { mutableStateOf(appConfig.announcementTitle) }
    var announcementMessage by remember(appConfig) { mutableStateOf(appConfig.announcementMessage) }
    var announcementSeverity by remember(appConfig) { mutableStateOf(appConfig.severityEnum()) }

    var maintenanceMode by remember(appConfig) { mutableStateOf(appConfig.maintenanceMode) }
    var maintenanceMessage by remember(appConfig) { mutableStateOf(appConfig.maintenanceMessage) }

    var forceUpdateWarning by remember(appConfig) { mutableStateOf(appConfig.forceUpdateWarning) }
    var remoteLatestVersion by remember(appConfig) { mutableStateOf(appConfig.remoteLatestVersion) }
    var remoteUpdateTitle by remember(appConfig) { mutableStateOf(appConfig.remoteUpdateTitle) }
    var remoteUpdateNotes by remember(appConfig) { mutableStateOf(appConfig.remoteUpdateNotes) }
    var remoteUpdateUrl by remember(appConfig) { mutableStateOf(appConfig.remoteUpdateUrl) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_site_lazy_column"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("App Branding & Hero Header", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = appTitle,
                        onValueChange = { appTitle = it },
                        label = { Text("Top Bar App Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_app_title_input")
                    )
                    OutlinedTextField(
                        value = heroBadge,
                        onValueChange = { heroBadge = it },
                        label = { Text("Hero Badge") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = heroTitle,
                        onValueChange = { heroTitle = it },
                        label = { Text("Explore Hero Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_hero_title_input")
                    )
                    OutlinedTextField(
                        value = heroSubtitle,
                        onValueChange = { heroSubtitle = it },
                        label = { Text("Explore Hero Subtitle") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Global Announcement Banner", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    AdminSwitchRow(
                        title = "Show Announcement Banner",
                        subtitle = "Displays a colored notice banner at the top of the app",
                        checked = announcementEnabled,
                        onCheckedChange = { announcementEnabled = it },
                        testTag = "admin_announcement_switch"
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AnnouncementSeverity.entries.forEach { sev ->
                            FilterChip(
                                selected = announcementSeverity == sev,
                                onClick = { announcementSeverity = sev },
                                label = { Text(sev.displayName, fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = announcementTitle,
                        onValueChange = { announcementTitle = it },
                        label = { Text("Banner Title") },
                        placeholder = { Text("e.g., Windows 11 26H2 Now Available") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_announcement_title_input")
                    )
                    OutlinedTextField(
                        value = announcementMessage,
                        onValueChange = { announcementMessage = it },
                        label = { Text("Banner Message") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("admin_announcement_msg_input")
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Maintenance & Remote Version Update", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    AdminSwitchRow(
                        title = "Maintenance Mode Notice",
                        subtitle = "Warn users that catalog maintenance is underway",
                        checked = maintenanceMode,
                        onCheckedChange = { maintenanceMode = it }
                    )
                    if (maintenanceMode) {
                        OutlinedTextField(
                            value = maintenanceMessage,
                            onValueChange = { maintenanceMessage = it },
                            label = { Text("Maintenance Banner Message") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    HorizontalDivider()
                    AdminSwitchRow(
                        title = "Force 'Older Version' Update Prompt",
                        subtitle = "Show update banner & download prompt when newer than installed app",
                        checked = forceUpdateWarning,
                        onCheckedChange = { forceUpdateWarning = it },
                        testTag = "admin_force_update_switch"
                    )
                    OutlinedTextField(
                        value = remoteLatestVersion,
                        onValueChange = { remoteLatestVersion = it },
                        label = { Text("Target Latest Version Tag (e.g., v1.2)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = remoteUpdateTitle,
                        onValueChange = { remoteUpdateTitle = it },
                        label = { Text("Release Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = remoteUpdateNotes,
                        onValueChange = { remoteUpdateNotes = it },
                        label = { Text("Release Notes") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = remoteUpdateUrl,
                        onValueChange = { remoteUpdateUrl = it },
                        label = { Text("New Version Download / Releases URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            Button(
                onClick = {
                    onSaveConfig(
                        appConfig.copy(
                            appTitle = appTitle,
                            heroBadge = heroBadge,
                            heroTitle = heroTitle,
                            heroSubtitle = heroSubtitle,
                            announcementEnabled = announcementEnabled,
                            announcementTitle = announcementTitle,
                            announcementMessage = announcementMessage,
                            announcementSeverity = announcementSeverity.name,
                            maintenanceMode = maintenanceMode,
                            maintenanceMessage = maintenanceMessage,
                            forceUpdateWarning = forceUpdateWarning,
                            remoteLatestVersion = remoteLatestVersion,
                            remoteUpdateTitle = remoteUpdateTitle,
                            remoteUpdateNotes = remoteUpdateNotes,
                            remoteUpdateUrl = remoteUpdateUrl
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("admin_save_site_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Site & Update Settings", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun IsosManagerTab(
    managedIsos: List<AdminManagedIso>,
    onAddIso: () -> Unit,
    onEditIso: (AdminManagedIso) -> Unit,
    onTogglePublished: (AdminManagedIso) -> Unit,
    onDeleteOrReset: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(managedIsos, search) {
        val q = search.trim()
        if (q.isBlank()) managedIsos
        else managedIsos.filter {
            it.iso.title.contains(q, ignoreCase = true) ||
                it.iso.id.contains(q, ignoreCase = true) ||
                it.iso.versionTag.contains(q, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Filter ${managedIsos.size} ISOs...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = onAddIso,
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("admin_add_iso_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add ISO", fontWeight = FontWeight.Bold)
                }
            }
        }

        items(filtered, key = { it.iso.id }) { item ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (item.published) {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                    }
                ),
                border = if (!item.published) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_iso_row_${item.iso.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = item.iso.title,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (item.isCustom) AdminTagChip("Custom", MaterialTheme.colorScheme.primary)
                            if (item.isOverridden) AdminTagChip("Edited", Color(0xFFD97706))
                            if (!item.published) AdminTagChip("Hidden", MaterialTheme.colorScheme.error)
                            if (item.iso.requiresProSubscription) AdminTagChip("Pro", Color(0xFF8B5CF6))
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${item.iso.category.displayName} • ${item.iso.versionTag} • ${item.iso.estimatedSize}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(onClick = { onTogglePublished(item) }) {
                        Icon(
                            imageVector = if (item.published) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = if (item.published) "Hide ISO" else "Show ISO"
                        )
                    }
                    IconButton(
                        onClick = { onEditIso(item) },
                        modifier = Modifier.testTag("admin_edit_iso_btn_${item.iso.id}")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit ISO", tint = MaterialTheme.colorScheme.primary)
                    }
                    if (item.isCustom || item.isOverridden) {
                        IconButton(onClick = { onDeleteOrReset(item.iso.id) }) {
                            Icon(
                                imageVector = if (item.isCustom) Icons.Default.Delete else Icons.Default.Restore,
                                contentDescription = if (item.isCustom) "Delete ISO" else "Reset ISO",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolsManagerTab(
    managedTools: List<AdminManagedTool>,
    onAddTool: () -> Unit,
    onEditTool: (AdminManagedTool) -> Unit,
    onTogglePublished: (AdminManagedTool) -> Unit,
    onDeleteOrReset: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Tools Kit (${managedTools.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onAddTool,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("admin_add_tool_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Tool", fontWeight = FontWeight.Bold)
                }
            }
        }

        items(managedTools, key = { it.tool.id }) { item ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(item.tool.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            if (item.isCustom) AdminTagChip("Custom", MaterialTheme.colorScheme.primary)
                            if (item.isOverridden) AdminTagChip("Edited", Color(0xFFD97706))
                            if (!item.published) AdminTagChip("Hidden", MaterialTheme.colorScheme.error)
                        }
                        Text(
                            text = "${item.tool.vendor} • v${item.tool.version} • .${item.tool.fileExtension}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onTogglePublished(item) }) {
                        Icon(
                            imageVector = if (item.published) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = "Toggle Tool Visibility"
                        )
                    }
                    IconButton(
                        onClick = { onEditTool(item) },
                        modifier = Modifier.testTag("admin_edit_tool_btn_${item.tool.id}")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Tool", tint = MaterialTheme.colorScheme.primary)
                    }
                    if (item.isCustom || item.isOverridden) {
                        IconButton(onClick = { onDeleteOrReset(item.tool.id) }) {
                            Icon(
                                imageVector = if (item.isCustom) Icons.Default.Delete else Icons.Default.Restore,
                                contentDescription = "Reset Tool",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProAndPricingTab(
    appConfig: AppConfig,
    onSaveConfig: (AppConfig) -> Unit
) {
    var unlockAllProFree by remember(appConfig) { mutableStateOf(appConfig.unlockAllProFree) }
    var starterLabel by remember(appConfig) { mutableStateOf(appConfig.proStarterLabel) }
    var starterPrice by remember(appConfig) { mutableStateOf(appConfig.proStarterPrice) }
    var monthlyLabel by remember(appConfig) { mutableStateOf(appConfig.proMonthlyLabel) }
    var monthlyPrice by remember(appConfig) { mutableStateOf(appConfig.proMonthlyPrice) }
    var annualLabel by remember(appConfig) { mutableStateOf(appConfig.proAnnualLabel) }
    var annualPrice by remember(appConfig) { mutableStateOf(appConfig.proAnnualPrice) }
    var lifetimeLabel by remember(appConfig) { mutableStateOf(appConfig.proLifetimeLabel) }
    var lifetimePrice by remember(appConfig) { mutableStateOf(appConfig.proLifetimePrice) }
    var adminEmail by remember(appConfig) { mutableStateOf(appConfig.adminContactEmail) }
    var websiteUrl by remember(appConfig) { mutableStateOf(appConfig.websiteUrl) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Global Pro Access Override", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    AdminSwitchRow(
                        title = "Unlock All macOS & Pro ISOs Free",
                        subtitle = "Bypasses the Pro gate for all users right away",
                        checked = unlockAllProFree,
                        onCheckedChange = { unlockAllProFree = it },
                        testTag = "admin_unlock_all_pro_switch"
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Subscription Plan Names & Prices", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    PlanPricePairRow(
                        labelValue = starterLabel,
                        onLabelChange = { starterLabel = it },
                        priceValue = starterPrice,
                        onPriceChange = { starterPrice = it },
                        title = "Starter (Pro 1)"
                    )
                    PlanPricePairRow(
                        labelValue = monthlyLabel,
                        onLabelChange = { monthlyLabel = it },
                        priceValue = monthlyPrice,
                        onPriceChange = { monthlyPrice = it },
                        title = "Monthly Plan"
                    )
                    PlanPricePairRow(
                        labelValue = annualLabel,
                        onLabelChange = { annualLabel = it },
                        priceValue = annualPrice,
                        onPriceChange = { annualPrice = it },
                        title = "Annual Plan"
                    )
                    PlanPricePairRow(
                        labelValue = lifetimeLabel,
                        onLabelChange = { lifetimeLabel = it },
                        priceValue = lifetimePrice,
                        onPriceChange = { lifetimePrice = it },
                        title = "Lifetime Plan"
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Support & Portal Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = adminEmail,
                        onValueChange = { adminEmail = it },
                        label = { Text("Admin Contact / Support Email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_contact_email_input")
                    )
                    OutlinedTextField(
                        value = websiteUrl,
                        onValueChange = { websiteUrl = it },
                        label = { Text("Website Portal URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            Button(
                onClick = {
                    fun extractInt(priceText: String, fallback: Int): Int {
                        return priceText.filter { it.isDigit() }.toIntOrNull() ?: fallback
                    }
                    onSaveConfig(
                        appConfig.copy(
                            unlockAllProFree = unlockAllProFree,
                            proStarterLabel = starterLabel,
                            proStarterPrice = starterPrice,
                            proStarterPriceInr = extractInt(starterPrice, appConfig.proStarterPriceInr),
                            proMonthlyLabel = monthlyLabel,
                            proMonthlyPrice = monthlyPrice,
                            proMonthlyPriceInr = extractInt(monthlyPrice, appConfig.proMonthlyPriceInr),
                            proAnnualLabel = annualLabel,
                            proAnnualPrice = annualPrice,
                            proAnnualPriceInr = extractInt(annualPrice, appConfig.proAnnualPriceInr),
                            proLifetimeLabel = lifetimeLabel,
                            proLifetimePrice = lifetimePrice,
                            proLifetimePriceInr = extractInt(lifetimePrice, appConfig.proLifetimePriceInr),
                            adminContactEmail = adminEmail,
                            websiteUrl = websiteUrl
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("admin_save_pricing_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Pricing & Contact Settings", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PlanPricePairRow(
    title: String,
    labelValue: String,
    onLabelChange: (String) -> Unit,
    priceValue: String,
    onPriceChange: (String) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = labelValue,
            onValueChange = onLabelChange,
            label = { Text("$title Label") },
            singleLine = true,
            modifier = Modifier.weight(1.2f)
        )
        OutlinedTextField(
            value = priceValue,
            onValueChange = onPriceChange,
            label = { Text("Price") },
            singleLine = true,
            modifier = Modifier.weight(0.8f)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RequestsAndSecurityTab(
    currentUser: UserAccount,
    adminSecurity: AdminSecuritySettings,
    localTickets: List<SupportTicketEntity>,
    cloudRequests: List<SupportRequestDocument>,
    onUpdateTicketStatus: (refCode: String, cloudDocId: String?, newStatus: String, adminNote: String?) -> Unit,
    onToggleDevicePro: (Boolean) -> Unit,
    onUpdateSecurity: (pinEnabled: Boolean, pinCode: String) -> Unit,
    onRequestResetAll: () -> Unit
) {
    var pinEnabled by remember(adminSecurity) { mutableStateOf(adminSecurity.pinEnabled) }
    var pinCode by remember(adminSecurity) { mutableStateOf(adminSecurity.pinCode) }

    val mergedRequests = remember(localTickets, cloudRequests) {
        val cloudByRef = cloudRequests.associateBy { it.referenceCode }
        val fromCloud = cloudRequests.map { doc ->
            MergedRequestItem(
                referenceCode = doc.referenceCode,
                cloudDocId = doc.id,
                topic = doc.topic,
                email = doc.email,
                subject = doc.subject,
                status = doc.status,
                adminNote = doc.adminNote
            )
        }
        val localOnly = localTickets
            .filter { it.referenceCode !in cloudByRef }
            .map { local ->
                MergedRequestItem(
                    referenceCode = local.referenceCode,
                    cloudDocId = null,
                    topic = local.topic,
                    email = local.email,
                    subject = local.subject,
                    status = local.status,
                    adminNote = null
                )
            }
        fromCloud + localOnly
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Device Pro & Admin Security", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    AdminSwitchRow(
                        title = "Enable Pro Pass on This Device",
                        subtitle = "Active user: ${currentUser.displayName}",
                        checked = currentUser.isProSubscribed,
                        onCheckedChange = onToggleDevicePro,
                        testTag = "admin_device_pro_switch"
                    )
                    HorizontalDivider()
                    AdminSwitchRow(
                        title = "Protect Admin Panel with PIN",
                        subtitle = "Requires PIN before opening Admin controls",
                        checked = pinEnabled,
                        onCheckedChange = {
                            pinEnabled = it
                            onUpdateSecurity(it, pinCode)
                        }
                    )
                    OutlinedTextField(
                        value = pinCode,
                        onValueChange = { pinCode = it.filter { ch -> ch.isDigit() }.take(8) },
                        label = { Text("Admin PIN (4–8 digits)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { onUpdateSecurity(pinEnabled, pinCode) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Save PIN Settings")
                    }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.SupportAgent, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Support & Pro Requests (${mergedRequests.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }

        if (mergedRequests.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No support or Pro activation requests yet.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(mergedRequests, key = { "${it.referenceCode}_${it.cloudDocId}" }) { req ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${req.referenceCode} • ${req.topic}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            AdminTagChip(req.status, WinVerifiedGreen)
                        }
                        Text(req.subject, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                        Text(req.email, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Approved", "Sent to Gmail", "Resolved").forEach { nextStatus ->
                                OutlinedButton(
                                    onClick = { onUpdateTicketStatus(req.referenceCode, req.cloudDocId, nextStatus, null) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(nextStatus, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            HorizontalDivider()
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = onRequestResetAll,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_reset_all_btn"),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Restore, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Reset All Overrides to Factory Defaults", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private data class MergedRequestItem(
    val referenceCode: String,
    val cloudDocId: String?,
    val topic: String,
    val email: String,
    val subject: String,
    val status: String,
    val adminNote: String?
)

@Composable
private fun AdminTagChip(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text = text, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AdminManagedIso
import com.example.data.model.AdminManagedTool
import com.example.data.model.IsoCategory
import com.example.data.model.OsVendor
import com.example.data.model.ToolkitCategory
import com.example.data.model.ToolkitItem
import com.example.data.model.WindowsIso
import com.example.data.repository.AdminRepository

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminIsoEditorDialog(
    initialItem: AdminManagedIso?,
    onDismiss: () -> Unit,
    onSave: (iso: WindowsIso, published: Boolean, isCustom: Boolean) -> Unit,
    onDeleteOrReset: ((String) -> Unit)? = null
) {
    val isCreating = initialItem == null
    val base = initialItem?.iso

    var slugInput by remember { mutableStateOf(base?.id ?: "") }
    var title by remember { mutableStateOf(base?.title ?: "") }
    var versionTag by remember { mutableStateOf(base?.versionTag ?: "Version 25H2") }
    var buildNumber by remember { mutableStateOf(base?.buildNumber ?: "Build 26200") }
    var selectedCategory by remember {
        mutableStateOf(
            base?.category?.takeIf { it != IsoCategory.ALL } ?: IsoCategory.WINDOWS_11
        )
    }
    var selectedVendor by remember { mutableStateOf(base?.osVendor ?: OsVendor.MICROSOFT) }
    var releaseDate by remember { mutableStateOf(base?.releaseDate ?: "2026") }
    var estimatedSize by remember { mutableStateOf(base?.estimatedSize ?: "5.4 GB") }
    var architecturesCsv by remember {
        mutableStateOf(base?.supportedArchitectures?.joinToString(", ") ?: "x64 (64-bit)")
    }
    var editionsCsv by remember {
        mutableStateOf(base?.editions?.joinToString(", ") ?: "Home, Pro, Education")
    }
    var directUrl by remember { mutableStateOf(base?.directDownloadUrlTemplate ?: "") }
    var portalUrl by remember { mutableStateOf(base?.officialPortalUrl ?: "") }
    var sha256 by remember { mutableStateOf(base?.officialSha256 ?: "") }
    var badge by remember { mutableStateOf(base?.downloadCountBadge ?: "Official Release") }
    var cdnNotice by remember { mutableStateOf(base?.officialCdnNotice ?: "Direct official CDN download.") }
    var recommended by remember { mutableStateOf(base?.isRecommended ?: false) }
    var requiresPro by remember { mutableStateOf(base?.requiresProSubscription ?: false) }
    var published by remember { mutableStateOf(initialItem?.published ?: true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(24.dp))
                .testTag("admin_iso_editor_dialog"),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isCreating) "Add New OS ISO" else "Edit ISO Entry",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close ISO Editor")
                    }
                }

                if (isCreating) {
                    OutlinedTextField(
                        value = slugInput,
                        onValueChange = { slugInput = it; validationError = null },
                        label = { Text("Custom ID / Slug (auto-generated if blank)") },
                        placeholder = { Text("e.g., win11-26h2-custom") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        text = "ID: ${base?.id}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; validationError = null },
                    label = { Text("ISO Title *") },
                    placeholder = { Text("Windows 11 Pro (26H2)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_iso_title_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = versionTag,
                        onValueChange = { versionTag = it },
                        label = { Text("Version Tag") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = buildNumber,
                        onValueChange = { buildNumber = it },
                        label = { Text("Build") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = estimatedSize,
                        onValueChange = { estimatedSize = it },
                        label = { Text("Size") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = releaseDate,
                        onValueChange = { releaseDate = it },
                        label = { Text("Release Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Category", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IsoCategory.entries.filter { it != IsoCategory.ALL }.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.displayName, fontSize = 11.sp) }
                        )
                    }
                }

                Text("Vendor", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OsVendor.entries.forEach { vendor ->
                        FilterChip(
                            selected = selectedVendor == vendor,
                            onClick = { selectedVendor = vendor },
                            label = { Text(vendor.vendorName) }
                        )
                    }
                }

                OutlinedTextField(
                    value = directUrl,
                    onValueChange = { directUrl = it; validationError = null },
                    label = { Text("Direct Download URL *") },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_iso_direct_url_input")
                )

                OutlinedTextField(
                    value = portalUrl,
                    onValueChange = { portalUrl = it },
                    label = { Text("Official Portal / Archive Page URL") },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = sha256,
                    onValueChange = { sha256 = it },
                    label = { Text("Official SHA-256 Checksum") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = architecturesCsv,
                    onValueChange = { architecturesCsv = it },
                    label = { Text("Architectures (comma-separated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = editionsCsv,
                    onValueChange = { editionsCsv = it },
                    label = { Text("Editions (comma-separated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = badge,
                        onValueChange = { badge = it },
                        label = { Text("Badge Label") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cdnNotice,
                        onValueChange = { cdnNotice = it },
                        label = { Text("CDN Notice") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider()

                AdminSwitchRow(
                    title = "Visible / Published in Catalog",
                    subtitle = "Hide an ISO from Explore without deleting it",
                    checked = published,
                    onCheckedChange = { published = it }
                )
                AdminSwitchRow(
                    title = "Recommended Badge",
                    subtitle = "Highlight this release at the top",
                    checked = recommended,
                    onCheckedChange = { recommended = it }
                )
                AdminSwitchRow(
                    title = "Requires Pro Subscription",
                    subtitle = "Gate downloads behind WinISO Pro",
                    checked = requiresPro,
                    onCheckedChange = { requiresPro = it }
                )

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = {
                        val cleanTitle = title.trim()
                        val cleanUrl = directUrl.trim().ifBlank { portalUrl.trim() }
                        if (cleanTitle.isBlank()) {
                            validationError = "Please enter an ISO title."
                            return@Button
                        }
                        if (cleanUrl.isBlank()) {
                            validationError = "Please enter a download or portal URL."
                            return@Button
                        }

                        val finalId = if (isCreating) {
                            AdminRepository.sanitizeDocumentId(slugInput.ifBlank { cleanTitle })
                        } else {
                            base!!.id
                        }
                        val archList = architecturesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                            .ifEmpty { listOf("x64 (64-bit)") }
                        val editionList = editionsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                            .ifEmpty { listOf("Official Edition") }

                        val updatedIso = WindowsIso(
                            id = finalId,
                            title = cleanTitle,
                            versionTag = versionTag.trim().ifBlank { "1.0" },
                            buildNumber = buildNumber.trim().ifBlank { "Official Build" },
                            category = selectedCategory,
                            releaseDate = releaseDate.trim().ifBlank { "Latest" },
                            estimatedSize = estimatedSize.trim().ifBlank { "5.0 GB" },
                            supportedArchitectures = archList,
                            editions = editionList,
                            officialPortalUrl = portalUrl.trim().ifBlank { cleanUrl },
                            directDownloadUrlTemplate = cleanUrl,
                            officialSha256 = sha256.trim().ifBlank { "Pending SHA-256 verification" },
                            features = base?.features ?: listOf("Admin curated release"),
                            systemRequirements = base?.systemRequirements ?: listOf("64-bit processor, 8 GB USB drive"),
                            isRecommended = recommended,
                            downloadCountBadge = badge.trim().ifBlank { "Official Release" },
                            officialCdnNotice = cdnNotice.trim().ifBlank { "Direct official CDN download." },
                            osVendor = selectedVendor,
                            requiresProSubscription = requiresPro
                        )
                        onSave(updatedIso, published, initialItem?.isCustom ?: true)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_save_iso_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isCreating) "Add ISO to Catalog" else "Save ISO Changes", fontWeight = FontWeight.Bold)
                }

                if (!isCreating && (initialItem?.isCustom == true || initialItem?.isOverridden == true) && onDeleteOrReset != null) {
                    OutlinedButton(
                        onClick = { onDeleteOrReset(base!!.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = if (initialItem.isCustom) Icons.Default.Delete else Icons.Default.Restore,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (initialItem.isCustom) "Delete Custom ISO" else "Restore Built-in Default")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminToolEditorDialog(
    initialItem: AdminManagedTool?,
    onDismiss: () -> Unit,
    onSave: (tool: ToolkitItem, published: Boolean, isCustom: Boolean) -> Unit,
    onDeleteOrReset: ((String) -> Unit)? = null
) {
    val isCreating = initialItem == null
    val base = initialItem?.tool

    var slugInput by remember { mutableStateOf(base?.id ?: "") }
    var name by remember { mutableStateOf(base?.name ?: "") }
    var vendor by remember { mutableStateOf(base?.vendor ?: "") }
    var version by remember { mutableStateOf(base?.version ?: "1.0") }
    var sizeLabel by remember { mutableStateOf(base?.sizeLabel ?: "5 MB") }
    var platform by remember { mutableStateOf(base?.platform ?: "Windows 11 / 10") }
    var selectedCategory by remember {
        mutableStateOf(
            base?.category?.takeIf { it != ToolkitCategory.ALL } ?: ToolkitCategory.BOOTABLE_USB
        )
    }
    var summary by remember { mutableStateOf(base?.summary ?: "") }
    var fileExtension by remember { mutableStateOf(base?.fileExtension ?: "exe") }
    var directUrl by remember { mutableStateOf(base?.directDownloadUrl ?: "") }
    var portalUrl by remember { mutableStateOf(base?.officialPortalUrl ?: "") }
    var recommended by remember { mutableStateOf(base?.isRecommended ?: false) }
    var published by remember { mutableStateOf(initialItem?.published ?: true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(24.dp))
                .testTag("admin_tool_editor_dialog"),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isCreating) "Add New Utility Tool" else "Edit Utility Tool",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Tool Editor")
                    }
                }

                if (isCreating) {
                    OutlinedTextField(
                        value = slugInput,
                        onValueChange = { slugInput = it },
                        label = { Text("Custom Tool ID (auto-generated if blank)") },
                        placeholder = { Text("e.g., tool-ventoy") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; validationError = null },
                    label = { Text("Tool Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_tool_name_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = vendor,
                        onValueChange = { vendor = it },
                        label = { Text("Vendor") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = version,
                        onValueChange = { version = it },
                        label = { Text("Version") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sizeLabel,
                        onValueChange = { sizeLabel = it },
                        label = { Text("Size") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fileExtension,
                        onValueChange = { fileExtension = it },
                        label = { Text("Extension (exe/zip)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = platform,
                    onValueChange = { platform = it },
                    label = { Text("Supported Platform") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Category", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ToolkitCategory.entries.filter { it != ToolkitCategory.ALL }.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.displayName, fontSize = 11.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("Description / Summary") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = directUrl,
                    onValueChange = { directUrl = it; validationError = null },
                    label = { Text("Direct Download URL *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_tool_url_input")
                )

                OutlinedTextField(
                    value = portalUrl,
                    onValueChange = { portalUrl = it },
                    label = { Text("Official Portal URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()

                AdminSwitchRow(
                    title = "Published in Tools Kit",
                    subtitle = "Hide from Tools Kit & Explore when disabled",
                    checked = published,
                    onCheckedChange = { published = it }
                )
                AdminSwitchRow(
                    title = "Featured on Explore Home",
                    subtitle = "Include in the home screen Tools Kit strip",
                    checked = recommended,
                    onCheckedChange = { recommended = it }
                )

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }

                Button(
                    onClick = {
                        val cleanName = name.trim()
                        val cleanDirect = directUrl.trim().ifBlank { portalUrl.trim() }
                        if (cleanName.isBlank()) {
                            validationError = "Please enter a tool name."
                            return@Button
                        }
                        if (cleanDirect.isBlank()) {
                            validationError = "Please enter a download URL."
                            return@Button
                        }
                        val finalId = if (isCreating) {
                            val rawSlug = slugInput.ifBlank { "tool-$cleanName" }
                            AdminRepository.sanitizeDocumentId(rawSlug)
                        } else {
                            base!!.id
                        }
                        val updatedTool = ToolkitItem(
                            id = finalId,
                            name = cleanName,
                            vendor = vendor.trim().ifBlank { "Official" },
                            version = version.trim().ifBlank { "1.0" },
                            sizeLabel = sizeLabel.trim().ifBlank { "5 MB" },
                            platform = platform.trim().ifBlank { "Windows" },
                            category = selectedCategory,
                            summary = summary.trim().ifBlank { "Official Windows setup & USB utility." },
                            fileExtension = fileExtension.trim().trimStart('.').ifBlank { "exe" },
                            directDownloadUrl = cleanDirect,
                            officialPortalUrl = portalUrl.trim().ifBlank { cleanDirect },
                            isRecommended = recommended
                        )
                        onSave(updatedTool, published, initialItem?.isCustom ?: true)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_save_tool_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isCreating) "Add Tool" else "Save Tool Changes", fontWeight = FontWeight.Bold)
                }

                if (!isCreating && (initialItem?.isCustom == true || initialItem?.isOverridden == true) && onDeleteOrReset != null) {
                    OutlinedButton(
                        onClick = { onDeleteOrReset(base!!.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = if (initialItem.isCustom) Icons.Default.Delete else Icons.Default.Restore,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (initialItem.isCustom) "Delete Custom Tool" else "Restore Built-in Tool")
                    }
                }
            }
        }
    }
}

@Composable
fun AdminConfirmResetDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reset All App Defaults?", fontWeight = FontWeight.Bold) },
        text = {
            Text("This will restore the default app title, banners, pricing, ISOs, and tools—and remove custom ISOs/tools both locally and in Firestore (when signed in as Admin).")
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("confirm_reset_all_btn")
            ) {
                Text("Reset Everything")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun AdminSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

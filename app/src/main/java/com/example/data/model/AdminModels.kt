package com.example.data.model

import androidx.annotation.Keep
import com.example.data.util.AppUpdateChecker
import com.example.data.util.DownloadHelper
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AnnouncementSeverity(val displayName: String, val colorHex: Long) {
    INFO("Info (Blue)", 0xFF0078D4),
    SUCCESS("Success (Green)", 0xFF107C41),
    WARNING("Warning (Amber)", 0xFFD97706),
    ALERT("Alert (Red)", 0xFFD13438);

    companion object {
        fun fromRaw(raw: String?): AnnouncementSeverity =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: INFO
    }
}

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "global",
    val appTitle: String = "WinISO Hub",
    val heroBadge: String = "Official CDN Sources",
    val heroTitle: String = "Windows & macOS ISOs",
    val heroSubtitle: String = "Clean installation images sourced directly from Microsoft and Apple servers",
    val announcementEnabled: Boolean = false,
    val announcementTitle: String = "",
    val announcementMessage: String = "",
    val announcementSeverity: String = AnnouncementSeverity.INFO.name,
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "Catalog maintenance in progress. Official download portals remain available.",
    val unlockAllProFree: Boolean = false,
    val proStarterLabel: String = SubscriptionPlan.PRO_1.displayName,
    val proStarterPrice: String = SubscriptionPlan.PRO_1.priceLabel,
    val proStarterPriceInr: Int = SubscriptionPlan.PRO_1.amountInr,
    val proMonthlyLabel: String = SubscriptionPlan.MONTHLY.displayName,
    val proMonthlyPrice: String = SubscriptionPlan.MONTHLY.priceLabel,
    val proMonthlyPriceInr: Int = SubscriptionPlan.MONTHLY.amountInr,
    val proAnnualLabel: String = SubscriptionPlan.ANNUAL.displayName,
    val proAnnualPrice: String = SubscriptionPlan.ANNUAL.priceLabel,
    val proAnnualPriceInr: Int = SubscriptionPlan.ANNUAL.amountInr,
    val proLifetimeLabel: String = SubscriptionPlan.LIFETIME.displayName,
    val proLifetimePrice: String = SubscriptionPlan.LIFETIME.priceLabel,
    val proLifetimePriceInr: Int = SubscriptionPlan.LIFETIME.amountInr,
    val adminContactEmail: String = DownloadHelper.ADMIN_EMAIL,
    val websiteUrl: String = "https://winisohub.app",
    val remoteMinVersion: String = "1.0",
    val remoteLatestVersion: String = "",
    val remoteUpdateTitle: String = "",
    val remoteUpdateNotes: String = "",
    val remoteUpdateUrl: String = AppUpdateChecker.RELEASES_PAGE_URL,
    val forceUpdateWarning: Boolean = false,
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun severityEnum(): AnnouncementSeverity = AnnouncementSeverity.fromRaw(announcementSeverity)

    fun labelForPlan(plan: SubscriptionPlan): String = when (plan) {
        SubscriptionPlan.PRO_1 -> proStarterLabel.ifBlank { plan.displayName }
        SubscriptionPlan.MONTHLY -> proMonthlyLabel.ifBlank { plan.displayName }
        SubscriptionPlan.ANNUAL -> proAnnualLabel.ifBlank { plan.displayName }
        SubscriptionPlan.LIFETIME -> proLifetimeLabel.ifBlank { plan.displayName }
        SubscriptionPlan.NONE -> plan.displayName
    }

    fun priceForPlan(plan: SubscriptionPlan): String = when (plan) {
        SubscriptionPlan.PRO_1 -> proStarterPrice.ifBlank { plan.priceLabel }
        SubscriptionPlan.MONTHLY -> proMonthlyPrice.ifBlank { plan.priceLabel }
        SubscriptionPlan.ANNUAL -> proAnnualPrice.ifBlank { plan.priceLabel }
        SubscriptionPlan.LIFETIME -> proLifetimePrice.ifBlank { plan.priceLabel }
        SubscriptionPlan.NONE -> plan.priceLabel
    }
}

@Keep
@IgnoreExtraProperties
data class AdminIsoDocument(
    @DocumentId val id: String = "",
    val title: String = "",
    val versionTag: String = "",
    val buildNumber: String = "",
    val category: String = IsoCategory.WINDOWS_11.name,
    val releaseDate: String = "",
    val estimatedSize: String = "",
    val supportedArchitectures: List<String> = emptyList(),
    val editions: List<String> = emptyList(),
    val officialPortalUrl: String = "",
    val directDownloadUrlTemplate: String = "",
    val officialSha256: String = "",
    val features: List<String> = emptyList(),
    val systemRequirements: List<String> = emptyList(),
    val recommended: Boolean = false,
    val downloadCountBadge: String = "Official Release",
    val officialCdnNotice: String = "Direct official CDN download.",
    val osVendor: String = OsVendor.MICROSOFT.name,
    val requiresProSubscription: Boolean = false,
    val published: Boolean = true,
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toWindowsIso(): WindowsIso {
        val cat = IsoCategory.entries.firstOrNull { it.name == category } ?: IsoCategory.WINDOWS_11
        val vendor = OsVendor.entries.firstOrNull { it.name == osVendor } ?: OsVendor.MICROSOFT
        return WindowsIso(
            id = id,
            title = title,
            versionTag = versionTag,
            buildNumber = buildNumber,
            category = cat,
            releaseDate = releaseDate,
            estimatedSize = estimatedSize,
            supportedArchitectures = supportedArchitectures.ifEmpty { listOf("x64 (64-bit)") },
            editions = editions.ifEmpty { listOf("Official Edition") },
            officialPortalUrl = officialPortalUrl,
            directDownloadUrlTemplate = directDownloadUrlTemplate,
            officialSha256 = officialSha256,
            features = features,
            systemRequirements = systemRequirements,
            isRecommended = recommended,
            downloadCountBadge = downloadCountBadge.ifBlank { "Official Release" },
            officialCdnNotice = officialCdnNotice.ifBlank { "Direct official CDN download." },
            osVendor = vendor,
            requiresProSubscription = requiresProSubscription
        )
    }
}

@Keep
@IgnoreExtraProperties
data class AdminToolDocument(
    @DocumentId val id: String = "",
    val name: String = "",
    val vendor: String = "",
    val version: String = "",
    val sizeLabel: String = "",
    val platform: String = "",
    val category: String = ToolkitCategory.BOOTABLE_USB.name,
    val summary: String = "",
    val fileExtension: String = "exe",
    val directDownloadUrl: String = "",
    val officialPortalUrl: String = "",
    val recommended: Boolean = false,
    val published: Boolean = true,
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toToolkitItem(): ToolkitItem {
        val cat = ToolkitCategory.entries.firstOrNull { it.name == category } ?: ToolkitCategory.BOOTABLE_USB
        return ToolkitItem(
            id = id,
            name = name,
            vendor = vendor,
            version = version,
            sizeLabel = sizeLabel,
            platform = platform,
            category = cat,
            summary = summary,
            fileExtension = fileExtension,
            directDownloadUrl = directDownloadUrl,
            officialPortalUrl = officialPortalUrl,
            isRecommended = recommended
        )
    }
}

@Keep
@IgnoreExtraProperties
data class SupportRequestDocument(
    @DocumentId val id: String = "",
    val userId: String = "",
    val referenceCode: String = "",
    val topic: String = "",
    val email: String = "",
    val subject: String = "",
    val message: String = "",
    val diagnosticsSummary: String = "",
    val status: String = "Submitted",
    val adminNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AdminManagedIso(
    val iso: WindowsIso,
    val published: Boolean,
    val isOverridden: Boolean,
    val isCustom: Boolean
)

data class AdminManagedTool(
    val tool: ToolkitItem,
    val published: Boolean,
    val isOverridden: Boolean,
    val isCustom: Boolean
)

data class AdminSecuritySettings(
    val pinEnabled: Boolean = false,
    val pinCode: String = "1234"
)

sealed class AdminCloudSyncState {
    object LocalOnly : AdminCloudSyncState()
    object Syncing : AdminCloudSyncState()
    data class LiveAdmin(val adminEmail: String) : AdminCloudSyncState()
    data class LiveViewer(val userEmail: String) : AdminCloudSyncState()
    data class Error(val message: String) : AdminCloudSyncState()
}

package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.AnnouncementSeverity
import com.example.data.model.AppConfig
import com.example.data.model.IsoCategory
import com.example.data.model.OsVendor
import com.example.data.model.SubscriptionPlan
import com.example.data.model.ToolkitCategory
import com.example.data.model.ToolkitItem
import com.example.data.model.WindowsIso
import com.example.data.util.AppUpdateChecker
import com.example.data.util.DownloadHelper

private const val LIST_DELIM = "|||"

@Entity(tableName = "admin_config")
data class AdminConfigEntity(
    @PrimaryKey val key: String = "global",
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
    val pinEnabled: Boolean = false,
    val pinCode: String = "1234",
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    fun toAppConfig(): AppConfig = AppConfig(
        id = key,
        appTitle = appTitle,
        heroBadge = heroBadge,
        heroTitle = heroTitle,
        heroSubtitle = heroSubtitle,
        announcementEnabled = announcementEnabled,
        announcementTitle = announcementTitle,
        announcementMessage = announcementMessage,
        announcementSeverity = announcementSeverity,
        maintenanceMode = maintenanceMode,
        maintenanceMessage = maintenanceMessage,
        unlockAllProFree = unlockAllProFree,
        proStarterLabel = proStarterLabel,
        proStarterPrice = proStarterPrice,
        proStarterPriceInr = proStarterPriceInr,
        proMonthlyLabel = proMonthlyLabel,
        proMonthlyPrice = proMonthlyPrice,
        proMonthlyPriceInr = proMonthlyPriceInr,
        proAnnualLabel = proAnnualLabel,
        proAnnualPrice = proAnnualPrice,
        proAnnualPriceInr = proAnnualPriceInr,
        proLifetimeLabel = proLifetimeLabel,
        proLifetimePrice = proLifetimePrice,
        proLifetimePriceInr = proLifetimePriceInr,
        adminContactEmail = adminContactEmail,
        websiteUrl = websiteUrl,
        remoteMinVersion = remoteMinVersion,
        remoteLatestVersion = remoteLatestVersion,
        remoteUpdateTitle = remoteUpdateTitle,
        remoteUpdateNotes = remoteUpdateNotes,
        remoteUpdateUrl = remoteUpdateUrl,
        forceUpdateWarning = forceUpdateWarning
    )

    companion object {
        fun fromAppConfig(
            config: AppConfig,
            pinEnabled: Boolean = false,
            pinCode: String = "1234"
        ): AdminConfigEntity = AdminConfigEntity(
            key = "global",
            appTitle = config.appTitle,
            heroBadge = config.heroBadge,
            heroTitle = config.heroTitle,
            heroSubtitle = config.heroSubtitle,
            announcementEnabled = config.announcementEnabled,
            announcementTitle = config.announcementTitle,
            announcementMessage = config.announcementMessage,
            announcementSeverity = config.announcementSeverity,
            maintenanceMode = config.maintenanceMode,
            maintenanceMessage = config.maintenanceMessage,
            unlockAllProFree = config.unlockAllProFree,
            proStarterLabel = config.proStarterLabel,
            proStarterPrice = config.proStarterPrice,
            proStarterPriceInr = config.proStarterPriceInr,
            proMonthlyLabel = config.proMonthlyLabel,
            proMonthlyPrice = config.proMonthlyPrice,
            proMonthlyPriceInr = config.proMonthlyPriceInr,
            proAnnualLabel = config.proAnnualLabel,
            proAnnualPrice = config.proAnnualPrice,
            proAnnualPriceInr = config.proAnnualPriceInr,
            proLifetimeLabel = config.proLifetimeLabel,
            proLifetimePrice = config.proLifetimePrice,
            proLifetimePriceInr = config.proLifetimePriceInr,
            adminContactEmail = config.adminContactEmail,
            websiteUrl = config.websiteUrl,
            remoteMinVersion = config.remoteMinVersion,
            remoteLatestVersion = config.remoteLatestVersion,
            remoteUpdateTitle = config.remoteUpdateTitle,
            remoteUpdateNotes = config.remoteUpdateNotes,
            remoteUpdateUrl = config.remoteUpdateUrl,
            forceUpdateWarning = config.forceUpdateWarning,
            pinEnabled = pinEnabled,
            pinCode = pinCode,
            updatedAtMs = System.currentTimeMillis()
        )
    }
}

@Entity(tableName = "admin_iso_overrides")
data class AdminIsoOverrideEntity(
    @PrimaryKey val id: String,
    val title: String,
    val versionTag: String,
    val buildNumber: String,
    val category: String,
    val releaseDate: String,
    val estimatedSize: String,
    val architecturesJoined: String,
    val editionsJoined: String,
    val officialPortalUrl: String,
    val directDownloadUrlTemplate: String,
    val officialSha256: String,
    val featuresJoined: String,
    val requirementsJoined: String,
    val recommended: Boolean,
    val downloadCountBadge: String,
    val officialCdnNotice: String,
    val osVendor: String,
    val requiresProSubscription: Boolean,
    val published: Boolean = true,
    val isCustom: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis()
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
            supportedArchitectures = decodeList(architecturesJoined).ifEmpty { listOf("x64 (64-bit)") },
            editions = decodeList(editionsJoined).ifEmpty { listOf("Official Edition") },
            officialPortalUrl = officialPortalUrl,
            directDownloadUrlTemplate = directDownloadUrlTemplate,
            officialSha256 = officialSha256,
            features = decodeList(featuresJoined),
            systemRequirements = decodeList(requirementsJoined),
            isRecommended = recommended,
            downloadCountBadge = downloadCountBadge,
            officialCdnNotice = officialCdnNotice,
            osVendor = vendor,
            requiresProSubscription = requiresProSubscription
        )
    }

    companion object {
        fun fromWindowsIso(
            iso: WindowsIso,
            published: Boolean = true,
            isCustom: Boolean = false
        ): AdminIsoOverrideEntity = AdminIsoOverrideEntity(
            id = iso.id,
            title = iso.title,
            versionTag = iso.versionTag,
            buildNumber = iso.buildNumber,
            category = iso.category.name,
            releaseDate = iso.releaseDate,
            estimatedSize = iso.estimatedSize,
            architecturesJoined = iso.supportedArchitectures.joinToString(LIST_DELIM),
            editionsJoined = iso.editions.joinToString(LIST_DELIM),
            officialPortalUrl = iso.officialPortalUrl,
            directDownloadUrlTemplate = iso.directDownloadUrlTemplate,
            officialSha256 = iso.officialSha256,
            featuresJoined = iso.features.joinToString(LIST_DELIM),
            requirementsJoined = iso.systemRequirements.joinToString(LIST_DELIM),
            recommended = iso.isRecommended,
            downloadCountBadge = iso.downloadCountBadge,
            officialCdnNotice = iso.officialCdnNotice,
            osVendor = iso.osVendor.name,
            requiresProSubscription = iso.requiresProSubscription,
            published = published,
            isCustom = isCustom
        )

        private fun decodeList(joined: String): List<String> =
            joined.split(LIST_DELIM).map { it.trim() }.filter { it.isNotEmpty() }
    }
}

@Entity(tableName = "admin_tool_overrides")
data class AdminToolOverrideEntity(
    @PrimaryKey val id: String,
    val name: String,
    val vendor: String,
    val version: String,
    val sizeLabel: String,
    val platform: String,
    val category: String,
    val summary: String,
    val fileExtension: String,
    val directDownloadUrl: String,
    val officialPortalUrl: String,
    val recommended: Boolean,
    val published: Boolean = true,
    val isCustom: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis()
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

    companion object {
        fun fromToolkitItem(
            tool: ToolkitItem,
            published: Boolean = true,
            isCustom: Boolean = false
        ): AdminToolOverrideEntity = AdminToolOverrideEntity(
            id = tool.id,
            name = tool.name,
            vendor = tool.vendor,
            version = tool.version,
            sizeLabel = tool.sizeLabel,
            platform = tool.platform,
            category = tool.category.name,
            summary = tool.summary,
            fileExtension = tool.fileExtension,
            directDownloadUrl = tool.directDownloadUrl,
            officialPortalUrl = tool.officialPortalUrl,
            recommended = tool.isRecommended,
            published = published,
            isCustom = isCustom
        )
    }
}

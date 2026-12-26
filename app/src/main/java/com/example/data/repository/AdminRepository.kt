package com.example.data.repository

import com.example.data.local.AdminConfigEntity
import com.example.data.local.AdminIsoOverrideEntity
import com.example.data.local.AdminToolOverrideEntity
import com.example.data.local.SupportTicketEntity
import com.example.data.local.WinIsoDao
import com.example.data.model.AdminCloudSyncState
import com.example.data.model.AdminIsoDocument
import com.example.data.model.AdminManagedIso
import com.example.data.model.AdminManagedTool
import com.example.data.model.AdminSecuritySettings
import com.example.data.model.AdminToolDocument
import com.example.data.model.AnnouncementSeverity
import com.example.data.model.AppConfig
import com.example.data.model.SupportRequestDocument
import com.example.data.model.ToolkitItem
import com.example.data.model.WindowsIso
import com.example.data.util.OperationType
import com.example.data.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class AdminRepository(
    private val dao: WinIsoDao,
    private val firestore: FirebaseFirestore?
) {
    companion object {
        val BOOTSTRAP_ADMIN_EMAILS = setOf(
            "geetabari@gmail.com",
            "learnwithtechshourya@gmail.com"
        )

        private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")

        fun isBootstrapAdminEmail(email: String?): Boolean {
            val clean = email?.trim()?.lowercase() ?: return false
            return clean in BOOTSTRAP_ADMIN_EMAILS
        }

        fun sanitizeDocumentId(raw: String): String {
            val slug = raw.trim()
                .lowercase()
                .replace(Regex("[^a-z0-9_\\-]+"), "-")
                .trim('-')
                .take(100)
            return slug.ifBlank { "custom-${System.currentTimeMillis()}" }
        }
    }

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var cloudSyncJob: Job? = null
    private var activeUid: String? = null

    private val _cloudSyncState = MutableStateFlow<AdminCloudSyncState>(AdminCloudSyncState.LocalOnly)
    val cloudSyncState: StateFlow<AdminCloudSyncState> = _cloudSyncState.asStateFlow()

    private val _cloudSupportRequests = MutableStateFlow<List<SupportRequestDocument>>(emptyList())
    val cloudSupportRequests: StateFlow<List<SupportRequestDocument>> = _cloudSupportRequests.asStateFlow()

    val appConfigFlow: Flow<AppConfig> = dao.getAdminConfig().map { entity ->
        entity?.toAppConfig() ?: AppConfig()
    }

    val adminSecurityFlow: Flow<AdminSecuritySettings> = dao.getAdminConfig().map { entity ->
        AdminSecuritySettings(
            pinEnabled = entity?.pinEnabled ?: false,
            pinCode = entity?.pinCode?.ifBlank { "1234" } ?: "1234"
        )
    }

    val adminManagedIsosFlow: Flow<List<AdminManagedIso>> =
        dao.getAllAdminIsoOverrides().map { overrides ->
            val overrideMap = overrides.associateBy { it.id }
            val builtInIds = WindowsIsoCatalog.allIsos.map { it.id }.toSet()

            val mergedBuiltIns = WindowsIsoCatalog.allIsos.map { base ->
                val ov = overrideMap[base.id]
                if (ov != null) {
                    AdminManagedIso(
                        iso = ov.toWindowsIso(),
                        published = ov.published,
                        isOverridden = true,
                        isCustom = false
                    )
                } else {
                    AdminManagedIso(
                        iso = base,
                        published = true,
                        isOverridden = false,
                        isCustom = false
                    )
                }
            }

            val customItems = overrides
                .filter { it.id !in builtInIds }
                .map { ov ->
                    AdminManagedIso(
                        iso = ov.toWindowsIso(),
                        published = ov.published,
                        isOverridden = false,
                        isCustom = true
                    )
                }

            customItems + mergedBuiltIns
        }

    val effectiveIsosFlow: Flow<List<WindowsIso>> = adminManagedIsosFlow.map { list ->
        list.filter { it.published }.map { it.iso }
    }

    val adminManagedToolsFlow: Flow<List<AdminManagedTool>> =
        dao.getAllAdminToolOverrides().map { overrides ->
            val overrideMap = overrides.associateBy { it.id }
            val builtInIds = ToolkitCatalog.allTools.map { it.id }.toSet()

            val mergedBuiltIns = ToolkitCatalog.allTools.map { base ->
                val ov = overrideMap[base.id]
                if (ov != null) {
                    AdminManagedTool(
                        tool = ov.toToolkitItem(),
                        published = ov.published,
                        isOverridden = true,
                        isCustom = false
                    )
                } else {
                    AdminManagedTool(
                        tool = base,
                        published = true,
                        isOverridden = false,
                        isCustom = false
                    )
                }
            }

            val customItems = overrides
                .filter { it.id !in builtInIds }
                .map { ov ->
                    AdminManagedTool(
                        tool = ov.toToolkitItem(),
                        published = ov.published,
                        isOverridden = false,
                        isCustom = true
                    )
                }

            customItems + mergedBuiltIns
        }

    val effectiveToolsFlow: Flow<List<ToolkitItem>> = adminManagedToolsFlow.map { list ->
        list.filter { it.published }.map { it.tool }
    }

    private fun currentSignedInUser() = try {
        Firebase.auth.currentUser
    } catch (_: Exception) {
        null
    }

    private fun canWriteAsAdminInCloud(): Boolean {
        if (firestore == null) return false
        val user = currentSignedInUser() ?: return false
        return user.isEmailVerified && isBootstrapAdminEmail(user.email)
    }

    fun startCloudListeners() {
        val db = firestore
        if (db == null) {
            stopCloudListeners()
            return
        }
        val user = currentSignedInUser()
        val uid = user?.uid
        if (uid.isNullOrBlank()) {
            stopCloudListeners()
            return
        }
        val email = user.email.orEmpty()
        val isAdminUser = user.isEmailVerified && isBootstrapAdminEmail(email)

        if (activeUid == uid && cloudSyncJob?.isActive == true) {
            return
        }

        cloudSyncJob?.cancel()
        activeUid = uid
        _cloudSyncState.value = AdminCloudSyncState.Syncing

        cloudSyncJob = syncScope.launch {
            launch { observeRemoteAppConfig(db, uid, email, isAdminUser) }
            launch { observeRemoteIsos(db, uid, isAdminUser) }
            launch { observeRemoteTools(db, uid, isAdminUser) }
            launch { observeRemoteSupportRequests(db, uid, isAdminUser) }
        }
    }

    fun stopCloudListeners() {
        cloudSyncJob?.cancel()
        cloudSyncJob = null
        activeUid = null
        _cloudSupportRequests.value = emptyList()
        _cloudSyncState.value = AdminCloudSyncState.LocalOnly
    }

    private suspend fun observeRemoteAppConfig(
        db: FirebaseFirestore,
        uid: String,
        email: String,
        isAdminUser: Boolean
    ) {
        val path = "app_config/global"
        db.collection("app_config").document("global")
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        AppConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && currentSignedInUser()?.uid == uid) {
                    handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    _cloudSyncState.value = AdminCloudSyncState.Error(
                        exceptionToLog.localizedMessage ?: "Failed to sync app config"
                    )
                }
            }
            .collect { remoteConfig ->
                if (remoteConfig != null) {
                    val existingLocal = dao.getAdminConfigOnce()
                    dao.saveAdminConfig(
                        AdminConfigEntity.fromAppConfig(
                            config = remoteConfig,
                            pinEnabled = existingLocal?.pinEnabled ?: false,
                            pinCode = existingLocal?.pinCode ?: "1234"
                        )
                    )
                }
                _cloudSyncState.value = if (isAdminUser) {
                    AdminCloudSyncState.LiveAdmin(email)
                } else {
                    AdminCloudSyncState.LiveViewer(email.ifBlank { "Google Account" })
                }
            }
    }

    private suspend fun observeRemoteIsos(db: FirebaseFirestore, uid: String, isAdminUser: Boolean) {
        val path = "admin_isos"
        val query = if (isAdminUser) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("published", true)
        }
        query.snapshots()
            .map { snapshot ->
                val removedIds = snapshot.documentChanges
                    .filter { it.type == DocumentChange.Type.REMOVED }
                    .map { it.document.id }
                val docs = snapshot.toObjects(
                    AdminIsoDocument::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                docs to removedIds
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && currentSignedInUser()?.uid == uid) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
            }
            .collect { (docs, removedIds) ->
                removedIds.forEach { removedId ->
                    if (removedId.isNotBlank()) {
                        dao.deleteAdminIsoOverride(removedId)
                    }
                }
                val builtInIds = WindowsIsoCatalog.allIsos.map { it.id }.toSet()
                docs.forEach { doc ->
                    if (doc.id.isNotBlank()) {
                        dao.upsertAdminIsoOverride(
                            AdminIsoOverrideEntity.fromWindowsIso(
                                iso = doc.toWindowsIso(),
                                published = doc.published,
                                isCustom = doc.id !in builtInIds
                            )
                        )
                    }
                }
            }
    }

    private suspend fun observeRemoteTools(db: FirebaseFirestore, uid: String, isAdminUser: Boolean) {
        val path = "admin_tools"
        val query = if (isAdminUser) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("published", true)
        }
        query.snapshots()
            .map { snapshot ->
                val removedIds = snapshot.documentChanges
                    .filter { it.type == DocumentChange.Type.REMOVED }
                    .map { it.document.id }
                val docs = snapshot.toObjects(
                    AdminToolDocument::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                docs to removedIds
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && currentSignedInUser()?.uid == uid) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
            }
            .collect { (docs, removedIds) ->
                removedIds.forEach { removedId ->
                    if (removedId.isNotBlank()) {
                        dao.deleteAdminToolOverride(removedId)
                    }
                }
                val builtInIds = ToolkitCatalog.allTools.map { it.id }.toSet()
                docs.forEach { doc ->
                    if (doc.id.isNotBlank()) {
                        dao.upsertAdminToolOverride(
                            AdminToolOverrideEntity.fromToolkitItem(
                                tool = doc.toToolkitItem(),
                                published = doc.published,
                                isCustom = doc.id !in builtInIds
                            )
                        )
                    }
                }
            }
    }

    private suspend fun observeRemoteSupportRequests(db: FirebaseFirestore, uid: String, isAdminUser: Boolean) {
        val path = "support_requests"
        val query = if (isAdminUser) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("userId", uid)
        }
        query.snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    SupportRequestDocument::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && currentSignedInUser()?.uid == uid) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
            }
            .collect { requests ->
                _cloudSupportRequests.value = requests
            }
    }

    suspend fun saveAppConfig(config: AppConfig): Result<Unit> {
        val path = "app_config/global"
        return try {
            val clean = config.copy(
                appTitle = config.appTitle.trim().ifBlank { "WinISO Hub" }.take(80),
                heroBadge = config.heroBadge.trim().take(60),
                heroTitle = config.heroTitle.trim().ifBlank { "Windows & macOS ISOs" }.take(120),
                heroSubtitle = config.heroSubtitle.trim().take(300),
                announcementTitle = config.announcementTitle.trim().take(100),
                announcementMessage = config.announcementMessage.trim().take(400),
                announcementSeverity = AnnouncementSeverity.fromRaw(config.announcementSeverity).name,
                maintenanceMessage = config.maintenanceMessage.trim().take(400),
                proStarterLabel = config.proStarterLabel.trim().ifBlank { "Pro 1" }.take(40),
                proStarterPrice = config.proStarterPrice.trim().ifBlank { "₹99" }.take(20),
                proStarterPriceInr = config.proStarterPriceInr.coerceIn(0, 100000),
                proMonthlyLabel = config.proMonthlyLabel.trim().ifBlank { "Pro Monthly" }.take(40),
                proMonthlyPrice = config.proMonthlyPrice.trim().ifBlank { "₹199" }.take(20),
                proMonthlyPriceInr = config.proMonthlyPriceInr.coerceIn(0, 100000),
                proAnnualLabel = config.proAnnualLabel.trim().ifBlank { "Pro Annual" }.take(40),
                proAnnualPrice = config.proAnnualPrice.trim().ifBlank { "₹1,499" }.take(20),
                proAnnualPriceInr = config.proAnnualPriceInr.coerceIn(0, 100000),
                proLifetimeLabel = config.proLifetimeLabel.trim().ifBlank { "Pro Lifetime" }.take(40),
                proLifetimePrice = config.proLifetimePrice.trim().ifBlank { "₹3,499" }.take(20),
                proLifetimePriceInr = config.proLifetimePriceInr.coerceIn(0, 100000),
                adminContactEmail = config.adminContactEmail.trim().ifBlank { "learnwithtechshourya@gmail.com" }.take(120),
                websiteUrl = config.websiteUrl.trim().take(300),
                remoteMinVersion = config.remoteMinVersion.trim().take(40),
                remoteLatestVersion = config.remoteLatestVersion.trim().take(40),
                remoteUpdateTitle = config.remoteUpdateTitle.trim().take(120),
                remoteUpdateNotes = config.remoteUpdateNotes.trim().take(1000),
                remoteUpdateUrl = config.remoteUpdateUrl.trim().take(500)
            )

            val existingLocal = dao.getAdminConfigOnce()
            dao.saveAdminConfig(
                AdminConfigEntity.fromAppConfig(
                    config = clean,
                    pinEnabled = existingLocal?.pinEnabled ?: false,
                    pinCode = existingLocal?.pinCode ?: "1234"
                )
            )

            val db = firestore
            val user = currentSignedInUser()
            if (db != null && user != null && canWriteAsAdminInCloud()) {
                val docRef = db.collection("app_config").document("global")
                val existingSnap = docRef.get().await()
                val baseFields = mutableMapOf<String, Any>(
                    "appTitle" to clean.appTitle,
                    "heroBadge" to clean.heroBadge,
                    "heroTitle" to clean.heroTitle,
                    "heroSubtitle" to clean.heroSubtitle,
                    "announcementEnabled" to clean.announcementEnabled,
                    "announcementTitle" to clean.announcementTitle,
                    "announcementMessage" to clean.announcementMessage,
                    "announcementSeverity" to clean.announcementSeverity,
                    "maintenanceMode" to clean.maintenanceMode,
                    "maintenanceMessage" to clean.maintenanceMessage,
                    "unlockAllProFree" to clean.unlockAllProFree,
                    "proStarterLabel" to clean.proStarterLabel,
                    "proStarterPrice" to clean.proStarterPrice,
                    "proStarterPriceInr" to clean.proStarterPriceInr,
                    "proMonthlyLabel" to clean.proMonthlyLabel,
                    "proMonthlyPrice" to clean.proMonthlyPrice,
                    "proMonthlyPriceInr" to clean.proMonthlyPriceInr,
                    "proAnnualLabel" to clean.proAnnualLabel,
                    "proAnnualPrice" to clean.proAnnualPrice,
                    "proAnnualPriceInr" to clean.proAnnualPriceInr,
                    "proLifetimeLabel" to clean.proLifetimeLabel,
                    "proLifetimePrice" to clean.proLifetimePrice,
                    "proLifetimePriceInr" to clean.proLifetimePriceInr,
                    "adminContactEmail" to clean.adminContactEmail,
                    "websiteUrl" to clean.websiteUrl,
                    "remoteMinVersion" to clean.remoteMinVersion,
                    "remoteLatestVersion" to clean.remoteLatestVersion,
                    "remoteUpdateTitle" to clean.remoteUpdateTitle,
                    "remoteUpdateNotes" to clean.remoteUpdateNotes,
                    "remoteUpdateUrl" to clean.remoteUpdateUrl,
                    "forceUpdateWarning" to clean.forceUpdateWarning,
                    "updatedByUid" to user.uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (existingSnap.exists()) {
                    docRef.update(baseFields).await()
                } else {
                    baseFields["createdAt"] = FieldValue.serverTimestamp()
                    docRef.set(baseFields).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveIsoOverride(
        iso: WindowsIso,
        published: Boolean = true,
        isCustom: Boolean = false
    ): Result<Unit> {
        val safeId = if (VALID_ID_REGEX.matches(iso.id)) iso.id else sanitizeDocumentId(iso.id)
        val path = "admin_isos/$safeId"
        return try {
            val cleanIso = iso.copy(
                id = safeId,
                title = iso.title.trim().ifBlank { "Custom OS Image" }.take(120),
                versionTag = iso.versionTag.trim().ifBlank { "1.0" }.take(60),
                buildNumber = iso.buildNumber.trim().ifBlank { "Official Build" }.take(60),
                releaseDate = iso.releaseDate.trim().ifBlank { "Latest" }.take(40),
                estimatedSize = iso.estimatedSize.trim().ifBlank { "5.0 GB" }.take(40),
                supportedArchitectures = iso.supportedArchitectures.map { it.trim() }.filter { it.isNotEmpty() }.take(10)
                    .ifEmpty { listOf("x64 (64-bit)") },
                editions = iso.editions.map { it.trim() }.filter { it.isNotEmpty() }.take(15)
                    .ifEmpty { listOf("Official Edition") },
                officialPortalUrl = iso.officialPortalUrl.trim().ifBlank { "https://www.microsoft.com/software-download" }.take(500),
                directDownloadUrlTemplate = iso.directDownloadUrlTemplate.trim().ifBlank { iso.officialPortalUrl.trim().ifBlank { "https://www.microsoft.com/software-download" } }.take(500),
                officialSha256 = iso.officialSha256.trim().take(128),
                features = iso.features.map { it.trim() }.filter { it.isNotEmpty() }.take(15),
                systemRequirements = iso.systemRequirements.map { it.trim() }.filter { it.isNotEmpty() }.take(15),
                downloadCountBadge = iso.downloadCountBadge.trim().take(60),
                officialCdnNotice = iso.officialCdnNotice.trim().take(120)
            )

            dao.upsertAdminIsoOverride(
                AdminIsoOverrideEntity.fromWindowsIso(
                    iso = cleanIso,
                    published = published,
                    isCustom = isCustom
                )
            )

            val db = firestore
            val user = currentSignedInUser()
            if (db != null && user != null && canWriteAsAdminInCloud()) {
                val docRef = db.collection("admin_isos").document(safeId)
                val existingSnap = docRef.get().await()
                val fields = mutableMapOf<String, Any>(
                    "title" to cleanIso.title,
                    "versionTag" to cleanIso.versionTag,
                    "buildNumber" to cleanIso.buildNumber,
                    "category" to cleanIso.category.name,
                    "releaseDate" to cleanIso.releaseDate,
                    "estimatedSize" to cleanIso.estimatedSize,
                    "supportedArchitectures" to cleanIso.supportedArchitectures,
                    "editions" to cleanIso.editions,
                    "officialPortalUrl" to cleanIso.officialPortalUrl,
                    "directDownloadUrlTemplate" to cleanIso.directDownloadUrlTemplate,
                    "officialSha256" to cleanIso.officialSha256,
                    "features" to cleanIso.features,
                    "systemRequirements" to cleanIso.systemRequirements,
                    "recommended" to cleanIso.isRecommended,
                    "downloadCountBadge" to cleanIso.downloadCountBadge,
                    "officialCdnNotice" to cleanIso.officialCdnNotice,
                    "osVendor" to cleanIso.osVendor.name,
                    "requiresProSubscription" to cleanIso.requiresProSubscription,
                    "published" to published,
                    "updatedByUid" to user.uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (existingSnap.exists()) {
                    docRef.update(fields).await()
                } else {
                    fields["createdAt"] = FieldValue.serverTimestamp()
                    docRef.set(fields).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteOrResetIso(isoId: String): Result<Unit> {
        val path = "admin_isos/$isoId"
        return try {
            dao.deleteAdminIsoOverride(isoId)
            val db = firestore
            if (db != null && canWriteAsAdminInCloud() && VALID_ID_REGEX.matches(isoId)) {
                db.collection("admin_isos").document(isoId).delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveToolOverride(
        tool: ToolkitItem,
        published: Boolean = true,
        isCustom: Boolean = false
    ): Result<Unit> {
        val safeId = if (VALID_ID_REGEX.matches(tool.id)) tool.id else sanitizeDocumentId(tool.id)
        val path = "admin_tools/$safeId"
        return try {
            val cleanTool = tool.copy(
                id = safeId,
                name = tool.name.trim().ifBlank { "Custom Tool" }.take(100),
                vendor = tool.vendor.trim().ifBlank { "Official" }.take(80),
                version = tool.version.trim().ifBlank { "1.0" }.take(40),
                sizeLabel = tool.sizeLabel.trim().ifBlank { "5 MB" }.take(40),
                platform = tool.platform.trim().ifBlank { "Windows" }.take(60),
                summary = tool.summary.trim().ifBlank { "Official utility download." }.take(400),
                fileExtension = tool.fileExtension.trim().trimStart('.').ifBlank { "exe" }.take(16),
                directDownloadUrl = tool.directDownloadUrl.trim().ifBlank { tool.officialPortalUrl.trim().ifBlank { "https://github.com" } }.take(500),
                officialPortalUrl = tool.officialPortalUrl.trim().ifBlank { tool.directDownloadUrl.trim().ifBlank { "https://github.com" } }.take(500)
            )

            dao.upsertAdminToolOverride(
                AdminToolOverrideEntity.fromToolkitItem(
                    tool = cleanTool,
                    published = published,
                    isCustom = isCustom
                )
            )

            val db = firestore
            val user = currentSignedInUser()
            if (db != null && user != null && canWriteAsAdminInCloud()) {
                val docRef = db.collection("admin_tools").document(safeId)
                val existingSnap = docRef.get().await()
                val fields = mutableMapOf<String, Any>(
                    "name" to cleanTool.name,
                    "vendor" to cleanTool.vendor,
                    "version" to cleanTool.version,
                    "sizeLabel" to cleanTool.sizeLabel,
                    "platform" to cleanTool.platform,
                    "category" to cleanTool.category.name,
                    "summary" to cleanTool.summary,
                    "fileExtension" to cleanTool.fileExtension,
                    "directDownloadUrl" to cleanTool.directDownloadUrl,
                    "officialPortalUrl" to cleanTool.officialPortalUrl,
                    "recommended" to cleanTool.isRecommended,
                    "published" to published,
                    "updatedByUid" to user.uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (existingSnap.exists()) {
                    docRef.update(fields).await()
                } else {
                    fields["createdAt"] = FieldValue.serverTimestamp()
                    docRef.set(fields).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteOrResetTool(toolId: String): Result<Unit> {
        val path = "admin_tools/$toolId"
        return try {
            dao.deleteAdminToolOverride(toolId)
            val db = firestore
            if (db != null && canWriteAsAdminInCloud() && VALID_ID_REGEX.matches(toolId)) {
                db.collection("admin_tools").document(toolId).delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun submitSupportRequestToCloud(ticket: SupportTicketEntity): Result<String?> {
        val db = firestore ?: return Result.success(null)
        val user = currentSignedInUser() ?: return Result.success(null)
        val docId = sanitizeDocumentId("${user.uid.take(12)}-${ticket.referenceCode}")
        val path = "support_requests/$docId"
        return try {
            val payload = mapOf(
                "userId" to user.uid,
                "referenceCode" to ticket.referenceCode.take(32),
                "topic" to ticket.topic.ifBlank { "Other" }.take(60),
                "email" to ticket.email.ifBlank { "not-provided" }.take(120),
                "subject" to ticket.subject.ifBlank { "Support Request" }.take(200),
                "message" to ticket.message.ifBlank { "No message provided." }.take(2000),
                "diagnosticsSummary" to ticket.diagnosticsSummary.take(500),
                "status" to if (ticket.status in listOf("Sending...", "Submitted")) ticket.status else "Submitted",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("support_requests").document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSupportRequestStatus(
        referenceCode: String,
        cloudDocId: String?,
        newStatus: String,
        adminNote: String? = null
    ): Result<Unit> {
        val resolvedDocId = cloudDocId?.takeIf { VALID_ID_REGEX.matches(it) }
        val path = "support_requests/${resolvedDocId ?: referenceCode}"
        return try {
            dao.updateSupportTicketStatus(referenceCode, newStatus)
            val db = firestore
            val user = currentSignedInUser()
            if (db != null && user != null && resolvedDocId != null) {
                val updates = mutableMapOf<String, Any>(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (adminNote != null && canWriteAsAdminInCloud()) {
                    updates["adminNote"] = adminNote.trim().take(500)
                }
                db.collection("support_requests").document(resolvedDocId).update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAdminSecurity(pinEnabled: Boolean, pinCode: String): Result<Unit> {
        return try {
            val cleanPin = pinCode.filter { it.isDigit() }.take(8).ifBlank { "1234" }
            val existing = dao.getAdminConfigOnce() ?: AdminConfigEntity()
            dao.saveAdminConfig(
                existing.copy(
                    pinEnabled = pinEnabled,
                    pinCode = cleanPin,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resetAllDefaults(): Result<Unit> {
        return try {
            val existingIsoIds = dao.getAllAdminIsoOverridesOnce().map { it.id }
            val existingToolIds = dao.getAllAdminToolOverridesOnce().map { it.id }

            dao.clearAdminConfig()
            dao.clearAllAdminIsoOverrides()
            dao.clearAllAdminToolOverrides()

            val db = firestore
            if (db != null && canWriteAsAdminInCloud()) {
                saveAppConfig(AppConfig())
                existingIsoIds.filter { VALID_ID_REGEX.matches(it) }.forEach { id ->
                    db.collection("admin_isos").document(id).delete().await()
                }
                existingToolIds.filter { VALID_ID_REGEX.matches(it) }.forEach { id ->
                    db.collection("admin_tools").document(id).delete().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "app_config/global")
            Result.failure(e)
        }
    }
}

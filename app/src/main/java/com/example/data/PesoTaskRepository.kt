package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

sealed interface AuthResult {
    data class UserSuccess(val user: UserEntity) : AuthResult
    data object AdminSuccess : AuthResult
    data class Error(val message: String) : AuthResult
}

class PesoTaskRepository(private val dao: PesoTaskDao) {

    companion object {
        const val REFERRAL_MILESTONE_CENTAVOS = 400L // 4₱ after 2 tasks
        const val REFERRAL_COMMISSION_PERCENT = 15L // 15% lifetime commission
    }

    suspend fun ensureSeeded() {
        if (dao.getPaymentConfigOnce() == null) {
            dao.upsertPaymentConfig(
                PaymentConfigEntity(
                    id = 1,
                    paymentName = "GCash",
                    tier1Centavos = 10_000L, // 100₱
                    tier2Centavos = 15_000L, // 150₱
                    tier3Centavos = 30_000L  // 300₱
                )
            )
        }
    }

    fun observePaymentConfig(): Flow<PaymentConfigEntity> =
        dao.observePaymentConfig().map { it ?: PaymentConfigEntity() }

    fun observeActiveOfferTasks(): Flow<List<OfferTaskEntity>> = dao.observeActiveOfferTasks()

    fun observeAllOfferTasks(): Flow<List<OfferTaskEntity>> = dao.observeAllOfferTasks()

    fun observeUser(userId: Long): Flow<UserEntity?> = dao.observeUserById(userId)

    fun observeUserTasks(userId: Long): Flow<List<UserTaskEntity>> = dao.observeUserTasks(userId)

    fun observeAllUserTasks(): Flow<List<UserTaskEntity>> = dao.observeAllUserTasks()

    fun observeReferrals(userId: Long): Flow<List<ReferralRecordEntity>> =
        dao.observeReferralsForUser(userId)

    fun observeActiveAnnouncements(): Flow<List<AnnouncementEntity>> =
        dao.observeActiveAnnouncements()

    fun observeAllAnnouncements(): Flow<List<AnnouncementEntity>> =
        dao.observeAllAnnouncements()

    fun observeAllRewardCodes(): Flow<List<RewardCodeEntity>> =
        dao.observeAllRewardCodes()

    fun observeWithdrawals(userId: Long): Flow<List<WithdrawalEntity>> =
        dao.observeWithdrawalsForUser(userId)

    fun observeAllWithdrawals(): Flow<List<WithdrawalEntity>> = dao.observeAllWithdrawals()

    fun observeAllUsers(): Flow<List<UserEntity>> = dao.observeAllUsers()

    suspend fun login(
        name: String,
        password: String,
        ipAddress: String? = null
    ): AuthResult {
        ensureSeeded()
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            return AuthResult.Error("Please enter your name or username.")
        }
        if (password.isEmpty()) {
            return AuthResult.Error("Please enter your password.")
        }

        if (SecurityUtil.isAdminCredentials(trimmedName, password)) {
            return AuthResult.AdminSuccess
        }
        if (SecurityUtil.isReservedAdminName(trimmedName)) {
            return AuthResult.Error("Invalid administrator password.")
        }

        val user = dao.getUserByNormalizedName(trimmedName.lowercase())
            ?: return AuthResult.Error("No account found for \"$trimmedName\". Switch to Register to create one.")

        if (user.status == AccountStatus.BANNED) {
            return AuthResult.Error("This account has been banned by administration.")
        }

        return if (SecurityUtil.verifyPassword(password, user.salt, user.passwordHash)) {
            val currentIp = ipAddress?.takeIf { it.isNotBlank() }
                ?: withContext(Dispatchers.IO) { SecurityUtil.getDeviceIpAddress() }
            val updatedEncrypted = user.encryptedPassword.ifBlank {
                SecurityUtil.encryptForAdminVault(password)
            }
            val updatedUser = user.copy(
                registrationIp = user.registrationIp.ifBlank { currentIp },
                lastLoginIp = currentIp,
                encryptedPassword = updatedEncrypted
            )
            dao.updateUser(updatedUser)
            AuthResult.UserSuccess(updatedUser)
        } else {
            AuthResult.Error("Incorrect password. Tap the eye icon to verify your password.")
        }
    }

    suspend fun register(
        name: String,
        password: String,
        confirmPassword: String,
        referralCodeInput: String,
        ipAddress: String? = null
    ): AuthResult {
        ensureSeeded()
        val trimmedName = name.trim()
        if (trimmedName.length < 3) {
            return AuthResult.Error("Name must be at least 3 characters.")
        }
        if (SecurityUtil.isReservedAdminName(trimmedName)) {
            return AuthResult.Error("That name is reserved for administration.")
        }
        if (password.length < 4) {
            return AuthResult.Error("Password must be at least 4 characters.")
        }
        if (password != confirmPassword) {
            return AuthResult.Error("Passwords do not match.")
        }

        val normalized = trimmedName.lowercase()
        if (dao.getUserByNormalizedName(normalized) != null) {
            return AuthResult.Error("An account with that name already exists. Please log in.")
        }

        val cleanedReferral = referralCodeInput.trim()
        if (cleanedReferral.isNotEmpty()) {
            val referrer = dao.getUserByReferralCode(cleanedReferral)
            if (referrer == null || referrer.status == AccountStatus.BANNED) {
                return AuthResult.Error("Referral code \"$cleanedReferral\" is invalid or unavailable.")
            }
        }

        var generatedCode = SecurityUtil.generateReferralCode()
        while (dao.getUserByReferralCode(generatedCode) != null) {
            generatedCode = SecurityUtil.generateReferralCode()
        }

        val currentIp = ipAddress?.takeIf { it.isNotBlank() }
            ?: withContext(Dispatchers.IO) { SecurityUtil.getDeviceIpAddress() }
        val salt = SecurityUtil.generateSalt()
        val hash = SecurityUtil.hashPassword(password, salt)
        val encrypted = SecurityUtil.encryptForAdminVault(password)
        val newUserId = dao.insertUser(
            UserEntity(
                username = trimmedName,
                usernameNormalized = normalized,
                passwordHash = hash,
                salt = salt,
                referralCode = generatedCode,
                registrationIp = currentIp,
                lastLoginIp = currentIp,
                encryptedPassword = encrypted
            )
        )

        if (cleanedReferral.isNotEmpty()) {
            dao.linkReferralOnRegisterAtomic(newUserId, cleanedReferral)
        }

        val createdUser = dao.getUserById(newUserId)
            ?: return AuthResult.Error("Unable to load newly created account.")
        return AuthResult.UserSuccess(createdUser)
    }

    fun decryptUserPassword(user: UserEntity): String {
        return SecurityUtil.decryptFromAdminVault(user.encryptedPassword)
            ?: "Unavailable (re-login required)"
    }

    /** Starts the offer task countdown and places it into Pending Task */
    suspend fun startOfferTask(userId: Long, offerTask: OfferTaskEntity): Result<UserTaskEntity> {
        val user = dao.getUserById(userId)
            ?: return Result.failure(IllegalStateException("Account not found."))
        if (user.status == AccountStatus.BANNED) {
            return Result.failure(IllegalStateException("Your account is banned."))
        }
        if (user.status == AccountStatus.FROZEN) {
            return Result.failure(IllegalStateException("Your account is frozen. Contact administration."))
        }

        val existing = dao.getUserTaskForOffer(userId, offerTask.id)
        if (existing != null) {
            return Result.success(existing)
        }

        val now = System.currentTimeMillis()
        val expiresAt = now + (offerTask.timerSeconds.coerceAtLeast(15) * 1000L)
        val newTask = UserTaskEntity(
            userId = userId,
            username = user.username,
            offerTaskId = offerTask.id,
            title = offerTask.title,
            description = offerTask.description,
            category = offerTask.category,
            rewardCentavos = offerTask.rewardCentavos,
            taskUrl = offerTask.taskUrl,
            logoPath = offerTask.logoPath,
            proofSamplePath = offerTask.proofSamplePath,
            status = TaskStatus.STARTED,
            startedAt = now,
            expiresAt = expiresAt
        )
        val id = dao.insertUserTask(newTask)
        return Result.success(newTask.copy(id = id))
    }

    /** Submits a real screenshot before timer expires, moving task to SUBMITTED in Pending Task */
    suspend fun submitTaskScreenshot(
        userId: Long,
        offerTask: OfferTaskEntity,
        screenshotPath: String
    ): Result<Unit> {
        if (screenshotPath.isBlank()) {
            return Result.failure(IllegalArgumentException("Please upload a real screenshot image first."))
        }
        val user = dao.getUserById(userId)
            ?: return Result.failure(IllegalStateException("Account not found."))
        if (user.status != AccountStatus.ACTIVE) {
            return Result.failure(IllegalStateException("Account is ${user.status.lowercase()} and cannot submit tasks."))
        }

        val now = System.currentTimeMillis()
        val existing = dao.getUserTaskForOffer(userId, offerTask.id)
        if (existing != null) {
            if (existing.status == TaskStatus.APPROVED || existing.status == TaskStatus.SUBMITTED) {
                return Result.failure(IllegalStateException("Screenshot already submitted for this task."))
            }
            if (existing.status == TaskStatus.EXPIRED || now >= existing.expiresAt) {
                dao.updateUserTask(existing.copy(status = TaskStatus.EXPIRED))
                return Result.failure(IllegalStateException("Task timer expired. Screenshot can no longer be submitted."))
            }
            dao.updateUserTask(
                existing.copy(
                    screenshotPath = screenshotPath,
                    status = TaskStatus.SUBMITTED,
                    submittedAt = now
                )
            )
            return Result.success(Unit)
        } else {
            val expiresAt = now + (offerTask.timerSeconds.coerceAtLeast(15) * 1000L)
            dao.insertUserTask(
                UserTaskEntity(
                    userId = userId,
                    username = user.username,
                    offerTaskId = offerTask.id,
                    title = offerTask.title,
                    description = offerTask.description,
                    category = offerTask.category,
                    rewardCentavos = offerTask.rewardCentavos,
                    taskUrl = offerTask.taskUrl,
                    logoPath = offerTask.logoPath,
                    proofSamplePath = offerTask.proofSamplePath,
                    screenshotPath = screenshotPath,
                    status = TaskStatus.SUBMITTED,
                    startedAt = now,
                    expiresAt = expiresAt,
                    submittedAt = now
                )
            )
            return Result.success(Unit)
        }
    }

    suspend fun markTaskExpiredIfNeeded(userTask: UserTaskEntity) {
        if (userTask.status == TaskStatus.STARTED && System.currentTimeMillis() >= userTask.expiresAt) {
            dao.updateUserTask(userTask.copy(status = TaskStatus.EXPIRED))
        }
    }

    suspend fun approveSubmittedTask(userTaskId: Long): Result<Unit> {
        val ok = dao.approveSubmittedTaskAtomic(
            userTaskId = userTaskId,
            milestoneBonusCentavos = REFERRAL_MILESTONE_CENTAVOS,
            commissionPercent = REFERRAL_COMMISSION_PERCENT
        )
        return if (ok) Result.success(Unit)
        else Result.failure(IllegalStateException("Task could not be approved."))
    }

    suspend fun rejectSubmittedTask(userTaskId: Long): Result<Unit> {
        val task = dao.getUserTaskById(userTaskId)
            ?: return Result.failure(IllegalStateException("Task not found."))
        if (task.status != TaskStatus.SUBMITTED) {
            return Result.failure(IllegalStateException("Only submitted tasks can be rejected."))
        }
        dao.updateUserTask(task.copy(status = TaskStatus.REJECTED, reviewedAt = System.currentTimeMillis()))
        return Result.success(Unit)
    }

    suspend fun claimRewardCode(userId: Long, rawCode: String): Result<RewardCodeEntity> {
        if (rawCode.trim().isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a reward code provided by administration."))
        }
        val user = dao.getUserById(userId)
            ?: return Result.failure(IllegalStateException("Account not found."))
        if (user.status != AccountStatus.ACTIVE) {
            return Result.failure(IllegalStateException("Your account is ${user.status.lowercase()} and cannot claim codes."))
        }
        val codeEntity = dao.getRewardCodeByNormalized(rawCode.trim().uppercase())
            ?: return Result.failure(IllegalArgumentException("Reward code not found."))
        if (!codeEntity.isActive || codeEntity.claimCount >= codeEntity.maxClaims) {
            return Result.failure(IllegalStateException("This reward code has expired or reached its claim limit."))
        }
        if (dao.getRewardClaim(codeEntity.id, userId) != null) {
            return Result.failure(IllegalStateException("You have already claimed this reward code."))
        }
        val claimed = dao.claimRewardCodeAtomic(userId, rawCode)
        return if (claimed != null) {
            Result.success(claimed)
        } else {
            Result.failure(IllegalStateException("Unable to claim reward code."))
        }
    }

    suspend fun requestWithdrawal(
        userId: Long,
        amountCentavos: Long,
        accountDetails: String
    ): Result<Unit> {
        val user = dao.getUserById(userId)
            ?: return Result.failure(IllegalStateException("User account not found."))
        if (user.status == AccountStatus.FROZEN) {
            return Result.failure(IllegalStateException("Your account is frozen. Withdrawals are disabled."))
        }
        if (user.status == AccountStatus.BANNED) {
            return Result.failure(IllegalStateException("Your account is banned."))
        }
        val config = dao.getPaymentConfigOnce() ?: PaymentConfigEntity()
        val allowedAmounts = listOf(config.tier1Centavos, config.tier2Centavos, config.tier3Centavos)
        if (amountCentavos !in allowedAmounts) {
            return Result.failure(IllegalArgumentException("Please select one of the available withdrawal amounts."))
        }
        if (accountDetails.trim().length < 4) {
            return Result.failure(IllegalArgumentException("Enter your ${config.paymentName} account number or details."))
        }
        if (user.balanceCentavos < amountCentavos) {
            return Result.failure(IllegalStateException("Insufficient balance for this withdrawal."))
        }

        val withdrawalId = dao.submitWithdrawalAtomic(
            userId = userId,
            paymentName = config.paymentName,
            accountDetails = accountDetails,
            amountCentavos = amountCentavos
        )
        return if (withdrawalId != null) Result.success(Unit)
        else Result.failure(IllegalStateException("Unable to submit withdrawal request."))
    }

    // Admin actions
    suspend fun updatePaymentSettings(
        paymentName: String,
        tier1Pesos: Long,
        tier2Pesos: Long,
        tier3Pesos: Long
    ): Result<Unit> {
        val cleanName = paymentName.trim()
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Payment name cannot be empty."))
        }
        if (tier1Pesos <= 0L || tier2Pesos <= 0L || tier3Pesos <= 0L) {
            return Result.failure(IllegalArgumentException("All withdrawal amounts must be greater than 0₱."))
        }
        dao.upsertPaymentConfig(
            PaymentConfigEntity(
                id = 1,
                paymentName = cleanName,
                tier1Centavos = tier1Pesos * 100L,
                tier2Centavos = tier2Pesos * 100L,
                tier3Centavos = tier3Pesos * 100L,
                updatedAt = System.currentTimeMillis()
            )
        )
        return Result.success(Unit)
    }

    suspend fun addOfferTask(
        title: String,
        description: String,
        category: String,
        rewardPesos: Long,
        timerSeconds: Int,
        taskUrl: String,
        logoPath: String?,
        proofSamplePath: String?
    ): Result<Unit> {
        if (title.trim().length < 3) {
            return Result.failure(IllegalArgumentException("Task name must be at least 3 characters."))
        }
        if (rewardPesos <= 0L) {
            return Result.failure(IllegalArgumentException("Reward must be at least 1₱."))
        }
        if (timerSeconds < 15) {
            return Result.failure(IllegalArgumentException("Timer must be at least 15 seconds."))
        }
        dao.insertOfferTask(
            OfferTaskEntity(
                title = title.trim(),
                description = description.trim().ifEmpty { "Follow the link, complete the offer, and submit your screenshot before the timer ends." },
                category = category.trim().ifEmpty { "Offer" },
                rewardCentavos = rewardPesos * 100L,
                timerSeconds = timerSeconds,
                taskUrl = SecurityUtil.normalizeUrl(taskUrl),
                logoPath = logoPath,
                proofSamplePath = proofSamplePath,
                isActive = true
            )
        )
        return Result.success(Unit)
    }

    suspend fun toggleOfferTaskActive(task: OfferTaskEntity) {
        dao.updateOfferTask(task.copy(isActive = !task.isActive))
    }

    suspend fun addAnnouncement(
        title: String,
        subtitle: String,
        imagePath: String?,
        linkUrl: String
    ): Result<Unit> {
        if (title.trim().length < 3) {
            return Result.failure(IllegalArgumentException("Announcement title must be at least 3 characters."))
        }
        dao.insertAnnouncement(
            AnnouncementEntity(
                title = title.trim(),
                subtitle = subtitle.trim().ifEmpty { "Tap announcement to open link" },
                imagePath = imagePath,
                linkUrl = SecurityUtil.normalizeUrl(linkUrl),
                isActive = true
            )
        )
        return Result.success(Unit)
    }

    suspend fun deleteAnnouncement(id: Long) {
        dao.deleteAnnouncementById(id)
    }

    suspend fun createRewardCode(
        code: String,
        rewardPesos: Long,
        maxClaims: Int
    ): Result<Unit> {
        val cleanCode = code.trim().uppercase()
        if (cleanCode.length < 3) {
            return Result.failure(IllegalArgumentException("Reward code must be at least 3 characters."))
        }
        if (rewardPesos <= 0L) {
            return Result.failure(IllegalArgumentException("Reward amount must be at least 1₱."))
        }
        if (dao.getRewardCodeByNormalized(cleanCode) != null) {
            return Result.failure(IllegalArgumentException("Reward code \"$cleanCode\" already exists."))
        }
        dao.insertRewardCode(
            RewardCodeEntity(
                code = cleanCode,
                codeNormalized = cleanCode,
                rewardCentavos = rewardPesos * 100L,
                maxClaims = maxClaims.coerceIn(1, 10_000),
                isActive = true
            )
        )
        return Result.success(Unit)
    }

    suspend fun toggleUserFrozen(user: UserEntity): Result<String> {
        if (user.status == AccountStatus.BANNED) {
            return Result.failure(IllegalStateException("Unban this user before changing freeze status."))
        }
        val nextStatus = if (user.status == AccountStatus.FROZEN) AccountStatus.ACTIVE else AccountStatus.FROZEN
        dao.updateUser(user.copy(status = nextStatus))
        return Result.success(nextStatus)
    }

    suspend fun banUser(userId: Long): Result<Long> {
        val deducted = dao.banUserAndRevertReferralAtomic(userId)
        return Result.success(deducted)
    }

    suspend fun unbanUser(userId: Long): Result<Unit> {
        val user = dao.getUserById(userId)
            ?: return Result.failure(IllegalStateException("User not found."))
        dao.updateUser(user.copy(status = AccountStatus.ACTIVE))
        return Result.success(Unit)
    }

    suspend fun adjustUserFunds(userId: Long, deltaPesos: Long): Result<Unit> {
        if (deltaPesos == 0L) {
            return Result.failure(IllegalArgumentException("Enter a non-zero Peso amount."))
        }
        val ok = dao.adjustUserFundsAtomic(userId, deltaPesos * 100L)
        return if (ok) Result.success(Unit)
        else Result.failure(IllegalStateException("Member not found."))
    }

    suspend fun resolveWithdrawal(withdrawalId: Long, approve: Boolean): Result<Unit> {
        val status = if (approve) WithdrawalStatus.PAID else WithdrawalStatus.REJECTED
        val ok = dao.resolveWithdrawalAtomic(withdrawalId, status)
        return if (ok) Result.success(Unit)
        else Result.failure(IllegalStateException("Withdrawal already processed."))
    }
}

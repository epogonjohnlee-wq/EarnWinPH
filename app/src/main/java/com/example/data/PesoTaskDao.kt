package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PesoTaskDao {

    // Users
    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    fun observeUserById(userId: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun getUserById(userId: Long): UserEntity?

    @Query("SELECT * FROM users WHERE usernameNormalized = :normalized LIMIT 1")
    suspend fun getUserByNormalizedName(normalized: String): UserEntity?

    @Query("SELECT * FROM users WHERE UPPER(referralCode) = UPPER(:code) LIMIT 1")
    suspend fun getUserByReferralCode(code: String): UserEntity?

    @Query("SELECT * FROM users ORDER BY id ASC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Update
    suspend fun updateUser(user: UserEntity)

    // Offer Tasks
    @Query("SELECT * FROM offer_tasks WHERE isActive = 1 ORDER BY id DESC")
    fun observeActiveOfferTasks(): Flow<List<OfferTaskEntity>>

    @Query("SELECT * FROM offer_tasks ORDER BY id DESC")
    fun observeAllOfferTasks(): Flow<List<OfferTaskEntity>>

    @Query("SELECT COUNT(*) FROM offer_tasks")
    suspend fun getOfferTaskCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOfferTask(task: OfferTaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOfferTasks(tasks: List<OfferTaskEntity>)

    @Update
    suspend fun updateOfferTask(task: OfferTaskEntity)

    // User Tasks
    @Query("SELECT * FROM user_tasks WHERE userId = :userId ORDER BY startedAt DESC")
    fun observeUserTasks(userId: Long): Flow<List<UserTaskEntity>>

    @Query("SELECT * FROM user_tasks ORDER BY submittedAt DESC, startedAt DESC")
    fun observeAllUserTasks(): Flow<List<UserTaskEntity>>

    @Query("SELECT * FROM user_tasks WHERE userId = :userId AND offerTaskId = :offerTaskId LIMIT 1")
    suspend fun getUserTaskForOffer(userId: Long, offerTaskId: Long): UserTaskEntity?

    @Query("SELECT * FROM user_tasks WHERE id = :userTaskId LIMIT 1")
    suspend fun getUserTaskById(userTaskId: Long): UserTaskEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUserTask(userTask: UserTaskEntity): Long

    @Update
    suspend fun updateUserTask(userTask: UserTaskEntity)

    // Referrals
    @Query("SELECT * FROM referral_records WHERE referrerUserId = :userId ORDER BY createdAt DESC")
    fun observeReferralsForUser(userId: Long): Flow<List<ReferralRecordEntity>>

    @Query("SELECT * FROM referral_records WHERE referredUserId = :referredUserId LIMIT 1")
    suspend fun getReferralRecordByReferredUser(referredUserId: Long): ReferralRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReferralRecord(record: ReferralRecordEntity): Long

    @Update
    suspend fun updateReferralRecord(record: ReferralRecordEntity)

    @Query("DELETE FROM referral_records WHERE id = :recordId")
    suspend fun deleteReferralRecordById(recordId: Long)

    // Announcements
    @Query("SELECT * FROM announcements WHERE isActive = 1 ORDER BY createdAt DESC")
    fun observeActiveAnnouncements(): Flow<List<AnnouncementEntity>>

    @Query("SELECT * FROM announcements ORDER BY createdAt DESC")
    fun observeAllAnnouncements(): Flow<List<AnnouncementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnouncement(announcement: AnnouncementEntity): Long

    @Update
    suspend fun updateAnnouncement(announcement: AnnouncementEntity)

    @Query("DELETE FROM announcements WHERE id = :id")
    suspend fun deleteAnnouncementById(id: Long)

    // Reward Codes
    @Query("SELECT * FROM reward_codes ORDER BY createdAt DESC")
    fun observeAllRewardCodes(): Flow<List<RewardCodeEntity>>

    @Query("SELECT * FROM reward_codes WHERE codeNormalized = :normalized LIMIT 1")
    suspend fun getRewardCodeByNormalized(normalized: String): RewardCodeEntity?

    @Query("SELECT * FROM reward_claims WHERE rewardCodeId = :codeId AND userId = :userId LIMIT 1")
    suspend fun getRewardClaim(codeId: Long, userId: Long): RewardClaimEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRewardCode(rewardCode: RewardCodeEntity): Long

    @Update
    suspend fun updateRewardCode(rewardCode: RewardCodeEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRewardClaim(claim: RewardClaimEntity): Long

    // Payment Config
    @Query("SELECT * FROM payment_config WHERE id = 1 LIMIT 1")
    fun observePaymentConfig(): Flow<PaymentConfigEntity?>

    @Query("SELECT * FROM payment_config WHERE id = 1 LIMIT 1")
    suspend fun getPaymentConfigOnce(): PaymentConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPaymentConfig(config: PaymentConfigEntity)

    // Withdrawals
    @Query("SELECT * FROM withdrawals WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeWithdrawalsForUser(userId: Long): Flow<List<WithdrawalEntity>>

    @Query("SELECT * FROM withdrawals ORDER BY createdAt DESC")
    fun observeAllWithdrawals(): Flow<List<WithdrawalEntity>>

    @Query("SELECT * FROM withdrawals WHERE id = :withdrawalId LIMIT 1")
    suspend fun getWithdrawalById(withdrawalId: Long): WithdrawalEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWithdrawal(withdrawal: WithdrawalEntity): Long

    @Update
    suspend fun updateWithdrawal(withdrawal: WithdrawalEntity)

    // Atomic transactions
    @Transaction
    suspend fun approveSubmittedTaskAtomic(
        userTaskId: Long,
        milestoneBonusCentavos: Long = 400L, // 4₱
        commissionPercent: Long = 15L
    ): Boolean {
        val task = getUserTaskById(userTaskId) ?: return false
        if (task.status != TaskStatus.SUBMITTED && task.status != TaskStatus.STARTED) return false

        val user = getUserById(task.userId) ?: return false
        if (user.status == AccountStatus.BANNED) return false

        updateUserTask(
            task.copy(
                status = TaskStatus.APPROVED,
                reviewedAt = System.currentTimeMillis()
            )
        )

        updateUser(
            user.copy(
                balanceCentavos = user.balanceCentavos + task.rewardCentavos,
                totalEarnedCentavos = user.totalEarnedCentavos + task.rewardCentavos
            )
        )

        // Update referral progress and credit 4₱ milestone + 15% lifetime commission once 2 tasks completed
        val refRecord = getReferralRecordByReferredUser(user.id)
        if (refRecord != null) {
            val referrer = getUserById(refRecord.referrerUserId)
            val newTaskCount = refRecord.completedTaskCount + 1
            val newReferredEarned = refRecord.referredEarnedCentavos + task.rewardCentavos

            var bonusToCredit = 0L
            var commissionToCredit = 0L
            var newMilestonePaid = refRecord.milestonePaid
            var newMilestoneBonus = refRecord.milestoneBonusCentavos
            var newCommissionTotal = refRecord.commissionEarnedCentavos

            if (referrer != null && referrer.status != AccountStatus.BANNED) {
                if (!refRecord.milestonePaid && newTaskCount >= 2) {
                    bonusToCredit = milestoneBonusCentavos
                    commissionToCredit = (newReferredEarned * commissionPercent) / 100L
                    newMilestonePaid = true
                    newMilestoneBonus += bonusToCredit
                    newCommissionTotal += commissionToCredit
                } else if (refRecord.milestonePaid) {
                    commissionToCredit = (task.rewardCentavos * commissionPercent) / 100L
                    newCommissionTotal += commissionToCredit
                }

                val totalCredit = bonusToCredit + commissionToCredit
                if (totalCredit > 0L) {
                    updateUser(
                        referrer.copy(
                            balanceCentavos = referrer.balanceCentavos + totalCredit,
                            totalEarnedCentavos = referrer.totalEarnedCentavos + totalCredit
                        )
                    )
                }
            }

            updateReferralRecord(
                refRecord.copy(
                    completedTaskCount = newTaskCount,
                    referredEarnedCentavos = newReferredEarned,
                    milestoneBonusCentavos = newMilestoneBonus,
                    commissionEarnedCentavos = newCommissionTotal,
                    milestonePaid = newMilestonePaid
                )
            )
        }
        return true
    }

    @Transaction
    suspend fun banUserAndRevertReferralAtomic(userId: Long): Long {
        val user = getUserById(userId) ?: return 0L
        var deductedFromReferrer = 0L

        val refRecord = getReferralRecordByReferredUser(userId)
        if (refRecord != null) {
            val totalReward = refRecord.milestoneBonusCentavos + refRecord.commissionEarnedCentavos
            val referrer = getUserById(refRecord.referrerUserId)
            if (referrer != null && totalReward > 0L) {
                deductedFromReferrer = totalReward
                updateUser(
                    referrer.copy(
                        balanceCentavos = (referrer.balanceCentavos - totalReward).coerceAtLeast(0L),
                        totalEarnedCentavos = (referrer.totalEarnedCentavos - totalReward).coerceAtLeast(0L)
                    )
                )
            }
            deleteReferralRecordById(refRecord.id)
        }

        updateUser(
            user.copy(
                status = AccountStatus.BANNED,
                referredByCode = null
            )
        )
        return deductedFromReferrer
    }

    @Transaction
    suspend fun linkReferralOnRegisterAtomic(userId: Long, referralCode: String): Boolean {
        val user = getUserById(userId) ?: return false
        if (!user.referredByCode.isNullOrBlank()) return false
        val referrer = getUserByReferralCode(referralCode.trim()) ?: return false
        if (referrer.id == user.id || referrer.status == AccountStatus.BANNED) return false

        updateUser(user.copy(referredByCode = referrer.referralCode))
        insertReferralRecord(
            ReferralRecordEntity(
                referrerUserId = referrer.id,
                referredUserId = user.id,
                referredUsername = user.username
            )
        )
        return true
    }

    @Transaction
    suspend fun claimRewardCodeAtomic(userId: Long, rawCode: String): RewardCodeEntity? {
        val normalized = rawCode.trim().uppercase()
        val codeEntity = getRewardCodeByNormalized(normalized) ?: return null
        if (!codeEntity.isActive || codeEntity.claimCount >= codeEntity.maxClaims) return null
        if (getRewardClaim(codeEntity.id, userId) != null) return null

        val user = getUserById(userId) ?: return null
        if (user.status != AccountStatus.ACTIVE) return null

        updateRewardCode(codeEntity.copy(claimCount = codeEntity.claimCount + 1))
        insertRewardClaim(
            RewardClaimEntity(
                rewardCodeId = codeEntity.id,
                userId = userId,
                code = codeEntity.code,
                amountCentavos = codeEntity.rewardCentavos
            )
        )
        updateUser(
            user.copy(
                balanceCentavos = user.balanceCentavos + codeEntity.rewardCentavos,
                totalEarnedCentavos = user.totalEarnedCentavos + codeEntity.rewardCentavos
            )
        )
        return codeEntity
    }

    @Transaction
    suspend fun adjustUserFundsAtomic(userId: Long, deltaCentavos: Long): Boolean {
        val user = getUserById(userId) ?: return false
        val newBalance = (user.balanceCentavos + deltaCentavos).coerceAtLeast(0L)
        val newEarned = if (deltaCentavos > 0L) {
            user.totalEarnedCentavos + deltaCentavos
        } else {
            user.totalEarnedCentavos
        }
        updateUser(
            user.copy(
                balanceCentavos = newBalance,
                totalEarnedCentavos = newEarned
            )
        )
        return true
    }

    @Transaction
    suspend fun submitWithdrawalAtomic(
        userId: Long,
        paymentName: String,
        accountDetails: String,
        amountCentavos: Long
    ): Long? {
        if (amountCentavos <= 0L) return null
        val user = getUserById(userId) ?: return null
        if (user.status != AccountStatus.ACTIVE) return null
        if (user.balanceCentavos < amountCentavos) return null

        updateUser(
            user.copy(
                balanceCentavos = user.balanceCentavos - amountCentavos,
                totalWithdrawnCentavos = user.totalWithdrawnCentavos + amountCentavos
            )
        )
        return insertWithdrawal(
            WithdrawalEntity(
                userId = user.id,
                username = user.username,
                paymentName = paymentName,
                accountDetails = accountDetails.trim(),
                amountCentavos = amountCentavos,
                status = WithdrawalStatus.PENDING
            )
        )
    }

    @Transaction
    suspend fun resolveWithdrawalAtomic(withdrawalId: Long, targetStatus: String): Boolean {
        val withdrawal = getWithdrawalById(withdrawalId) ?: return false
        if (withdrawal.status != WithdrawalStatus.PENDING) return false

        if (targetStatus == WithdrawalStatus.REJECTED) {
            val user = getUserById(withdrawal.userId)
            if (user != null) {
                updateUser(
                    user.copy(
                        balanceCentavos = user.balanceCentavos + withdrawal.amountCentavos,
                        totalWithdrawnCentavos = (user.totalWithdrawnCentavos - withdrawal.amountCentavos)
                            .coerceAtLeast(0L)
                    )
                )
            }
        }
        updateWithdrawal(withdrawal.copy(status = targetStatus))
        return true
    }
}

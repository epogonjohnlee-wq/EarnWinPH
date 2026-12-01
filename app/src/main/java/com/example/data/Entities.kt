package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object AccountStatus {
    const val ACTIVE = "ACTIVE"
    const val FROZEN = "FROZEN"
    const val BANNED = "BANNED"
}

object TaskStatus {
    const val STARTED = "STARTED"
    const val SUBMITTED = "SUBMITTED"
    const val APPROVED = "APPROVED"
    const val REJECTED = "REJECTED"
    const val EXPIRED = "EXPIRED"
}

object WithdrawalStatus {
    const val PENDING = "PENDING"
    const val PAID = "PAID"
    const val REJECTED = "REJECTED"
}

@Entity(
    tableName = "users",
    indices = [
        Index(value = ["usernameNormalized"], unique = true),
        Index(value = ["referralCode"], unique = true)
    ]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val username: String,
    val usernameNormalized: String,
    val passwordHash: String,
    val salt: String,
    val referralCode: String,
    val referredByCode: String? = null,
    val status: String = AccountStatus.ACTIVE,
    val balanceCentavos: Long = 0L,
    val totalEarnedCentavos: Long = 0L,
    val totalWithdrawnCentavos: Long = 0L,
    val registrationIp: String = "",
    val lastLoginIp: String = "",
    val encryptedPassword: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "offer_tasks")
data class OfferTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val description: String,
    val category: String,
    val rewardCentavos: Long,
    val timerSeconds: Int = 180,
    val taskUrl: String = "",
    val logoPath: String? = null,
    val proofSamplePath: String? = null,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "user_tasks",
    indices = [Index(value = ["userId", "offerTaskId"])]
)
data class UserTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: Long,
    val username: String,
    val offerTaskId: Long,
    val title: String,
    val description: String,
    val category: String,
    val rewardCentavos: Long,
    val taskUrl: String,
    val logoPath: String? = null,
    val proofSamplePath: String? = null,
    val screenshotPath: String? = null,
    val status: String = TaskStatus.STARTED,
    val startedAt: Long = System.currentTimeMillis(),
    val expiresAt: Long = System.currentTimeMillis() + 180_000L,
    val submittedAt: Long? = null,
    val reviewedAt: Long? = null
)

@Entity(
    tableName = "referral_records",
    indices = [
        Index(value = ["referrerUserId"]),
        Index(value = ["referredUserId"], unique = true)
    ]
)
data class ReferralRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val referrerUserId: Long,
    val referredUserId: Long,
    val referredUsername: String,
    val completedTaskCount: Int = 0,
    val referredEarnedCentavos: Long = 0L,
    val milestoneBonusCentavos: Long = 0L,
    val commissionEarnedCentavos: Long = 0L,
    val milestonePaid: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "announcements")
data class AnnouncementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val subtitle: String,
    val imagePath: String? = null,
    val linkUrl: String,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "reward_codes",
    indices = [Index(value = ["codeNormalized"], unique = true)]
)
data class RewardCodeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val code: String,
    val codeNormalized: String,
    val rewardCentavos: Long,
    val maxClaims: Int = 50,
    val claimCount: Int = 0,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "reward_claims",
    indices = [Index(value = ["rewardCodeId", "userId"], unique = true)]
)
data class RewardClaimEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val rewardCodeId: Long,
    val userId: Long,
    val code: String,
    val amountCentavos: Long,
    val claimedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "payment_config")
data class PaymentConfigEntity(
    @PrimaryKey val id: Int = 1,
    val paymentName: String = "GCash",
    val tier1Centavos: Long = 10_000L,
    val tier2Centavos: Long = 15_000L,
    val tier3Centavos: Long = 30_000L,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "withdrawals",
    indices = [Index(value = ["userId"])]
)
data class WithdrawalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: Long,
    val username: String,
    val paymentName: String,
    val accountDetails: String,
    val amountCentavos: Long,
    val status: String = WithdrawalStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis()
)

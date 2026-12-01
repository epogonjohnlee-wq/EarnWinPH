package com.example

import com.example.data.AccountStatus
import com.example.data.AnnouncementEntity
import com.example.data.AuthResult
import com.example.data.OfferTaskEntity
import com.example.data.PaymentConfigEntity
import com.example.data.PesoTaskDao
import com.example.data.PesoTaskRepository
import com.example.data.ReferralRecordEntity
import com.example.data.RewardClaimEntity
import com.example.data.RewardCodeEntity
import com.example.data.SecurityUtil
import com.example.data.TaskStatus
import com.example.data.UserEntity
import com.example.data.UserTaskEntity
import com.example.data.WithdrawalEntity
import com.example.data.WithdrawalStatus
import com.example.ui.Formatters
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PesoTaskRepositoryTest {

    private lateinit var repository: PesoTaskRepository

    @Before
    fun setup() {
        repository = PesoTaskRepository(FakePesoTaskDao())
        runBlocking { repository.ensureSeeded() }
    }

    @Test
    fun `admin login succeeds only with Johnlee Epogon and AdminLee`() = runBlocking {
        assertTrue(repository.login("Johnlee Epogon", "AdminLee") is AuthResult.AdminSuccess)
        assertTrue(repository.login("Johnlee Epogon", "wrong") is AuthResult.Error)
    }

    @Test
    fun `referral code format matches AbC01765 style and uid formats as uid=0001`() {
        val code = SecurityUtil.generateReferralCode()
        assertTrue(code.matches(Regex("[A-Za-z]{3}\\d{5}")))
        assertEquals("uid=0001", Formatters.formatUid(1L))
    }

    @Test
    fun `referral 2 task milestone grants 4P plus 15 percent commission and ban reverts reward`() = runBlocking {
        val reg1 = repository.register("Maria Santos", "pass1234", "pass1234", "") as AuthResult.UserSuccess
        val referrer = reg1.user

        val reg2 = repository.register("Juan Cruz", "secret99", "secret99", referrer.referralCode) as AuthResult.UserSuccess
        val recruit = reg2.user

        // Publish two 50P tasks (total 100P)
        repository.addOfferTask("Task A", "Desc A", "Offer", 50L, 120, "https://a.com", null, null)
        repository.addOfferTask("Task B", "Desc B", "Offer", 50L, 120, "https://b.com", null, null)

        val offers = repository.observeActiveOfferTasks().first().take(2)
        offers.forEach { offer ->
            assertTrue(repository.startOfferTask(recruit.id, offer).isSuccess)
            assertTrue(repository.submitTaskScreenshot(recruit.id, offer, "/tmp/proof.jpg").isSuccess)
        }

        val recruitTasks = repository.observeUserTasks(recruit.id).first()
        assertEquals(2, recruitTasks.size)

        // Approve Task 1: referrer has 0 commission yet (needs 2 tasks)
        assertTrue(repository.approveSubmittedTask(recruitTasks[0].id).isSuccess)
        assertEquals(0L, repository.observeUser(referrer.id).first()!!.balanceCentavos)

        // Approve Task 2: recruit earned 100P total -> referrer receives 4P + 15% of 100P (15P) = 19P (1900 centavos)
        assertTrue(repository.approveSubmittedTask(recruitTasks[1].id).isSuccess)
        assertEquals(10_000L, repository.observeUser(recruit.id).first()!!.balanceCentavos)
        assertEquals(1_900L, repository.observeUser(referrer.id).first()!!.balanceCentavos)

        // Admin bans recruit -> removes referral record and deducts 19P back from referrer
        val banRes = repository.banUser(recruit.id)
        assertEquals(1_900L, banRes.getOrNull())
        assertEquals(0L, repository.observeUser(referrer.id).first()!!.balanceCentavos)
        assertTrue(repository.observeReferrals(referrer.id).first().isEmpty())
        assertTrue(repository.login("Juan Cruz", "secret99") is AuthResult.Error)

        // Unban restores login
        assertTrue(repository.unbanUser(recruit.id).isSuccess)
        assertTrue(repository.login("Juan Cruz", "secret99") is AuthResult.UserSuccess)
    }

    @Test
    fun `reward code freeze and send deduct funds work properly`() = runBlocking {
        val reg = repository.register("Ana Reyes", "pass1234", "pass1234", "") as AuthResult.UserSuccess
        val user = reg.user

        assertTrue(repository.createRewardCode("GIFT50", 50L, 10).isSuccess)
        assertTrue(repository.claimRewardCode(user.id, "GIFT50").isSuccess)
        assertEquals(5_000L, repository.observeUser(user.id).first()!!.balanceCentavos)

        // Cannot claim same code twice
        assertTrue(repository.claimRewardCode(user.id, "GIFT50").isFailure)

        // Send +100P, then withdraw 100P, then freeze blocks withdrawal
        assertTrue(repository.adjustUserFunds(user.id, 100L).isSuccess)
        assertEquals(15_000L, repository.observeUser(user.id).first()!!.balanceCentavos)

        assertTrue(repository.toggleUserFrozen(repository.observeUser(user.id).first()!!).isSuccess)
        assertEquals(AccountStatus.FROZEN, repository.observeUser(user.id).first()!!.status)
        assertTrue(repository.requestWithdrawal(user.id, 10_000L, "09171234567").isFailure)

        // Unfreeze allows 100P withdrawal
        assertTrue(repository.toggleUserFrozen(repository.observeUser(user.id).first()!!).isSuccess)
        assertTrue(repository.requestWithdrawal(user.id, 10_000L, "09171234567").isSuccess)
        assertEquals(5_000L, repository.observeUser(user.id).first()!!.balanceCentavos)
    }

    @Test
    fun `no example tasks or promotions are seeded on startup`() = runBlocking {
        assertTrue(repository.observeActiveOfferTasks().first().isEmpty())
    }

    @Test
    fun `expired pending task cannot accept screenshot submission`() = runBlocking {
        val reg = repository.register("Leo Garcia", "pass1234", "pass1234", "") as AuthResult.UserSuccess
        val user = reg.user
        repository.addOfferTask("Timed Task", "Desc", "Offer", 50L, 60, "https://test.local", null, null)
        val offer = repository.observeActiveOfferTasks().first().first()
        val started = repository.startOfferTask(user.id, offer).getOrThrow()

        // Force expire via FakeDao update
        val repoField = PesoTaskRepository::class.java.getDeclaredField("dao").apply { isAccessible = true }
        val dao = repoField.get(repository) as FakePesoTaskDao
        dao.updateUserTask(started.copy(expiresAt = System.currentTimeMillis() - 1_000L))

        val submitResult = repository.submitTaskScreenshot(user.id, offer, "/tmp/proof.jpg")
        assertTrue(submitResult.isFailure)
        assertEquals(TaskStatus.EXPIRED, repository.observeUserTasks(user.id).first().first().status)
    }

    @Test
    fun `user IP tracking detects same vs unique IP and admin can decrypt user password`() = runBlocking {
        val u1 = (repository.register("User One", "secret11", "secret11", "", ipAddress = "192.168.1.50") as AuthResult.UserSuccess).user
        val u2 = (repository.register("User Two", "secret22", "secret22", "", ipAddress = "192.168.1.50") as AuthResult.UserSuccess).user
        val u3 = (repository.register("User Three", "secret33", "secret33", "", ipAddress = "10.0.2.15") as AuthResult.UserSuccess).user

        assertEquals("192.168.1.50", u1.lastLoginIp)
        assertEquals("192.168.1.50", u2.lastLoginIp)
        assertEquals("10.0.2.15", u3.lastLoginIp)

        // Login updates lastLoginIp
        val u3Relogin = (repository.login("User Three", "secret33", ipAddress = "10.0.2.99") as AuthResult.UserSuccess).user
        assertEquals("10.0.2.99", u3Relogin.lastLoginIp)
        assertEquals("10.0.2.15", u3Relogin.registrationIp)

        // Admin decrypts stored user passwords while Room holds encrypted blob & salted hash
        assertTrue(u1.passwordHash != "secret11")
        assertTrue(u1.encryptedPassword.isNotBlank() && u1.encryptedPassword != "secret11")
        assertEquals("secret11", repository.decryptUserPassword(u1))
        assertEquals("secret22", repository.decryptUserPassword(u2))
        assertEquals("secret33", repository.decryptUserPassword(u3Relogin))
    }

    private class FakePesoTaskDao : PesoTaskDao {
        private val users = MutableStateFlow<List<UserEntity>>(emptyList())
        private val offerTasks = MutableStateFlow<List<OfferTaskEntity>>(emptyList())
        private val userTasks = MutableStateFlow<List<UserTaskEntity>>(emptyList())
        private val referrals = MutableStateFlow<List<ReferralRecordEntity>>(emptyList())
        private val announcements = MutableStateFlow<List<AnnouncementEntity>>(emptyList())
        private val rewardCodes = MutableStateFlow<List<RewardCodeEntity>>(emptyList())
        private val rewardClaims = MutableStateFlow<List<RewardClaimEntity>>(emptyList())
        private val paymentConfig = MutableStateFlow<PaymentConfigEntity?>(null)
        private val withdrawals = MutableStateFlow<List<WithdrawalEntity>>(emptyList())

        private var nextUserId = 1L
        private var nextOfferId = 1L
        private var nextUserTaskId = 1L
        private var nextReferralId = 1L
        private var nextAnnouncementId = 1L
        private var nextCodeId = 1L
        private var nextClaimId = 1L
        private var nextWithdrawalId = 1L

        override fun observeUserById(userId: Long): Flow<UserEntity?> =
            users.map { list -> list.firstOrNull { it.id == userId } }

        override suspend fun getUserById(userId: Long): UserEntity? =
            users.value.firstOrNull { it.id == userId }

        override suspend fun getUserByNormalizedName(normalized: String): UserEntity? =
            users.value.firstOrNull { it.usernameNormalized == normalized }

        override suspend fun getUserByReferralCode(code: String): UserEntity? =
            users.value.firstOrNull { it.referralCode.equals(code, ignoreCase = true) }

        override fun observeAllUsers(): Flow<List<UserEntity>> = users

        override suspend fun insertUser(user: UserEntity): Long {
            val id = nextUserId++
            users.value = users.value + user.copy(id = id)
            return id
        }

        override suspend fun updateUser(user: UserEntity) {
            users.value = users.value.map { if (it.id == user.id) user else it }
        }

        override fun observeActiveOfferTasks(): Flow<List<OfferTaskEntity>> =
            offerTasks.map { list -> list.filter { it.isActive } }

        override fun observeAllOfferTasks(): Flow<List<OfferTaskEntity>> = offerTasks

        override suspend fun getOfferTaskCount(): Int = offerTasks.value.size

        override suspend fun insertOfferTask(task: OfferTaskEntity): Long {
            val id = nextOfferId++
            offerTasks.value = listOf(task.copy(id = id)) + offerTasks.value
            return id
        }

        override suspend fun insertOfferTasks(tasks: List<OfferTaskEntity>) {
            tasks.forEach { insertOfferTask(it) }
        }

        override suspend fun updateOfferTask(task: OfferTaskEntity) {
            offerTasks.value = offerTasks.value.map { if (it.id == task.id) task else it }
        }

        override fun observeUserTasks(userId: Long): Flow<List<UserTaskEntity>> =
            userTasks.map { list -> list.filter { it.userId == userId } }

        override fun observeAllUserTasks(): Flow<List<UserTaskEntity>> = userTasks

        override suspend fun getUserTaskForOffer(userId: Long, offerTaskId: Long): UserTaskEntity? =
            userTasks.value.firstOrNull { it.userId == userId && it.offerTaskId == offerTaskId }

        override suspend fun getUserTaskById(userTaskId: Long): UserTaskEntity? =
            userTasks.value.firstOrNull { it.id == userTaskId }

        override suspend fun insertUserTask(userTask: UserTaskEntity): Long {
            val id = nextUserTaskId++
            userTasks.value = userTasks.value + userTask.copy(id = id)
            return id
        }

        override suspend fun updateUserTask(userTask: UserTaskEntity) {
            userTasks.value = userTasks.value.map { if (it.id == userTask.id) userTask else it }
        }

        override fun observeReferralsForUser(userId: Long): Flow<List<ReferralRecordEntity>> =
            referrals.map { list -> list.filter { it.referrerUserId == userId } }

        override suspend fun getReferralRecordByReferredUser(referredUserId: Long): ReferralRecordEntity? =
            referrals.value.firstOrNull { it.referredUserId == referredUserId }

        override suspend fun insertReferralRecord(record: ReferralRecordEntity): Long {
            val id = nextReferralId++
            referrals.value = referrals.value + record.copy(id = id)
            return id
        }

        override suspend fun updateReferralRecord(record: ReferralRecordEntity) {
            referrals.value = referrals.value.map { if (it.id == record.id) record else it }
        }

        override suspend fun deleteReferralRecordById(recordId: Long) {
            referrals.value = referrals.value.filterNot { it.id == recordId }
        }

        override fun observeActiveAnnouncements(): Flow<List<AnnouncementEntity>> =
            announcements.map { list -> list.filter { it.isActive } }

        override fun observeAllAnnouncements(): Flow<List<AnnouncementEntity>> = announcements

        override suspend fun insertAnnouncement(announcement: AnnouncementEntity): Long {
            val id = nextAnnouncementId++
            announcements.value = announcements.value + announcement.copy(id = id)
            return id
        }

        override suspend fun updateAnnouncement(announcement: AnnouncementEntity) {
            announcements.value = announcements.value.map { if (it.id == announcement.id) announcement else it }
        }

        override suspend fun deleteAnnouncementById(id: Long) {
            announcements.value = announcements.value.filterNot { it.id == id }
        }

        override fun observeAllRewardCodes(): Flow<List<RewardCodeEntity>> = rewardCodes

        override suspend fun getRewardCodeByNormalized(normalized: String): RewardCodeEntity? =
            rewardCodes.value.firstOrNull { it.codeNormalized == normalized }

        override suspend fun getRewardClaim(codeId: Long, userId: Long): RewardClaimEntity? =
            rewardClaims.value.firstOrNull { it.rewardCodeId == codeId && it.userId == userId }

        override suspend fun insertRewardCode(rewardCode: RewardCodeEntity): Long {
            val id = nextCodeId++
            rewardCodes.value = rewardCodes.value + rewardCode.copy(id = id)
            return id
        }

        override suspend fun updateRewardCode(rewardCode: RewardCodeEntity) {
            rewardCodes.value = rewardCodes.value.map { if (it.id == rewardCode.id) rewardCode else it }
        }

        override suspend fun insertRewardClaim(claim: RewardClaimEntity): Long {
            val id = nextClaimId++
            rewardClaims.value = rewardClaims.value + claim.copy(id = id)
            return id
        }

        override fun observePaymentConfig(): Flow<PaymentConfigEntity?> = paymentConfig

        override suspend fun getPaymentConfigOnce(): PaymentConfigEntity? = paymentConfig.value

        override suspend fun upsertPaymentConfig(config: PaymentConfigEntity) {
            paymentConfig.value = config
        }

        override fun observeWithdrawalsForUser(userId: Long): Flow<List<WithdrawalEntity>> =
            withdrawals.map { list -> list.filter { it.userId == userId } }

        override fun observeAllWithdrawals(): Flow<List<WithdrawalEntity>> = withdrawals

        override suspend fun getWithdrawalById(withdrawalId: Long): WithdrawalEntity? =
            withdrawals.value.firstOrNull { it.id == withdrawalId }

        override suspend fun insertWithdrawal(withdrawal: WithdrawalEntity): Long {
            val id = nextWithdrawalId++
            withdrawals.value = withdrawals.value + withdrawal.copy(id = id)
            return id
        }

        override suspend fun updateWithdrawal(withdrawal: WithdrawalEntity) {
            withdrawals.value = withdrawals.value.map { if (it.id == withdrawal.id) withdrawal else it }
        }
    }
}

package com.vandircavalheiro.sudokugatos.gatil

import android.app.Activity
import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.vandircavalheiro.sudokugatos.ads.AdGuard
import com.vandircavalheiro.sudokugatos.billing.BillingProvider
import com.vandircavalheiro.sudokugatos.billing.GoldenPacks
import com.vandircavalheiro.sudokugatos.billing.ProductInfo
import com.vandircavalheiro.sudokugatos.billing.PurchaseEvent
import com.vandircavalheiro.sudokugatos.billing.PurchaseInfo
import com.vandircavalheiro.sudokugatos.billing.PurchaseManager
import com.vandircavalheiro.sudokugatos.billing.PurchaseMessage
import com.vandircavalheiro.sudokugatos.billing.PurchaseMessageType
import com.vandircavalheiro.sudokugatos.billing.SimulatedBillingProvider
import com.vandircavalheiro.sudokugatos.data.database.AppDatabase
import com.vandircavalheiro.sudokugatos.data.storage.StorageManager
import com.vandircavalheiro.sudokugatos.economy.Currency
import com.vandircavalheiro.sudokugatos.economy.EconomyManager
import com.vandircavalheiro.sudokugatos.economy.EconomySource
import com.vandircavalheiro.sudokugatos.fakeTimeGuard
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.YearMonth
import java.util.concurrent.CopyOnWriteArrayList

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class PurchaseManagerTest {
    private lateinit var db: AppDatabase
    private lateinit var economy: EconomyManager
    private lateinit var provider: SimulatedBillingProvider
    private lateinit var guard: AdGuard
    private lateinit var manager: PurchaseManager
    private lateinit var storage: StorageManager
    private val messages = CopyOnWriteArrayList<PurchaseMessage>()
    private val activity = mockk<Activity>(relaxed = true)
    private val small = GoldenPacks.all.first()

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val timeGuard = fakeTimeGuard()
        economy = EconomyManager(db, db.economyDao(), timeGuard)
        provider = SimulatedBillingProvider()
        guard = AdGuard(timeGuard)
        storage = StorageManager(db.retentionDao(), timeGuard)
        manager = PurchaseManager(provider, economy, guard, CoroutineScope(Dispatchers.Unconfined))
        CoroutineScope(Dispatchers.Unconfined).launch { manager.messages.collect { messages += it } }
        manager.start()
        waitUntil { manager.products.value.isNotEmpty() }
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun waitUntil(timeoutMs: Long = 5_000, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!condition()) {
            check(System.currentTimeMillis() < deadline) { "tempo esgotado" }
            Thread.sleep(10)
        }
    }

    private fun golden() = runBlocking { economy.balance(Currency.GOLDEN) }

    @Test
    fun aSuccessfulPurchaseCreditsOnceConsumesAndBlocksAds() {
        provider.launchSimulated(small.productId)
        waitUntil { golden() == small.goldenAmount }

        waitUntil { runBlocking { provider.unconsumedPurchases() }.isEmpty() }
        assertNotNull(guard.lastBlockingEventMillis)
        waitUntil { messages.any { it.type == PurchaseMessageType.COMPLETED && it.amount == small.goldenAmount } }
        val entry = runBlocking { db.economyDao().entries(Currency.GOLDEN.id) }.single()
        assertEquals("golden_purchase", entry.source)
        assertEquals(false, entry.provisional)
        assertTrue(entry.relatedPurchaseToken!!.startsWith("sim-"))
    }

    @Test
    fun aPendingPurchaseCreditsNothingUntilItIsApproved() {
        provider.nextOutcome = SimulatedBillingProvider.Outcome.PENDING
        provider.launchSimulated(small.productId)
        waitUntil { messages.any { it.type == PurchaseMessageType.PENDING } }
        assertEquals(0, golden())

        provider.completePending()
        waitUntil { golden() == small.goldenAmount }
    }

    @Test
    fun canceledAndFailedPurchasesGiveNothingAndAGentleMessage() {
        provider.nextOutcome = SimulatedBillingProvider.Outcome.CANCELED
        provider.launchSimulated(small.productId)
        provider.nextOutcome = SimulatedBillingProvider.Outcome.ERROR
        provider.launchSimulated(small.productId)

        waitUntil { messages.map { it.type }.containsAll(listOf(PurchaseMessageType.CANCELED, PurchaseMessageType.FAILED)) }
        assertEquals(0, golden())
    }

    @Test
    fun aFailedConsumeIsRecoveredWithoutCreditingTwice() {
        provider.failConsume = true
        provider.launchSimulated(small.productId)
        waitUntil { golden() == small.goldenAmount }
        assertEquals(1, runBlocking { provider.unconsumedPurchases() }.size)

        provider.failConsume = false
        runBlocking { manager.recoverPurchases() }

        assertEquals(small.goldenAmount, golden())
        assertTrue(runBlocking { provider.unconsumedPurchases() }.isEmpty())
    }

    @Test
    fun aPaidPurchaseLeftBehindIsCreditedWhenTheAppStarts() {
        val leftover = PurchaseInfo("sim-leftover", GoldenPacks.all[1].productId, pending = false)
        val fresh = SimulatedBillingProvider()
        val context = ApplicationProvider.getApplicationContext<Application>()
        val db2 = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        try {
            val economy2 = EconomyManager(db2, db2.economyDao(), fakeTimeGuard())
            // compra paga que ficou sem consumir antes do app fechar
            val withLeftover = object : BillingProvider by fresh {
                override suspend fun unconsumedPurchases() = listOf(leftover)
            }
            val manager2 = PurchaseManager(withLeftover, economy2, AdGuard(fakeTimeGuard()), CoroutineScope(Dispatchers.Unconfined))
            manager2.start()
            waitUntil { runBlocking { economy2.balance(Currency.GOLDEN) } == GoldenPacks.all[1].goldenAmount }
            // abrir o app de novo não credita outra vez
            runBlocking { manager2.recoverPurchases() }
            assertEquals(GoldenPacks.all[1].goldenAmount, runBlocking { economy2.balance(Currency.GOLDEN) })
        } finally {
            db2.close()
        }
    }

    @Test
    fun aRefundReturnsAtMostTheBalanceAndNeverGoesNegative() {
        provider.launchSimulated(small.productId)
        waitUntil { golden() == small.goldenAmount }
        runBlocking { economy.spend(Currency.GOLDEN, 100, EconomySource.SPEND_THEME) }

        assertTrue(provider.refundLast())
        waitUntil { messages.any { it.type == PurchaseMessageType.REFUNDED } }

        assertEquals(0, golden())
        assertEquals(small.goldenAmount - 100, messages.last { it.type == PurchaseMessageType.REFUNDED }.amount)
    }

    @Test
    fun theSameRefundIsNeverAppliedTwice() {
        provider.launchSimulated(small.productId)
        waitUntil { golden() == small.goldenAmount }
        runBlocking { economy.earn(Currency.GOLDEN, 1_000, EconomySource.DEBUG) }

        provider.refundLast()
        waitUntil { golden() == 1_000 }
        provider.refundLast()
        Thread.sleep(300)

        assertEquals(1_000, golden())
    }

    @Test
    fun anUnavailableStoreExplainsInsteadOfFailingSilently() {
        val empty = object : BillingProvider {
            override val events: Flow<PurchaseEvent> = emptyFlow()
            override suspend fun products(ids: List<String>) = emptyList<ProductInfo>()
            override suspend fun launchPurchase(activity: Activity, productId: String) = error("nao deve abrir")
            override suspend fun unconsumedPurchases() = emptyList<PurchaseInfo>()
            override suspend fun consume(token: String) = false
        }
        val manager2 = PurchaseManager(empty, economy, guard, CoroutineScope(Dispatchers.Unconfined))
        val seen = CopyOnWriteArrayList<PurchaseMessage>()
        CoroutineScope(Dispatchers.Unconfined).launch { manager2.messages.collect { seen += it } }
        manager2.buy(activity, small)
        waitUntil { seen.any { it.type == PurchaseMessageType.STORE_UNAVAILABLE } }
    }

    @Test
    fun purchasesNeverGrantPawsStickersOrAlbumRewards() {
        provider.launchSimulated(small.productId)
        waitUntil { golden() == small.goldenAmount }
        assertEquals(0, runBlocking { storage.pawCount(YearMonth.of(2026, 11)) })
        assertEquals(0, runBlocking { storage.stickers().size })
        assertEquals(0, runBlocking { storage.albumRewards().size })
    }
}

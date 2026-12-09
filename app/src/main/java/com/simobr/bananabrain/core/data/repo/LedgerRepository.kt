package com.simobr.bananabrain.core.data.repo

import androidx.room.withTransaction
import com.simobr.bananabrain.core.data.db.BananaDatabase
import com.simobr.bananabrain.core.data.db.toDomain
import com.simobr.bananabrain.core.data.db.toEntity
import com.simobr.bananabrain.core.domain.economy.Economy
import com.simobr.bananabrain.core.domain.economy.LedgerReason
import com.simobr.bananabrain.core.domain.economy.Purchase
import com.simobr.bananabrain.core.domain.economy.SpendOutcome
import com.simobr.bananabrain.core.domain.model.LedgerEntry
import com.simobr.bananabrain.core.domain.model.Mode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The peels ledger. Insert-only; balance = SUM(amount), never stored. Every amount, reason and
 * rule comes from [Economy] (P03); this class only adds the Room transactions around it.
 */
@Singleton
class LedgerRepository @Inject constructor(
    private val db: BananaDatabase,
    private val economy: Economy,
) {
    private val dao = db.ledgerDao()

    val entries: Flow<List<LedgerEntry>> = dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    val balance: Flow<Int> = dao.observeBalance()

    suspend fun all(): List<LedgerEntry> = dao.all().map { it.toDomain() }

    /**
     * One transaction: read SUM, refuse if short, refuse if the unlock_* / outfit_* row already
     * exists, insert the row. Never leaves the balance negative.
     */
    suspend fun spend(purchase: Purchase): SpendOutcome = db.withTransaction {
        val outcome = economy.decideSpend(
            purchase = purchase,
            balance = dao.balance(),
            rowExists = dao.exists(economy.reason(purchase)),
        )
        if (outcome is SpendOutcome.Spent) dao.insert(outcome.entry.toEntity())
        outcome
    }

    /** +2 once per local calendar day (idempotent). Returns the entry written, or null. */
    suspend fun grantDailyOpenIfDue(): LedgerEntry? = db.withTransaction {
        val previous = dao.byReason(LedgerReason.DAILY_OPEN).map { it.toDomain() }
        if (!economy.dailyOpenDue(previous)) return@withTransaction null
        economy.dailyOpen().also { dao.insert(it.toEntity()) }
    }

    /** +3 for the first rewarded peels ad of the local day, +2 after. Call from onUserEarnedReward. */
    suspend fun earnAdReward(): LedgerEntry = db.withTransaction {
        val previous = dao.byReason(LedgerReason.AD_REWARD).map { it.toDomain() }
        economy.adReward(previous).also { dao.insert(it.toEntity()) }
    }

    /** +5 the first time Kiki is beaten in [mode]; null if that row already exists. */
    suspend fun earnBeatKikiOnce(mode: Mode): LedgerEntry? = db.withTransaction {
        if (dao.exists(LedgerReason.beatKiki(mode))) return@withTransaction null
        economy.beatKiki(mode).also { dao.insert(it.toEntity()) }
    }

    suspend fun earnNewBest(): LedgerEntry = economy.newBest().also { dao.insert(it.toEntity()) }

    suspend fun earnDailyComplete(): LedgerEntry = economy.dailyComplete().also { dao.insert(it.toEntity()) }
}

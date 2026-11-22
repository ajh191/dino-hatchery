package com.dinohatchery.data.repository

import com.dinohatchery.data.local.db.dao.WalletDao
import com.dinohatchery.data.local.db.toDomain
import com.dinohatchery.domain.model.Currency
import com.dinohatchery.domain.model.CurrencyAmount
import com.dinohatchery.domain.model.Wallet
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomWalletRepository @Inject constructor(
    private val walletDao: WalletDao,
) : WalletRepository {

    override val wallet: Flow<Wallet> = walletDao.observe().filterNotNull().map { it.toDomain() }

    override suspend fun get(): Wallet? = walletDao.get()?.toDomain()

    override suspend fun earn(amount: CurrencyAmount) {
        when (amount.currency) {
            Currency.GOLD -> walletDao.addGold(amount.amount)
            Currency.DIAMOND -> walletDao.addFreeDiamond(amount.amount)
        }
    }

    override suspend fun earnPaidDiamond(amount: Long) {
        require(amount >= 0) { "다이아 양은 음수일 수 없어요: $amount" }
        walletDao.addPaidDiamond(amount)
    }

    override suspend fun spend(amount: CurrencyAmount): Boolean {
        val updated = when (amount.currency) {
            Currency.GOLD -> walletDao.spendGold(amount.amount)
            Currency.DIAMOND -> walletDao.spendDiamond(amount.amount)
        }
        return updated > 0
    }
}

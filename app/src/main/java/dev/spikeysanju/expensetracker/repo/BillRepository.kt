package dev.spikeysanju.expensetracker.repo

import dev.spikeysanju.expensetracker.data.local.BillDao
import dev.spikeysanju.expensetracker.model.Bill
import dev.spikeysanju.expensetracker.model.BillPayment
import javax.inject.Inject

class BillRepository @Inject constructor(private val billDao: BillDao) {
    suspend fun insert(bill: Bill) = billDao.insertBill(bill)
    suspend fun insertAll(bills: List<Bill>) = billDao.insertBills(bills)
    suspend fun deleteAll() = billDao.deleteAllBills()

    suspend fun update(bill: Bill) = billDao.updateBill(bill)
    suspend fun delete(bill: Bill) = billDao.deleteBill(bill)
    fun getActiveBills() = billDao.getActiveBills()
    fun getAllBills() = billDao.getAllBills()
    suspend fun getAllOnce() = billDao.getAllBillsOnce()
    suspend fun getDueBills(timestamp: Long) = billDao.getDueBills(timestamp)

    suspend fun insertPayment(payment: BillPayment) = billDao.insertPayment(payment)
    suspend fun insertPayments(payments: List<BillPayment>) = billDao.insertPayments(payments)

    fun getPaymentsForBill(billId: Int) = billDao.getPaymentsForBill(billId)
}

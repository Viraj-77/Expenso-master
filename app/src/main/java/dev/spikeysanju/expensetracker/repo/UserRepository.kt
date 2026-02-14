package dev.spikeysanju.expensetracker.repo

import dev.spikeysanju.expensetracker.data.local.UserDao
import dev.spikeysanju.expensetracker.model.User
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class UserRepository @Inject constructor(private val userDao: UserDao) {

    suspend fun insertUser(user: User): Long {
        return userDao.insertUser(user)
    }

    suspend fun insertAll(users: List<User>) = userDao.insertUsers(users)
    suspend fun deleteAll() = userDao.deleteAllUsers()

    suspend fun login(email: String, password: String): User? {
        return userDao.login(email, password)
    }

    suspend fun getUserByEmail(email: String): User? {
        return userDao.getUserByEmail(email)
    }

    suspend fun getUserById(userId: Int): User? {
        return userDao.getUserById(userId)
    }

    fun getUserByIdFlow(userId: Int): Flow<User?> {
        return userDao.getUserByIdFlow(userId)
    }

    suspend fun updateUser(user: User) {
        userDao.updateUser(user)
    }

    suspend fun updateWalletBalance(userId: Int, balance: Double) {
        userDao.updateWalletBalance(userId, balance)
    }

    suspend fun getAllUsers(): List<User> {
        return userDao.getAllUsers()
    }
}

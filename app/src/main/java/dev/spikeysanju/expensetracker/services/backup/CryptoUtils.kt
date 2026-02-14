package dev.spikeysanju.expensetracker.services.backup

import android.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object CryptoUtils {
    private const val ITERATIONS = 10000
    private const val KEY_LENGTH = 256
    private const val ALGO = "AES/CBC/PKCS5Padding"

    fun encrypt(data: String, password: String): String {
        val salt = "expenso_salt".toByteArray()
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance(ALGO)
        val iv = ByteArray(16) { 0 }
        cipher.init(Cipher.ENCRYPT_MODE, key, IvParameterSpec(iv))
        val encrypted = cipher.doFinal(data.toByteArray())
        return Base64.encodeToString(encrypted, Base64.DEFAULT)
    }

    fun decrypt(data: String, password: String): String {
        val salt = "expenso_salt".toByteArray()
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance(ALGO)
        val iv = ByteArray(16) { 0 }
        cipher.init(Cipher.DECRYPT_MODE, key, IvParameterSpec(iv))
        val decoded = Base64.decode(data, Base64.DEFAULT)
        return String(cipher.doFinal(decoded))
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH)
        val secret = factory.generateSecret(spec)
        return SecretKeySpec(secret.encoded, "AES")
    }
}

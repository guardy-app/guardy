package com.guardy.guardyapp.security

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

object AESUtils {

    // Generate a random AES SecretKey
    fun generateSecretKey(): SecretKey {
        val keyGen = KeyGenerator.getInstance("AES")
        keyGen.init(256) // You can use 128 or 192 as well
        return keyGen.generateKey()
    }

    // Generate a random IV for AES encryption
    fun generateRandomIv(): IvParameterSpec {
        val random = SecureRandom()
        val ivBytes = ByteArray(16)
        random.nextBytes(ivBytes)
        return IvParameterSpec(ivBytes)
    }

    // Encrypts the data using AES
    fun encryptAES(secretKey: SecretKey, iv: IvParameterSpec, plaintext: String): ByteArray {
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, iv)
        return cipher.doFinal(plaintext.toByteArray())
    }

    // Decrypts the data using AES
    fun decryptAES(secretKey: SecretKey, iv: IvParameterSpec, ciphertext: ByteArray): String {
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey, iv)
        return String(cipher.doFinal(ciphertext))
    }

    fun recreateSecretKey(keyBytes: ByteArray): SecretKey {
        return SecretKeySpec(keyBytes, 0, keyBytes.size, "AES")
    }

    fun recreateIv(ivBytes: ByteArray): IvParameterSpec {
        return IvParameterSpec(ivBytes)
    }

}

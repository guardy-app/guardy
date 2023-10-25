package com.guardy.guardyapp.utils

import java.security.PrivateKey
import java.security.PublicKey
import javax.crypto.Cipher
import android.util.Base64
import com.guardy.guardyapp.model.UserLiveData

object CryptoUtils {

    /**
     * Hybrid encryption method for encrypting plaintext using RSA and AES.
     *
     * @param publicKey The RSA public key for encrypting the AES key and IV.
     * @param plaintext The plaintext to be encrypted.
     * @return A Triple containing the AES-encrypted data, RSA-encrypted AES key, and RSA-encrypted IV.
     *
     * This method performs hybrid encryption by combining RSA and AES encryption.
     * It first generates an AES key and IV, which are then encrypted using RSA.
     * The plaintext is encrypted using AES with the generated key and IV.
     */
    fun hybridEncrypt(publicKey: PublicKey, plaintext: String): Triple<String, String, String> {
        // Generate AES Secret Key and Initialization Vector (IV)
        val secretKey = AESUtils.generateSecretKey()
        val iv = AESUtils.generateRandomIv()

        // Encrypt the plaintext data using AES
        val encryptedData = AESUtils.encryptAES(secretKey, iv, plaintext)

        // Encrypt the AES Secret Key and IV using the RSA public key
        val encryptedSecretKey = encryptRSA(publicKey, secretKey.encoded)
        val encryptedIv = encryptRSA(publicKey, iv.iv)

        return Triple(
            Base64.encodeToString(encryptedData, Base64.DEFAULT),
            Base64.encodeToString(encryptedSecretKey, Base64.DEFAULT),
            Base64.encodeToString(encryptedIv, Base64.DEFAULT),
            )
    }

    /**
     * Hybrid decryption method.
     *
     * @param privateKey The RSA private key for decrypting the AES key and IV.
     * @param encryptedData The AES-encrypted data.
     * @param encryptedSecretKey The RSA-encrypted AES key.
     * @param encryptedIv The RSA-encrypted IV.
     * @return The decrypted plaintext.
     *
     * This method performs hybrid decryption by combining RSA and AES decryption.
     * It first decrypts the AES key and IV using RSA decryption.
     * Then, it decrypts the actual data using AES decryption with the decrypted key and IV.
     */
    fun hybridDecrypt(privateKey: PrivateKey, encryptedData: String, encryptedSecretKey: String, encryptedIv: String): String {

        // Decode the Base64-encoded strings
        val encryptedDataBytes = Base64.decode(encryptedData, Base64.DEFAULT)
        val encryptedSecretKeyBytes = Base64.decode(encryptedSecretKey, Base64.DEFAULT)
        val encryptedIvBytes = Base64.decode(encryptedIv, Base64.DEFAULT)

        // Decrypt the AES Secret Key and IV using RSA private key
        val decryptedSecretKeyBytes = decryptRSA(privateKey, encryptedSecretKeyBytes)
        val decryptedIvBytes = decryptRSA(privateKey, encryptedIvBytes)

        // Recreate the AES Secret Key and IV using the decrypted bytes
        val decryptedSecretKey = AESUtils.recreateSecretKey(decryptedSecretKeyBytes)
        val decryptedIv = AESUtils.recreateIv(decryptedIvBytes)

        // Decrypt the actual data using AES with the decrypted Secret Key and IV
        return AESUtils.decryptAES(decryptedSecretKey, decryptedIv, encryptedDataBytes)
    }

    /**
     * Encrypts data using RSA encryption.
     *
     * @param publicKey The RSA public key.
     * @param plaintext The plaintext bytes to be encrypted.
     * @return Encrypted data as ByteArray.
     */
    fun encryptRSA(publicKey: PublicKey, plaintext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding")
        cipher.init(Cipher.ENCRYPT_MODE, publicKey)
        return cipher.doFinal(plaintext)
    }

    /**
     * Decrypts data using RSA decryption.
     *
     * @param privateKey The RSA private key.
     * @param ciphertext The encrypted data.
     * @return Decrypted data as ByteArray.
     */
    fun decryptRSA(privateKey: PrivateKey, ciphertext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding")
        cipher.init(Cipher.DECRYPT_MODE, privateKey)
        return cipher.doFinal(ciphertext)
    }

    fun publicKeyToBase64(publicKey: PublicKey): String {
        return Base64.encodeToString(publicKey.encoded, Base64.DEFAULT)
    }

    fun base64ToPublicKey(base64PublicKey: String): PublicKey {
        val keyBytes = Base64.decode(base64PublicKey, Base64.DEFAULT)
        return java.security.KeyFactory.getInstance("RSA").generatePublic(java.security.spec.X509EncodedKeySpec(keyBytes))
    }


}

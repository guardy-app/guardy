package com.guardy.guardyapp.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PublicKey


interface KeyManager {
    fun generateKeyPair(alias: String): KeyPair
    fun loadKeyPair(alias: String): KeyPair?
    fun deleteKeyPair(alias: String)
    fun keyPairExists(alias: String): Boolean
}


class KeystoreUtils : KeyManager {

    companion object {
        private const val ANDROID_KEY_STORE = "AndroidKeyStore"
    }


    // Initialize Android KeyStore
    private fun getKeyStoreInstance(): KeyStore {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE)
        keyStore.load(null)
        return keyStore
    }

    // Generate a new RSA Key Pair and store it in AndroidKeyStore

    override fun generateKeyPair(alias: String): KeyPair {
        val keyPairGenerator = KeyPairGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_RSA,
            ANDROID_KEY_STORE
        )

        keyPairGenerator.initialize(
            KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setDigests(KeyProperties.DIGEST_SHA256, KeyProperties.DIGEST_SHA512)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_RSA_PKCS1)
                .build()
        )

        return keyPairGenerator.generateKeyPair()
    }


    // Load the KeyPair from Android KeyStore
    override fun loadKeyPair(alias: String): KeyPair? {
        val keyStore = getKeyStoreInstance()
        val entry = keyStore.getEntry(alias, null) as? KeyStore.PrivateKeyEntry ?: return null
        return KeyPair(entry.certificate.publicKey, entry.privateKey)
    }

    // Delete KeyPair from Android KeyStore
    override fun deleteKeyPair(alias: String) {
        val keyStore = getKeyStoreInstance()
        keyStore.deleteEntry(alias)
    }

    // Check if KeyPair exists in Android KeyStore
    override fun keyPairExists(alias: String): Boolean {
        val keyStore = getKeyStoreInstance()
        return keyStore.containsAlias(alias)
    }

}





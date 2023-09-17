package com.guardy.guardyapp.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyPairGenerator
import java.security.KeyStore

object KeystoreUtils {

    private const val ANDROID_KEY_STORE = "AndroidKeyStore"
    private const val DEFAULT_ALIAS = "default_key"


    // Initialize Android KeyStore
    private fun getKeyStoreInstance(): KeyStore {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE)
        keyStore.load(null)
        return keyStore
    }

    // Generate a new RSA Key Pair and store it in AndroidKeyStore
    fun generateKeyPair() {
        val keyPairGenerator = KeyPairGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_RSA,
            ANDROID_KEY_STORE
        )

        keyPairGenerator.initialize(
            KeyGenParameterSpec.Builder(
                DEFAULT_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setDigests(KeyProperties.DIGEST_SHA256, KeyProperties.DIGEST_SHA512)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_RSA_PKCS1)
                .build()
        )

        keyPairGenerator.generateKeyPair()
    }

    // Load the KeyPair from Android KeyStore
    fun loadKeyPair(): KeyStore.PrivateKeyEntry? {
        val keyStore = getKeyStoreInstance()
        return keyStore.getEntry(DEFAULT_ALIAS, null) as? KeyStore.PrivateKeyEntry
    }

    // Delete KeyPair from Android KeyStore
    fun deleteKeyPair() {
        val keyStore = getKeyStoreInstance()
        keyStore.deleteEntry(DEFAULT_ALIAS)
    }

    // Check if KeyPair exists in Android KeyStore
    fun keyPairExists(): Boolean {
        val keyStore = getKeyStoreInstance()
        return keyStore.containsAlias(DEFAULT_ALIAS)
    }

}





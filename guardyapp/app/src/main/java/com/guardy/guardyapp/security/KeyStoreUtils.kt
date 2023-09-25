package com.guardy.guardyapp.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PublicKey

object KeystoreUtils {

    private const val ANDROID_KEY_STORE = "AndroidKeyStore"


    // Initialize Android KeyStore
    private fun getKeyStoreInstance(): KeyStore {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE)
        keyStore.load(null)
        return keyStore
    }

    // Generate a new RSA Key Pair and store it in AndroidKeyStore
    fun generateKeyPair(alias: String){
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

        keyPairGenerator.generateKeyPair()
    }

    // Load the KeyPair from Android KeyStore
    fun loadKeyPair(alias: String): KeyStore.PrivateKeyEntry? {
        val keyStore = getKeyStoreInstance()
        return keyStore.getEntry(alias, null) as? KeyStore.PrivateKeyEntry
    }

    // Delete KeyPair from Android KeyStore
    fun deleteKeyPair(alias: String) {
        val keyStore = getKeyStoreInstance()
        keyStore.deleteEntry(alias)
    }

    // Check if KeyPair exists in Android KeyStore
    fun keyPairExists(alias: String): Boolean {
        val keyStore = getKeyStoreInstance()
        return keyStore.containsAlias(alias)
    }

    fun publicKeyToBase64(publicKey: PublicKey): String {
        return Base64.encodeToString(publicKey.encoded, Base64.DEFAULT)
    }

    fun base64ToPublicKey(base64PublicKey: String): PublicKey {
        val keyBytes = Base64.decode(base64PublicKey, Base64.DEFAULT)
        return java.security.KeyFactory.getInstance("RSA").generatePublic(java.security.spec.X509EncodedKeySpec(keyBytes))
    }


}





package com.guardy.guardyapp

import com.guardy.guardyapp.model.RoutineSensibleData
import com.guardy.guardyapp.security.CryptoUtils
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EncryptionTest {
    @Test
    fun endToEndEncription() {

        val dummyAlias = "dummyAlias"
        val keystoreUtils = MockKeyManager()

        // Step 1: Generate RSA Key Pair and load it
        if (!keystoreUtils.keyPairExists(dummyAlias)) {
            keystoreUtils.generateKeyPair(dummyAlias)
        }
        val privateKeyEntry = keystoreUtils.loadKeyPair(dummyAlias)

        val privateKey = privateKeyEntry?.private
        val publicKey = privateKeyEntry?.public

        // Step 2: Prepare some data to encrypt
        val sensitiveData = RoutineSensibleData(7578, "This is a description", "1234")
        val moshi = Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
        val jsonAdapter = moshi.adapter(RoutineSensibleData::class.java)
        val jsonData = jsonAdapter.toJson(sensitiveData)

        // Step 3: Encrypt the data
        val encryptedDataWithIv = CryptoUtils.hybridEncrypt(publicKey!!, jsonData)
        val encryptedData = encryptedDataWithIv.first
        val encryptedSecretKey = encryptedDataWithIv.second
        val encryptedIv = encryptedDataWithIv.third

        // Step 4: Decrypt the data
        val decryptedData =
            CryptoUtils.hybridDecrypt(privateKey!!, encryptedData, encryptedSecretKey, encryptedIv)
        val parsedData = jsonAdapter.fromJson(decryptedData)

        // Step 5: Check if the data is the same
        assertEquals(sensitiveData, parsedData)
    }
}
package com.guardy.guardyapp
import com.guardy.guardyapp.security.KeyManager
import java.security.KeyPair
import java.security.KeyPairGenerator

class MockKeyManager : KeyManager {
    private val keys = mutableMapOf<String, KeyPair>()

    override fun generateKeyPair(alias: String): KeyPair {
        val keyPairGenerator = KeyPairGenerator.getInstance("RSA")
        val keyPair = keyPairGenerator.generateKeyPair()
        keys[alias] = keyPair
        return keyPair
    }

    override fun loadKeyPair(alias: String): KeyPair? {
        return keys[alias]
    }

    override fun deleteKeyPair(alias: String) {
        keys.remove(alias)
    }

    override fun keyPairExists(alias: String): Boolean {
        return keys.containsKey(alias)
    }
}

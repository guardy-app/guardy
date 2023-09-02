package com.guardy.guardyapp

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import com.google.android.gms.tasks.OnCompleteListener
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.messaging.FirebaseMessaging
import com.guardy.guardyapp.databinding.ActivityMainBinding
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.ui.login.LoginFragment

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)

        setContentView(binding.root)

        val navView: BottomNavigationView = binding.navView

        val navHostFragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment_activity_main) as NavHostFragment
        navController = navHostFragment.navController

        // This set is for top level destinations, i.e. the ones that don't have a back button
        val appBarConfiguration = AppBarConfiguration(
            setOf(
                R.id.navigation_home, R.id.navigation_notifications, R.id.navigation_contacts, R.id.navigation_profile
            )
        )

        setupActionBarWithNavController(navController, appBarConfiguration)
        navView.setupWithNavController(navController)

        TokenManager.initialize(this)

        if(!TokenManager.tokenIsValid()){
            /**
             * Nahue: Le agrego esto para que cuando arranque la app no vaya directo al home, primero te tenes que loguear
             */
            TokenManager.saveToken("")
        }

        /**
         * Aparentemente esto soluciona el tema de que aprietes home desde cualquier lado, y efectivamente te mande a home,
         * temo igual porque puede pasar que las pantallas en donde hayas estado antes no las destruya y coma memoria
         */
        setupBottomNavigationBar()

        FirebaseMessaging.getInstance().token.addOnCompleteListener(OnCompleteListener { task ->
            if (!task.isSuccessful) {
                Log.w("FirebaseMessaging", "Fetching FCM registration token failed", task.exception)
                return@OnCompleteListener
            }

            // Get new FCM registration token
            val token = task.result

            // Log and toast
            val msg = "My token is: $token"
            Log.d("MyFirebaseMsgService", msg)
            Toast.makeText(baseContext, msg, Toast.LENGTH_SHORT).show()
        })


        // TODO: me estoy basando en https://github.com/firebase/quickstart-android
        // y esto https://firebase.google.com/docs/cloud-messaging/android/client?authuser=0&hl=es-419
        // Create channel to show notifications.
        val channelId = getString(R.string.default_notification_channel_id)
        val channelName = getString(R.string.default_notification_channel_name)
        val notificationManager = getSystemService(NotificationManager::class.java)
        Log.d("CREATED NOTIFICATION MANAGER: ", notificationManager.toString())
        notificationManager?.createNotificationChannel(
            NotificationChannel(
                channelId,
                channelName,
                NotificationManager.IMPORTANCE_HIGH,
            ),
        )

        // If a notification message is tapped, any data accompanying the notification
        // message is available in the intent extras. In this sample the launcher
        // intent is fired when the notification is tapped, so any accompanying data would
        // be handled here. If you want a different intent fired, set the click_action
        // field of the notification message to the desired intent. The launcher intent
        // is used when no click_action is specified.
        //
        // Handle possible data accompanying notification message.
        // [START handle_data_extras]
        intent.extras?.let {
            for (key in it.keySet()) {
                val value = intent.extras?.getString(key)
                Log.d(TAG, "Key: $key Value: $value")
            }
        }
        // [END handle_data_extras]

    }

    override fun onSupportNavigateUp(): Boolean {
        return navController.navigateUp() || super.onSupportNavigateUp()
    }

    fun showNavigationOptions(show: Boolean) {
        Log.d("MainActivity", "showNavigationOptions: $show")
        if (show) {
            binding.navView.visibility = BottomNavigationView.VISIBLE
            supportActionBar?.setDisplayHomeAsUpEnabled(true)
        } else {
            binding.navView.visibility = BottomNavigationView.GONE
            supportActionBar?.setDisplayHomeAsUpEnabled(false)
        }
    }

    private fun setupBottomNavigationBar() {
        binding.navView.setOnNavigationItemSelectedListener { item ->
            when (item.itemId) {
                R.id.navigation_home -> {
                    // Navega a la pantalla de inicio
                    navController.navigate(R.id.navigation_home)
                    true
                }
                R.id.navigation_notifications -> {
                    // Navega a la pantalla de notificaciones
                    navController.navigate(R.id.navigation_notifications)
                    true
                }
                R.id.navigation_contacts -> {
                    // Navega a la pantalla de contactos
                    navController.navigate(R.id.navigation_contacts)
                    true
                }
                R.id.navigation_profile -> {
                    // Navega a la pantalla de perfil
                    navController.navigate(R.id.navigation_profile)
                    true
                }
                else -> false
            }
        }

}



    companion object {

        private const val TAG = "MainActivity"
    }


}

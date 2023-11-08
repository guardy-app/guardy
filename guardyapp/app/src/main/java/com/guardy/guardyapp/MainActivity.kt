package com.guardy.guardyapp

import android.Manifest
import android.app.ActivityManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.setupActionBarWithNavController
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.databinding.ActivityMainBinding
import com.guardy.guardyapp.ui.contacts.ContactsViewModel
import com.guardy.guardyapp.ui.contacts.ContactsViewModelFactory
import com.guardy.guardyapp.ui.maps.LocationService
import com.guardy.guardyapp.ui.routines.RoutinesViewModel
import com.guardy.guardyapp.ui.routines.RoutinesViewModelFactory



class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController

    private var isServiceBound = false
    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(className: ComponentName, service: IBinder) {
            // The service is running
            isServiceBound = true
            Log.d(TAG, "Service is running")
        }

        override fun onServiceDisconnected(arg0: ComponentName) {
            // The service is not running
            isServiceBound = false
            Log.d(TAG, "Service is not running")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        //Defaulteo como app theme único el blanco
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)

        initializeBinding()
        setupNavigation()
        initializeTokenManager()
        setupBottomNavigationBar()
        createNotificationChannel()
        createNotificationLocationChannel()
        createNotificationChannelSelfAlarm()

        handleIntent(intent)
        loadContacts()
        loadRoutines()

    }


    override fun onBackPressed() {
        when (navController.currentDestination?.id) {
            navController.graph.startDestinationId,
            R.id.navigation_routine_activated,
            R.id.navigation_routine_post_activated,
            R.id.navigation_login -> finish()

            else -> super.onBackPressed()
        }
    }

    private fun isLoggedIn(): Boolean {
        return TokenManager.tokenIsValid()
    }

    private fun loadContacts() {
        if (!isLoggedIn()) {
            return
        }
        val contactsViewModelFactory = ContactsViewModelFactory(
            (this.application as DbApplication).guardyRoomDatabase.contactDao()
        )
        val contactsViewModel =
            ViewModelProvider(this, contactsViewModelFactory)[ContactsViewModel::class.java]
        // Llamar a un método en el ViewModel
        contactsViewModel.loadContacts()
    }

    private fun loadRoutines(){
        if (!isLoggedIn()) {
            return
        }
        val routinesViewModelFactory = RoutinesViewModelFactory(
            (this.application as DbApplication).guardyRoomDatabase.routineDao()
        )
        val routinesViewModel = ViewModelProvider(this, routinesViewModelFactory)[RoutinesViewModel::class.java]
        // Llamar a un método en el ViewModel
        routinesViewModel.loadRoutines()
    }

    private fun createNotificationChannelSelfAlarm() {
        val notificationManager = getSystemService(NotificationManager::class.java)
        Log.d("CREATED NOTIFICATION MANAGER: ", notificationManager.toString())
        notificationManager?.createNotificationChannel(
            NotificationChannel(
                "self_guardy_alarms",
                "Disparo de alarmas propias",
                NotificationManager.IMPORTANCE_HIGH,
            ),
        )

    }

    private fun createNotificationLocationChannel() {
        val channel = NotificationChannel(
            "location",
            "Location",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description =
                "Este canal es utilizado para obtener ubicacion en tiempo real con la rutina activa."
        }
        val notificationManager =
            getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }

    fun initializeFrontRunningService(alarmId: String) {
        Log.d(LocationService.TAG, "MainActivity -> initializeFrontRunningService")

        if (isServiceRunning()) {
            Log.d(
                LocationService.TAG,
                "MainActivity -> initializeFrontRunningService -> service is already running"
            )
            return
        }

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.d(
                LocationService.TAG,
                "MainActivity -> initializeFrontRunningService -> Location permission not granted"
            )
            Toast.makeText(
                this,
                "No se puede activar el registro de ubicacion sin permiso de ubicacion",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        Log.d(
            LocationService.TAG,
            "MainActivity -> initializeFrontRunningService -> Starting service"
        )
        Intent(applicationContext, LocationService::class.java).putExtra("alarmId", alarmId).apply {
            action = LocationService.ACTION_START
            startService(this)
        }

    }

    fun stopFrontRunningService() {
        Log.d(LocationService.TAG, "MainActivity -> stopFrontRunningService")

        if (!isServiceRunning()) {
            Log.d(
                LocationService.TAG,
                "MainActivity -> stopFrontRunningService -> service is not running"
            )
            return
        }

        Log.d(LocationService.TAG, "MainActivity -> stopFrontRunningService -> Stopping service")
        Intent(applicationContext, LocationService::class.java).apply {
            action = LocationService.ACTION_STOP
            startService(this)
        }
    }

    private fun isServiceRunning(): Boolean {
        val manager = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        // Deprecated pero fue el mejor metodo que encontre para saber si el servicio esta corriendo
        for (service in manager.getRunningServices(Int.MAX_VALUE)) {
            if (LocationService::class.java.name == service.service.className) {
                return true
            }
        }
        return false
    }


    fun checkAndRequestNotificationPermission() {
        // Check user has granted permission for push notifications.
        // if not, prompt them to grant permissions

        // Check if the permission has already been granted
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            // Permission has already been granted, no need to ask again
            return
        }

        if (Build.VERSION.SDK_INT > 32) {
            if (!shouldShowRequestPermissionRationale("112")) {
                // Show a dialog explaining why the permission is needed
                val builder = AlertDialog.Builder(this)
                builder.setTitle("Permiso para enviarte notificaciones")
                builder.setMessage("A continuacion, solicitaremos tu permiso para enviarte notificaciones. ¡Así podremos mantenerte al tanto antes de que se activen tus alarmas o si alguno de tus contactos necesita de tu ayuda!")
                builder.setPositiveButton("OK") { dialog, _ ->
                    dialog.dismiss()
                    Log.d(PERMISSION_TAG, "REQUESTING PERMISSION")
                    getNotificationPermission()
                }
                builder.setNegativeButton("Cancelar") { dialog, _ ->
                    dialog.dismiss()
                }
                builder.show()
            }
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        // Handle intent when activity receives a new Intent
        handleIntent(intent)
    }

    /**
     * If a notification message is tapped, any data accompanying the notification
     * message is available in the intent extras. In this sample the launcher
     * intent is fired when the notification is tapped, so any accompanying data would
     * be handled here. If you want a different intent fired, set the click_action
     * field of the notification message to the desired intent. The launcher intent
     * is used when no click_action is specified
     *
     * Handle possible data accompanying notification message.
     */
    private fun handleIntent(intent: Intent?) {
        // The 'intent' parameter is the Intent that started the activity.
        // You check if this intent has extras that you're interested in.
        intent?.extras?.let { extras ->
            // For example, check if there's a string extra with key "screen_to_open".
            val screenId = extras.getString("screen_to_open")
            screenId?.let {
                // If the extra exists, use it to navigate to a specific screen.
                navigateToScreen(it)
            }
        }
    }

    private fun navigateToScreen(screenId: String?) {
        if(!isLoggedIn()){
            return
        }
        when (screenId) {
            "notifications" -> {
                navController.navigate(R.id.navigation_notifications)
                binding.navView.selectedItemId = R.id.navigation_notifications
            }

            // Add additional cases for other screens
        }
    }



    private fun createNotificationChannel() {
        // TODO: me estoy basando en https://github.com/firebase/quickstart-android
        // y esto https://firebase.google.com/docs/cloud-messaging/android/client?authuser=0&hl=es-419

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
    }

    fun checkAndRequestLocationPermission() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            // Permission has already been granted, no need to ask again
            return
        }

        if (Build.VERSION.SDK_INT >= 32) {
            if (!shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)) {
                // Show a dialog explaining why the permission is needed
                val builder = AlertDialog.Builder(this)
                builder.setTitle("Permiso para acceder a tu ubicacion")
                builder.setMessage("Necesitamos acceder a tu ubicacion para poder activar tus alarmas si te desvias del recorrido marcado.")
                builder.setPositiveButton("OK") { dialog, _ ->
                    dialog.dismiss()
                    Log.d(PERMISSION_TAG, "REQUESTING PERMISSION")
                    requestLocationPermission()
                }
                builder.setNegativeButton("Cancel") { dialog, _ ->
                    dialog.dismiss()
                }
                builder.show()
            }
        }
    }

    private fun initializeTokenManager() {
        TokenManager.initialize(this)

        if (!TokenManager.tokenIsValid()) {
            /**
             * Nahue: Le agrego esto para que cuando arranque la app no vaya directo al home, primero te tenes que loguear
             */
            TokenManager.saveToken("")
        }
    }

    private fun setupNavigation() {
        val navView: BottomNavigationView = binding.navView

        val navHostFragment =
            supportFragmentManager.findFragmentById(R.id.nav_host_fragment_activity_main) as NavHostFragment
        navController = navHostFragment.navController

        // This set is for top level destinations, i.e. the ones that don't have a back button
        val appBarConfiguration = AppBarConfiguration(
            setOf(
                R.id.navigation_home,
                R.id.navigation_notifications,
                R.id.navigation_contacts,
                R.id.navigation_routine_activated,
                R.id.navigation_routine_post_activated
            )
        )

        setupActionBarWithNavController(navController, appBarConfiguration)

        // Lógica para mostrar u ocultar la barra de navegación basada en el fragmento actual
        navController.addOnDestinationChangedListener { _, destination, _ ->
            val shouldShowNavBar = destination.id in setOf(
                R.id.navigation_home,
                R.id.navigation_notifications,
                R.id.navigation_contacts,
                R.id.navigation_routine_activated,
                R.id.navigation_routine_post_activated
            )
            if (shouldShowNavBar) {
                navView.visibility = View.VISIBLE
            } else {
                navView.visibility = View.GONE
            }
        }
    }


    private fun initializeBinding() {
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
    }

    /**
    Requests user permission for push notifications if not already granted.
     **/
    private fun getNotificationPermission() {
        try {
            if (Build.VERSION.SDK_INT > 32) {
                ActivityCompat.requestPermissions(
                    this, arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    PERMISSION_REQUEST_CODE
                )
            }
        } catch (e: Exception) {
            Log.e(PERMISSION_TAG, "PERMISSION_EXCEPTION", e)
            e.printStackTrace()

        }
    }

    private fun requestLocationPermission() {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
            LOCATION_PERMISSION_REQUEST_CODE
        )
    }

    /**
     * Callback received when a permissions request has been completed.
     * TODO: not doing anything with this yet
     */
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String?>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            PERMISSION_REQUEST_CODE -> {
                // If request is cancelled, the result arrays are empty.
                if (grantResults.isNotEmpty() &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED
                ) {
                    Log.d(PERMISSION_TAG, "PERMISSION_GRANTED")
                } else {
                    Log.d(PERMISSION_TAG, "PERMISSION_DENIED")
                }
                return
            }
        }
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

    fun dontShowBackIcon(show: Boolean) {
        Log.d("MainActivity", "dontShowBackIcon: $show")
        if (show) {
            supportActionBar?.setDisplayHomeAsUpEnabled(true)
        } else {
            supportActionBar?.setDisplayHomeAsUpEnabled(false)
        }
    }


    /**
     * Aparentemente esto soluciona el tema de que aprietes home desde cualquier lado, y efectivamente te mande a home,
     * temo igual porque puede pasar que las pantallas en donde hayas estado antes no las destruya y coma memoria
     */
    private fun setupBottomNavigationBar() {
        binding.navView.setOnItemSelectedListener { item ->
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

                else -> false
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // Unbind from the service if bound
        if (isServiceBound) {
            unbindService(serviceConnection)
            isServiceBound = false
        }
    }


    companion object {
        private const val TAG = "MainActivity"
        private const val PERMISSION_TAG = "MainActivity_Permission"
        private const val LOCATION_PERMISSION_REQUEST_CODE = 1
        private const val PERMISSION_REQUEST_CODE = 112
        private const val REQUEST_CODE_READ_CALL_LOG = 113
    }
}

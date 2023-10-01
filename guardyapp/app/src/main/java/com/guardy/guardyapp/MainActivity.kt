package com.guardy.guardyapp

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.IntentSender
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.util.Log
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.MenuProvider
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.databinding.ActivityMainBinding
import com.guardy.guardyapp.model.UserLiveData
import com.guardy.guardyapp.model.RoutineSensibleData
import com.guardy.guardyapp.network.ServerApi
import com.guardy.guardyapp.security.CryptoUtils
import com.guardy.guardyapp.security.KeystoreUtils
import com.guardy.guardyapp.ui.maps.MapRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.util.Timer
import java.util.TimerTask


class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController
    private val PERMISSION_REQUEST_CODE = 112

    private val REQUEST_CHECK_SETTINGS = 2
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private lateinit var locationRequest: LocationRequest
    private var locationUpdateState = false

    val allLocationsCurrent: MutableList<UserLiveData> = mutableListOf()
    val allLocations: MutableList<UserLiveData> = mutableListOf()
    lateinit var timer : Timer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initializeBinding()
        setupNavigation()
        initializeTokenManager()
        setupBottomNavigationBar()
        createNotificationChannel()
        setupMenu()
    }
    fun initializeLocation(alarm: String){
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        lastLocation(alarm)
        createLocationRequest()
        triggerLocation(1)
    }

    fun triggerLocation(frecuency: Long) {
        timer = Timer()
        val scope = CoroutineScope(Dispatchers.Default)
        timer.scheduleAtFixedRate(object : TimerTask() {
            override fun run() {
                scope.launch {
                    sendLocationListToBackend()
                }
            }
        }, 1, frecuency * 60 * 1000)
        // Mantener el programa en ejecución para que el temporizador funcione
        //Thread.sleep(5 * 60 * 1000 * 10) // Esto mantiene el programa en ejecución durante 50 minutos
    }
    fun stopTrigger(){
        timer.cancel()
    }
    private suspend fun sendLocationListToBackend() {
        try {
            Log.d("LocationViewModelToBackend", "$locationRequest")
            val response =
                ServerApi.retrofitService.postLocationList(
                    "Bearer ${
                        TokenManager.getToken().toString()
                    }", allLocationsCurrent)
            if (response.isSuccessful) {
                allLocations.addAll(allLocationsCurrent)
                allLocationsCurrent.clear()
            } else {
                Log.d("AllLocationsViewModel", "Error sending location list to backend: ${response.errorBody()}")
            }
        } catch (e: Exception) {
            Log.d("AllLocationsViewModel", "Exception send list location to backend: ${e.message}")
            e.printStackTrace()
        }
    }

    private fun lastLocation(alarmId : String) {
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(p0: LocationResult) {
                super.onLocationResult(p0)
                val lastLocation = p0.lastLocation
                val ubicacion = UserLiveData(lastLocation?.latitude.toString(),lastLocation?.longitude.toString(), LocalDateTime.now().toString(), alarmId)
                allLocationsCurrent.add(ubicacion)
                Log.d("LastLocation", " ${lastLocation?.latitude.toString()}, ${lastLocation?.longitude.toString()}")
                //val batteryLevel = obtenerPorcentajeDeBateria(requireContext())
                //Log.d("Porcentaje de batería:", "$batteryLevel%")
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                MainActivity.LOCATION_PERMISSION_REQUEST_CODE
            )
            return
        }
        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            locationCallback, Looper.myLooper())
    }
    private fun createLocationRequest() {

        locationRequest = LocationRequest()
        locationRequest.interval = 10000
        locationRequest.fastestInterval = 5000
        locationRequest.priority = LocationRequest.PRIORITY_HIGH_ACCURACY

        val builder = LocationSettingsRequest.Builder()
            .addLocationRequest(locationRequest)

        val client = LocationServices.getSettingsClient(this)
        val task = client.checkLocationSettings(builder.build())

        task.addOnSuccessListener {
            locationUpdateState = true
            startLocationUpdates()
        }
        task.addOnFailureListener { e ->
            if (e is ResolvableApiException) {
                // Location settings are not satisfied, but this can be fixed
                // by showing the user a dialog.
                try {
                    // Show the dialog by calling startResolutionForResult(),
                    // and check the result in onActivityResult().
                    e.startResolutionForResult(
                        this,
                        REQUEST_CHECK_SETTINGS
                    )
                } catch (sendEx: IntentSender.SendIntentException) {
                    // Ignore the error.
                }
            }
        }
    }

    fun stopLocationUpdates() {
        fusedLocationClient.removeLocationUpdates(locationCallback)
        MapRepository.changeState(false)
        stopTrigger()
    }
    private fun obtenerPorcentajeDeBateria(context: Context): Int {
        val batteryStatus: Intent? = IntentFilter(Intent.ACTION_BATTERY_CHANGED).let { intentFilter ->
            context.registerReceiver(null, intentFilter)
        }
        val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1

        return if (level != -1 && scale != -1) {
            (level * 100 / scale.toFloat()).toInt()
        } else {
            0
        }
    }

    private fun testEncryption() {

        val dummyAlias = "dummyAlias"
        // Step 1: Generate RSA Key Pair and load it
        if (!KeystoreUtils.keyPairExists(dummyAlias)) {
            KeystoreUtils.generateKeyPair(dummyAlias)
        }
        val privateKeyEntry = KeystoreUtils.loadKeyPair(dummyAlias)
        val privateKey = privateKeyEntry?.privateKey
        val publicKey = privateKeyEntry?.certificate?.publicKey

        Log.d(TAG, "My private key is $privateKey")
        Log.d(TAG, "My public key is $publicKey")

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

        Log.d(TAG, "Encrypted data: $encryptedData")
        // Step 4: Decrypt the data
        val decryptedData =
            CryptoUtils.hybridDecrypt(privateKey!!, encryptedData, encryptedSecretKey, encryptedIv)

        val parsedData = jsonAdapter.fromJson(decryptedData)

        Log.d(TAG, "Decrypted data: $parsedData")
    }

    private fun setupMenu() {
        // Add menu items without overriding methods in the Activity

        addMenuProvider(object : MenuProvider {

            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                // Add menu items here
                menuInflater.inflate(R.menu.settings_menu, menu)
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                return when (menuItem.itemId) {
                    R.id.action_logout -> {
                        // Maneja la selección del ícono de configuración aquí
                        // Puedes abrir la pantalla de configuración u realizar otra acción
                        showLogoutDialog()
                        true
                    }

                    else -> false
                }
            }
        })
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
    private fun handleIntentExtras() {
        intent.extras?.let {
            for (key in it.keySet()) {
                val value = intent.extras?.getString(key)
                Log.d(TAG, "Key: $key Value: $value")
            }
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

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)) {
                // Show a dialog explaining why the permission is needed
                val builder = AlertDialog.Builder(this)
                builder.setTitle("Permiso para acceder a tu ubicacion")
                builder.setMessage("Necistamos acceder a tu ubicacion para poder activar tus alarmas si te desvias del recorrido marcado.")
                builder.setPositiveButton("OK") { dialog, _ ->
                    dialog.dismiss()
                    Log.d(PERMISSION_TAG, "REQUESTING PERMISSION")
                    requestLocationPermission()
                }
                builder.setNegativeButton("Cancel") { dialog, _ ->
                    dialog.dismiss()
                }
                builder.show()
            } else {
                // Directly request for required permissions
                requestLocationPermission()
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
                R.id.navigation_profile
            )
        )

        setupActionBarWithNavController(navController, appBarConfiguration)
        navView.setupWithNavController(navController)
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

    /**
     * Aparentemente esto soluciona el tema de que aprietes home desde cualquier lado, y efectivamente te mande a home,
     * temo igual porque puede pasar que las pantallas en donde hayas estado antes no las destruya y coma memoria
     */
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


    fun showLogoutDialog() {
        val builder: android.app.AlertDialog.Builder = android.app.AlertDialog.Builder(this)
        builder.setTitle("Cerrar Sesión")
        builder.setMessage("¿Estás seguro de que deseas cerrar sesión?")
        builder.setPositiveButton("Cerrar Sesión") { dialog, which ->
            exitSession()}
        builder.setNegativeButton("Cancelar") { dialog, which -> dialog.dismiss() }
        builder.show()
    }

    private fun exitSession(){
        TokenManager.saveToken("")
        navController.navigate(R.id.navigation_login)
    }

    companion object {
        private const val TAG = "MainActivity"
        private const val PERMISSION_TAG = "MainActivity_Permission"
        const val LOCATION_PERMISSION_REQUEST_CODE = 1

    }
}

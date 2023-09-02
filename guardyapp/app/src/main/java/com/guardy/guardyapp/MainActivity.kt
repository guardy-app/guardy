package com.guardy.guardyapp

import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.fragment.findNavController
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.guardy.guardyapp.databinding.ActivityMainBinding
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.databinding.FragmentProfileBinding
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

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.settings_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_logout -> {
                // Maneja la selección del ícono de configuración aquí
                // Puedes abrir la pantalla de configuración u realizar otra acción
                TokenManager.saveToken("")
                navController.navigate(R.id.navigation_login)
                return true
            }
            // Agrega más casos para manejar otros elementos del menú si es necesario
            else -> return super.onOptionsItemSelected(item)
        }
    }


}

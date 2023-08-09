package com.guardy.guardyapp

import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import com.google.android.material.bottomnavigation.BottomNavigationView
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

}

package com.example.roomies

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import com.example.roomies.databinding.ActivityMainBinding
import com.example.roomies.ui.MainViewModel

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController
    private lateinit var appBarConfiguration: AppBarConfiguration
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Set up Toolbar as ActionBar
        setSupportActionBar(binding.toolbar)

        // Find NavHostFragment
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.navHostFragment) as NavHostFragment
        navController = navHostFragment.navController

        // Configure App Bar with Drawer Layout
        appBarConfiguration = AppBarConfiguration(
            setOf(
                R.id.adminDashboardFragment,
                R.id.studentDashboardFragment,
                R.id.loginFragment
            ),
            binding.drawerLayout
        )

        setupActionBarWithNavController(navController, appBarConfiguration)

        // Set up views with NavController
        binding.navigationView.setupWithNavController(navController)
        binding.bottomNav.setupWithNavController(navController)

        // Handle Admin Drawer custom logout action
        binding.navigationView.setNavigationItemSelectedListener { item ->
            if (item.itemId == R.id.menu_logout) {
                viewModel.logout()
                binding.drawerLayout.closeDrawer(GravityCompat.START)
                navController.navigate(R.id.loginFragment)
                Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show()
                true
            } else {
                // Default Navigation Drawer Action
                val handled = androidx.navigation.ui.NavigationUI.onNavDestinationSelected(item, navController)
                if (handled) {
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                }
                handled
            }
        }

        // Observe Current User Role to update Navigation structures
        viewModel.userRole.observe(this) { role ->
            updateNavigationStructures(role)
        }

        // Hide navigation structures on auth screens
        navController.addOnDestinationChangedListener { _, destination, _ ->
            when (destination.id) {
                R.id.splashFragment, R.id.loginFragment, R.id.forgotPasswordFragment -> {
                    binding.bottomNav.visibility = View.GONE
                    binding.drawerLayout.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED)
                    supportActionBar?.setDisplayHomeAsUpEnabled(false)
                }
                R.id.adminDashboardFragment -> {
                    binding.bottomNav.visibility = View.GONE
                    binding.drawerLayout.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED)
                }
                R.id.studentDashboardFragment -> {
                    binding.bottomNav.visibility = View.VISIBLE
                    binding.drawerLayout.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED)
                }
                else -> {
                    // Lock/Unlock drawer based on user role when on inner pages
                    val role = viewModel.userRole.value
                    if (role == "admin") {
                        binding.drawerLayout.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED)
                        binding.bottomNav.visibility = View.GONE
                    } else {
                        binding.drawerLayout.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED)
                        binding.bottomNav.visibility = View.VISIBLE
                    }
                }
            }
        }
    }

    private fun updateNavigationStructures(role: String?) {
        val headerView = binding.navigationView.getHeaderView(0)
        val headerTitle = headerView.findViewById<android.widget.TextView>(R.id.navHeaderTitle)
        val headerSubtitle = headerView.findViewById<android.widget.TextView>(R.id.navHeaderSubtitle)

        if (role == "admin") {
            binding.drawerLayout.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED)
            binding.bottomNav.visibility = View.GONE
            headerTitle.text = "Roomies Admin"
            headerSubtitle.text = viewModel.currentUserEmail ?: "admin@roomies.com"
        } else {
            binding.drawerLayout.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED)
            if (viewModel.isLoggedIn()) {
                binding.bottomNav.visibility = View.VISIBLE
                headerTitle.text = "Roomies Student"
                headerSubtitle.text = viewModel.currentUserEmail ?: "student@roomies.com"
            } else {
                binding.bottomNav.visibility = View.GONE
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        return navController.navigateUp(appBarConfiguration) || super.onSupportNavigateUp()
    }
}
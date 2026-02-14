package dev.spikeysanju.expensetracker.view.main

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Spinner
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dev.spikeysanju.expensetracker.services.worker.BackupWorker
import dev.spikeysanju.expensetracker.services.worker.BillReminderWorker
import dev.spikeysanju.expensetracker.services.worker.RecurringWorker
import java.util.concurrent.TimeUnit
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import dev.spikeysanju.expensetracker.R
import dev.spikeysanju.expensetracker.databinding.ActivityMainBinding
import dev.spikeysanju.expensetracker.services.exportcsv.CreateCsvContract
import dev.spikeysanju.expensetracker.services.exportcsv.OpenCsvContract
import dev.spikeysanju.expensetracker.utils.viewState.ExportState
import dev.spikeysanju.expensetracker.viewmodel.AuthViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController
    private val authViewModel: AuthViewModel by viewModels()
    private val transactionViewModel: dev.spikeysanju.expensetracker.view.main.viewmodel.TransactionViewModel by viewModels()

    private val csvCreateRequestLauncher =
        registerForActivityResult(CreateCsvContract()) { uri ->
            if (uri != null) {
                exportCSV(uri)
            } else {
                Snackbar.make(
                    binding.root,
                    getString(R.string.failed_transaction_export),
                    Snackbar.LENGTH_LONG
                ).show()
            }
        }

    private val previewCsvRequestLauncher = registerForActivityResult(OpenCsvContract()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        setupNavigation()
        setupBottomNavigation()
        checkAuthState()
        observeTheme()
        scheduleBackgroundWork()
    }

    private fun observeTheme() {
        lifecycleScope.launch {
            transactionViewModel.getUIMode.collect { isNightMode ->
                val mode = if (isNightMode) {
                    AppCompatDelegate.MODE_NIGHT_YES
                } else {
                    AppCompatDelegate.MODE_NIGHT_NO
                }
                AppCompatDelegate.setDefaultNightMode(mode)
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_ui, menu)

        // Set up filter spinner (Overall / Income / Expense)
        val spinnerItem = menu?.findItem(R.id.spinner)
        val spinner = spinnerItem?.actionView as? Spinner
        if (spinner != null) {
            val adapter = ArrayAdapter.createFromResource(
                this,
                R.array.allFilters,
                R.layout.item_filter_dropdown
            )
            adapter.setDropDownViewResource(R.layout.item_filter_dropdown)
            spinner.adapter = adapter

            spinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: android.widget.AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    when (position) {
                        0 -> transactionViewModel.overall()
                        1 -> transactionViewModel.allIncome()
                        2 -> transactionViewModel.allExpense()
                    }
                }

                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {
                    transactionViewModel.overall()
                }
            }
        }

        // Set up dark mode icon based on current state
        lifecycleScope.launch {
            val isNightMode = transactionViewModel.getUIMode.first()
            menu?.findItem(R.id.action_night_mode)?.apply {
                isChecked = isNightMode
                setIcon(if (isNightMode) R.drawable.ic_night else R.drawable.ic_day)
            }
        }
        
        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu?): Boolean {
        val destinationId = navController.currentDestination?.id
        val showFilterAndExport = destinationId == R.id.historyFragment ||
            destinationId == R.id.dashboardFragment

        menu?.findItem(R.id.spinner)?.isVisible = showFilterAndExport
        menu?.findItem(R.id.action_export)?.isVisible = showFilterAndExport

        val showScan = destinationId == R.id.homeFragment ||
            destinationId == R.id.historyFragment ||
            destinationId == R.id.dashboardFragment
        menu?.findItem(R.id.action_scan_bill)?.isVisible = showScan

        val showAnalytics = destinationId == R.id.homeFragment ||
            destinationId == R.id.historyFragment ||
            destinationId == R.id.dashboardFragment
        menu?.findItem(R.id.action_analytics)?.isVisible = showAnalytics

        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_night_mode -> {
                item.isChecked = !item.isChecked
                transactionViewModel.setDarkMode(item.isChecked)
                item.setIcon(if (item.isChecked) R.drawable.ic_night else R.drawable.ic_day)
                true
            }
            R.id.action_export -> {
                val csvFileName = "expenso_${System.currentTimeMillis()}"
                csvCreateRequestLauncher.launch(csvFileName)
                true
            }
            R.id.action_scan_bill -> {
                navController.navigate(R.id.scanBillFragment)
                true
            }
            R.id.action_analytics -> {
                navController.navigate(R.id.analyticsFragment)
                true
            }
            R.id.action_about -> {
                navController.navigate(R.id.aboutFragment)
                true
            }
            R.id.action_logout -> {
                showLogoutDialog()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showLogoutDialog() {
        AlertDialog.Builder(this)
            .setTitle("Logout")
            .setMessage("Are you sure you want to logout?")
            .setPositiveButton("Yes") { _, _ ->
                authViewModel.logout()
                navController.navigate(R.id.loginFragment)
                // Clear the back stack
                navController.popBackStack(R.id.loginFragment, false)
            }
            .setNegativeButton("No", null)
            .show()
    }

    private fun setupNavigation() {
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment_main) as NavHostFragment
        navController = navHostFragment.navController

        // Hide bottom nav, FAB, and toolbar on auth screens
        navController.addOnDestinationChangedListener { _, destination, _ ->
            when (destination.id) {
                R.id.loginFragment, R.id.signupFragment -> {
                    binding.bottomNav.visibility = View.GONE
                    binding.fabAddExpense.visibility = View.GONE
                    binding.appbar.visibility = View.GONE
                }
                R.id.addTransactionFragment -> {
                    binding.bottomNav.visibility = View.VISIBLE
                    binding.fabAddExpense.visibility = View.GONE
                    binding.appbar.visibility = View.VISIBLE
                    supportActionBar?.title = "Add Transaction"
                }
                R.id.homeFragment -> {
                    binding.bottomNav.visibility = View.VISIBLE
                    binding.fabAddExpense.visibility = View.VISIBLE
                    binding.appbar.visibility = View.VISIBLE
                    supportActionBar?.title = "Expenso"
                }
                R.id.historyFragment -> {
                    binding.bottomNav.visibility = View.VISIBLE
                    binding.fabAddExpense.visibility = View.GONE
                    binding.appbar.visibility = View.VISIBLE
                    supportActionBar?.title = "Transaction History"
                }
                R.id.budgetsFragment -> {
                    binding.bottomNav.visibility = View.VISIBLE
                    binding.fabAddExpense.visibility = View.GONE
                    binding.appbar.visibility = View.VISIBLE
                    supportActionBar?.title = "Budgets"
                }
                R.id.walletsFragment -> {
                    binding.bottomNav.visibility = View.VISIBLE
                    binding.fabAddExpense.visibility = View.GONE
                    binding.appbar.visibility = View.VISIBLE
                    supportActionBar?.title = "Wallets"
                }
                R.id.moreFragment -> {
                    binding.bottomNav.visibility = View.VISIBLE
                    binding.fabAddExpense.visibility = View.GONE
                    binding.appbar.visibility = View.VISIBLE
                    supportActionBar?.title = "More"
                }
                R.id.billsFragment -> {
                    binding.bottomNav.visibility = View.VISIBLE
                    binding.fabAddExpense.visibility = View.GONE
                    binding.appbar.visibility = View.VISIBLE
                    supportActionBar?.title = "Bills"
                }
                R.id.recurringFragment -> {
                    binding.bottomNav.visibility = View.VISIBLE
                    binding.fabAddExpense.visibility = View.GONE
                    binding.appbar.visibility = View.VISIBLE
                    supportActionBar?.title = "Recurring"
                }
                R.id.searchFragment -> {
                    binding.bottomNav.visibility = View.VISIBLE
                    binding.fabAddExpense.visibility = View.GONE
                    binding.appbar.visibility = View.VISIBLE
                    supportActionBar?.title = "Search"
                }
                R.id.backupFragment -> {
                    binding.bottomNav.visibility = View.VISIBLE
                    binding.fabAddExpense.visibility = View.GONE
                    binding.appbar.visibility = View.VISIBLE
                    supportActionBar?.title = "Backup"
                }
                else -> {
                    binding.bottomNav.visibility = View.VISIBLE
                    binding.fabAddExpense.visibility = View.GONE
                    binding.appbar.visibility = View.VISIBLE
                }
            }

            invalidateOptionsMenu()
        }
    }

    private fun setupBottomNavigation() {
        binding.bottomNav.setupWithNavController(navController)

        binding.fabAddExpense.setOnClickListener {
            navController.navigate(R.id.addTransactionFragment)
        }
    }

    private fun checkAuthState() {
        lifecycleScope.launch {
            val userId = authViewModel.currentUserId.first()
            if (userId != null) {
                // User is logged in, navigate to home
                // Use navigate with popUpTo to avoid backstack issues if already at home
                if (navController.currentDestination?.id == R.id.loginFragment) {
                    navController.navigate(R.id.homeFragment)
                }
            }
        }
    }

    private fun exportCSV(csvFileUri: android.net.Uri) {
        transactionViewModel.exportTransactionsToCsv(csvFileUri)
        lifecycleScope.launch {
            transactionViewModel.exportCsvState.collect { state ->
                when (state) {
                    ExportState.Empty -> {
                    }
                    is ExportState.Error -> {
                        Snackbar.make(
                            binding.root,
                            getString(R.string.failed_transaction_export),
                            Snackbar.LENGTH_LONG
                        ).show()
                    }
                    ExportState.Loading -> {
                    }
                    is ExportState.Success -> {
                        Snackbar.make(
                            binding.root,
                            getString(R.string.success_transaction_export),
                            Snackbar.LENGTH_LONG
                        ).setAction(getString(R.string.text_open)) {
                            previewCsvRequestLauncher.launch(state.fileUri)
                        }.show()
                    }
                }
            }
        }
    }

    private fun scheduleBackgroundWork() {
        val workManager = WorkManager.getInstance(this)

        val recurringRequest = PeriodicWorkRequestBuilder<RecurringWorker>(12, TimeUnit.HOURS).build()
        val billsRequest = PeriodicWorkRequestBuilder<BillReminderWorker>(12, TimeUnit.HOURS).build()
        val backupRequest = PeriodicWorkRequestBuilder<BackupWorker>(24, TimeUnit.HOURS).build()

        workManager.enqueueUniquePeriodicWork(
            "recurring_worker",
            ExistingPeriodicWorkPolicy.UPDATE,
            recurringRequest
        )
        workManager.enqueueUniquePeriodicWork(
            "bill_worker",
            ExistingPeriodicWorkPolicy.UPDATE,
            billsRequest
        )
        workManager.enqueueUniquePeriodicWork(
            "backup_worker",
            ExistingPeriodicWorkPolicy.UPDATE,
            backupRequest
        )
    }
}

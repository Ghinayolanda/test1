package com.ghinachaniago0096.medbox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ghinachaniago0096.medbox.ui.screen.addobat.AddObatScreen
import com.ghinachaniago0096.medbox.ui.screen.addobat.AddObatViewModel
import com.ghinachaniago0096.medbox.ui.screen.auth.AuthViewModel
import com.ghinachaniago0096.medbox.ui.screen.auth.LoginScreen
import com.ghinachaniago0096.medbox.ui.screen.dashboard.DashboardScreen
import com.ghinachaniago0096.medbox.ui.screen.dashboard.DashboardViewModel
import com.ghinachaniago0096.medbox.ui.screen.detailobat.DetailObatScreen
import com.ghinachaniago0096.medbox.ui.theme.MedBoxTheme
import com.ghinachaniago0096.medbox.util.AuthUtil

object Routes {
    const val LOGIN       = "login"
    const val DASHBOARD   = "dashboard"
    const val RIWAYAT     = "riwayat"
    const val ADD_OBAT    = "add_obat"
    const val DETAIL_OBAT = "detail_obat/{namaObat}"
    const val EDIT_OBAT   = "edit_obat/{namaObat}"

    fun createEditRoute(namaObat: String) = "edit_obat/$namaObat"
    fun createDetailRoute(namaObat: String) = "detail_obat/$namaObat"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MedBoxTheme {
                MedBoxApp()
            }
        }
    }
}

@Composable
fun MedBoxApp() {
    val navController      = rememberNavController()
    val scope              = rememberCoroutineScope()
    val dashboardViewModel : DashboardViewModel = viewModel()
    val authViewModel      : AuthViewModel = viewModel()

    val userFlow    = remember(scope) { AuthUtil.getUserFlow(scope) }
    val currentUser by userFlow.collectAsState()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val ruteMenuBawah = listOf(Routes.DASHBOARD, Routes.RIWAYAT)

    // Gunakan currentUser dan currentRoute sebagai key agar navigasi dicek ulang saat NavHost siap
    LaunchedEffect(currentUser, currentRoute) {
        if (currentUser == null) {
            if (currentRoute != null && currentRoute != Routes.LOGIN) {
                navController.navigate(Routes.LOGIN) {
                    popUpTo(0) { inclusive = true }
                }
            }
        } else {
            // Jika sudah login tapi masih di layar Login, pindah ke Dashboard
            if (currentRoute == Routes.LOGIN) {
                navController.navigate(Routes.DASHBOARD) {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
    }

    Scaffold(
        bottomBar = {
            if (currentRoute in ruteMenuBawah) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Home, contentDescription = "Beranda") },
                        label = { Text("Beranda") },
                        selected = currentRoute == Routes.DASHBOARD,
                        onClick = {
                            if (currentRoute != Routes.DASHBOARD) {
                                navController.navigate(Routes.DASHBOARD) { popUpTo(Routes.DASHBOARD) { inclusive = false } }
                            }
                        }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.DateRange, contentDescription = "Riwayat") },
                        label = { Text("Riwayat") },
                        selected = currentRoute == Routes.RIWAYAT,
                        onClick = {
                            if (currentRoute != Routes.RIWAYAT) {
                                navController.navigate(Routes.RIWAYAT) { popUpTo(Routes.DASHBOARD) }
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController    = navController,
            startDestination = Routes.LOGIN,
            modifier         = Modifier.padding(innerPadding)
        ) {
            composable(Routes.LOGIN) {
                LoginScreen(
                    viewModel = authViewModel,
                    onLoginDone = {
                        navController.navigate(Routes.DASHBOARD) {
                            popUpTo(Routes.LOGIN) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.DASHBOARD) {
                val user = currentUser
                if (user != null) {
                    DashboardScreen(
                        user = user,
                        viewModel = dashboardViewModel,
                        onTambahObat = { navController.navigate(Routes.ADD_OBAT) },
                        onDetailObat = { namaObat ->
                            navController.navigate(Routes.createDetailRoute(namaObat))
                        }
                    )
                }
            }

            composable(Routes.RIWAYAT) {
                val user = currentUser
                if (user != null) {
                    val riwayatVm: com.ghinachaniago0096.medbox.ui.screen.riwayat.RiwayatViewModel = viewModel()
                    com.ghinachaniago0096.medbox.ui.screen.riwayat.RiwayatScreen(
                        user = user,
                        viewModel = riwayatVm
                    )
                }
            }

            composable(Routes.ADD_OBAT) {
                val user = currentUser
                if (user != null) {
                    val addVm: AddObatViewModel = viewModel()
                    AddObatScreen(
                        user = user,
                        viewModel = addVm,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            composable(Routes.DETAIL_OBAT) { backStackEntry ->
                val user = currentUser
                val namaObat = backStackEntry.arguments?.getString("namaObat") ?: ""

                if (user != null) {
                    val detailVm: com.ghinachaniago0096.medbox.ui.screen.detailobat.DetailObatViewModel = viewModel()

                    DetailObatScreen(
                        namaObat = namaObat,
                        user = user,
                        viewModel = detailVm,
                        onBack = { navController.popBackStack() },
                        onEdit = { navController.navigate(Routes.createEditRoute(namaObat)) },
                        onDelete = {
                            dashboardViewModel.deleteObat(namaObat)
                            navController.popBackStack()
                        }
                    )
                }
            }

            composable(Routes.EDIT_OBAT) { backStackEntry ->
                val user = currentUser
                val namaObat = backStackEntry.arguments?.getString("namaObat") ?: ""

                if (user != null) {
                    val editVm: com.ghinachaniago0096.medbox.ui.screen.editobat.EditObatViewModel = viewModel()

                    com.ghinachaniago0096.medbox.ui.screen.editobat.EditObatScreen(
                        namaObat  = namaObat,
                        user      = user,
                        viewModel = editVm,
                        onBack    = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}

package com.doctorbooking.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.doctorbooking.app.data.remote.FirebaseService
import com.doctorbooking.app.ui.auth.AuthViewModel
import com.doctorbooking.app.ui.auth.LoginScreen
import com.doctorbooking.app.ui.auth.RegisterScreen
import com.doctorbooking.app.ui.auth.RoleSelectionScreen
import com.doctorbooking.app.ui.booking.BookingScreen
import com.doctorbooking.app.ui.booking.BookingViewModel
import com.doctorbooking.app.ui.doctor.DoctorAppointmentsScreen
import com.doctorbooking.app.ui.doctor.DoctorDashboardScreen
import com.doctorbooking.app.ui.doctor.DoctorProfileScreen
import com.doctorbooking.app.ui.doctor.DoctorViewModel
import com.doctorbooking.app.ui.patient.PatientAppointmentsScreen
import com.doctorbooking.app.ui.patient.PatientHomeScreen
import com.doctorbooking.app.ui.patient.PatientProfileScreen
import com.doctorbooking.app.ui.patient.PatientViewModel
import com.doctorbooking.app.ui.patient.DoctorDetailScreen

@Composable
fun NavGraph(
    navController: NavHostController = rememberNavController()
) {
    val firebaseService = remember { FirebaseService() }
    val coroutineScope = rememberCoroutineScope()
    var startDestination by remember { mutableStateOf<Screen>(Screen.Splash) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        if (firebaseService.isLoggedIn()) {
            val userId = firebaseService.getCurrentUserId() ?: ""
            val roleResult = firebaseService.getUserRole(userId)
            startDestination = if (roleResult.isSuccess) {
                if (roleResult.getOrNull() == "doctor") Screen.DoctorDashboard
                else Screen.PatientHome
            } else {
                Screen.RoleSelection
            }
        } else {
            startDestination = Screen.RoleSelection
        }
        isLoading = false
    }

    if (isLoading) return

    NavHost(navController = navController, startDestination = startDestination) {
        composable<Screen.RoleSelection> {
            RoleSelectionScreen(
                onDoctorClick = {
                    navController.navigate(Screen.Login("doctor"))
                },
                onPatientClick = {
                    navController.navigate(Screen.Login("patient"))
                }
            )
        }

        composable<Screen.Login> { backStackEntry ->
            val login = backStackEntry.toRoute<Screen.Login>()
            val viewModel: AuthViewModel = hiltViewModel()
            LoginScreen(
                viewModel = viewModel,
                role = login.role,
                onLoginSuccess = { role ->
                    if (role == "doctor") {
                        navController.navigate(Screen.DoctorDashboard) {
                            popUpTo(Screen.RoleSelection) { inclusive = true }
                        }
                    } else {
                        navController.navigate(Screen.PatientHome) {
                            popUpTo(Screen.RoleSelection) { inclusive = true }
                        }
                    }
                },
                onNavigateToRegister = { role ->
                    navController.navigate(Screen.Register(role))
                }
            )
        }

        composable<Screen.Register> { backStackEntry ->
            val register = backStackEntry.toRoute<Screen.Register>()
            val viewModel: AuthViewModel = hiltViewModel()
            RegisterScreen(
                viewModel = viewModel,
                role = register.role,
                onRegisterSuccess = { role ->
                    if (role == "doctor") {
                        navController.navigate(Screen.DoctorDashboard) {
                            popUpTo(Screen.RoleSelection) { inclusive = true }
                        }
                    } else {
                        navController.navigate(Screen.PatientHome) {
                            popUpTo(Screen.RoleSelection) { inclusive = true }
                        }
                    }
                },
                onNavigateToLogin = {
                    navController.popBackStack()
                }
            )
        }

        composable<Screen.DoctorDashboard> {
            val viewModel: DoctorViewModel = hiltViewModel()
            DoctorDashboardScreen(
                viewModel = viewModel,
                onNavigateToProfile = { navController.navigate(Screen.DoctorProfile) },
                onNavigateToAppointments = { navController.navigate(Screen.DoctorAppointments) },
                onLogout = {
                    coroutineScope.launch {
                        firebaseService.logout()
                        navController.navigate(Screen.RoleSelection) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable<Screen.DoctorProfile> {
            val viewModel: DoctorViewModel = hiltViewModel()
            DoctorProfileScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable<Screen.DoctorAppointments> {
            val viewModel: DoctorViewModel = hiltViewModel()
            DoctorAppointmentsScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable<Screen.PatientHome> {
            val viewModel: PatientViewModel = hiltViewModel()
            PatientHomeScreen(
                viewModel = viewModel,
                onDoctorClick = { doctorId ->
                    navController.navigate(Screen.DoctorDetail(doctorId))
                },
                onNavigateToAppointments = { navController.navigate(Screen.PatientAppointments) },
                onProfileClick = { navController.navigate(Screen.PatientProfile) },
                onLogout = {
                    coroutineScope.launch {
                        firebaseService.logout()
                        navController.navigate(Screen.RoleSelection) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable<Screen.DoctorDetail> { backStackEntry ->
            val doctorDetail = backStackEntry.toRoute<Screen.DoctorDetail>()
            val viewModel: PatientViewModel = hiltViewModel()
            DoctorDetailScreen(
                viewModel = viewModel,
                doctorId = doctorDetail.doctorId,
                onNavigateBack = { navController.popBackStack() },
                onBookAppointment = { doctorId ->
                    navController.navigate(Screen.Booking(doctorId))
                }
            )
        }

        composable<Screen.Booking> { backStackEntry ->
            val booking = backStackEntry.toRoute<Screen.Booking>()
            val viewModel: BookingViewModel = hiltViewModel()
            BookingScreen(
                viewModel = viewModel,
                doctorId = booking.doctorId,
                onNavigateBack = { navController.popBackStack() },
                onBookingSuccess = {
                    navController.navigate(Screen.PatientAppointments) {
                        popUpTo(Screen.PatientHome)
                    }
                }
            )
        }

        composable<Screen.PatientAppointments> {
            val viewModel: PatientViewModel = hiltViewModel()
            PatientAppointmentsScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable<Screen.PatientProfile> {
            val viewModel: PatientViewModel = hiltViewModel()
            PatientProfileScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}

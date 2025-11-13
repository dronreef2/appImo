package com.imobiliario.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.imobiliario.presentation.auth.LoginScreen
import com.imobiliario.presentation.auth.RegisterScreen
import com.imobiliario.presentation.auth.SplashScreen
import com.imovel.app.presentation.screen.PropertyDetailScreen
import com.imovel.app.presentation.screen.PropertyFormScreen
import com.imovel.app.presentation.screen.PropertyListScreen

/**
 * Navegação principal do app usando Navigation Compose
 */
@Composable
fun ImovelNavigation(
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route
    ) {
        // Splash Screen
        composable(Screen.Splash.route) {
            SplashScreen(
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }
        
        // Login Screen
        composable(Screen.Login.route) {
            LoginScreen(
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route)
                },
                onLoginSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }
        
        // Register Screen
        composable(Screen.Register.route) {
            RegisterScreen(
                onNavigateToLogin = {
                    navController.popBackStack()
                },
                onRegisterSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Register.route) { inclusive = true }
                    }
                }
            )
        }
        
        // Home Screen (com Bottom Navigation)
        composable(Screen.Home.route) {
            // TODO: Implementar HomeScreen com Bottom Navigation
            // Temporariamente navegando para PropertyList para demonstração
            PropertyListScreen(navController = navController)
        }
        
        // Property List Screen
        composable(Screen.PropertyList.route) {
            PropertyListScreen(navController = navController)
        }
        
        // Property Detail Screen
        composable(
            route = Screen.PropertyDetail.route,
            arguments = listOf(
                navArgument("propertyId") { type = androidx.navigation.NavType.StringType }
            )
        ) { backStackEntry ->
            val propertyId = backStackEntry.arguments?.getString("propertyId") ?: ""
            PropertyDetailScreen(
                propertyId = propertyId,
                navController = navController
            )
        }
        
        // Property Form Screen (Cadastro/Edição)
        composable(
            route = Screen.PropertyForm.route,
            arguments = listOf(
                navArgument("propertyId") { 
                    type = androidx.navigation.NavType.StringType
                    defaultValue = "new"
                }
            )
        ) { backStackEntry ->
            val propertyId = backStackEntry.arguments?.getString("propertyId")
            PropertyFormScreen(
                propertyId = propertyId,
                navController = navController
            )
        }
        
        // ===== LEADS CRM SCREENS =====
        
        // Lead List Screen
        composable(Screen.LeadList.route) {
            com.imovel.app.presentation.screen.LeadListScreen(navController = navController)
        }
        
        // Lead Detail Screen
        composable(
            route = Screen.LeadDetail.route,
            arguments = listOf(
                navArgument("leadId") { type = androidx.navigation.NavType.StringType }
            )
        ) { backStackEntry ->
            val leadId = backStackEntry.arguments?.getString("leadId") ?: ""
            com.imovel.app.presentation.screen.LeadDetailScreen(
                leadId = leadId,
                navController = navController
            )
        }
        
        // Lead Form Screen (Cadastro/Edição)
        composable(
            route = Screen.LeadForm.route,
            arguments = listOf(
                navArgument("leadId") { 
                    type = androidx.navigation.NavType.StringType
                    defaultValue = "new"
                }
            )
        ) { backStackEntry ->
            val leadId = backStackEntry.arguments?.getString("leadId")?.takeIf { it != "new" }
            com.imovel.app.presentation.screen.LeadFormScreen(
                leadId = leadId,
                navController = navController
            )
        }
    }
}

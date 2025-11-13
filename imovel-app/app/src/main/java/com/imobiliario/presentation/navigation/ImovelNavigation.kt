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
import com.imovel.presentation.screen.OpportunityDetailScreen
import com.imovel.presentation.screen.OpportunityFormScreen
import com.imovel.presentation.screen.OpportunityKanbanScreen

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
        
        // ===== FUNIL DE VENDAS SCREENS =====
        
        // Opportunity Kanban Screen (Tela principal do funil)
        composable(Screen.OpportunityKanban.route) {
            OpportunityKanbanScreen(
                onNavigateToDetail = { opportunityId ->
                    navController.navigate(Screen.OpportunityDetail.createRoute(opportunityId))
                },
                onNavigateToForm = {
                    navController.navigate(Screen.OpportunityForm.createNewRoute())
                },
                onNavigateToReports = {
                    // TODO: Implementar navegação para relatórios
                }
            )
        }
        
        // Opportunity Detail Screen
        composable(
            route = Screen.OpportunityDetail.route,
            arguments = listOf(
                navArgument("opportunityId") { type = androidx.navigation.NavType.StringType }
            )
        ) { backStackEntry ->
            val opportunityId = backStackEntry.arguments?.getString("opportunityId") ?: ""
            OpportunityDetailScreen(
                opportunityId = opportunityId,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToEdit = { editOpportunityId ->
                    navController.navigate(Screen.OpportunityForm.createRoute(editOpportunityId))
                },
                onNavigateToLead = { leadId ->
                    navController.navigate(Screen.LeadDetail.createRoute(leadId))
                },
                onNavigateToProperty = { propertyId ->
                    navController.navigate(Screen.PropertyDetail.createRoute(propertyId))
                }
            )
        }
        
        // Opportunity Form Screen (Cadastro/Edição)
        composable(
            route = Screen.OpportunityForm.route,
            arguments = listOf(
                navArgument("opportunityId") { 
                    type = androidx.navigation.NavType.StringType
                    defaultValue = "new"
                }
            )
        ) { backStackEntry ->
            val opportunityId = backStackEntry.arguments?.getString("opportunityId")?.takeIf { it != "new" }
            OpportunityFormScreen(
                opportunityId = opportunityId,
                onNavigateBack = { navController.popBackStack() },
                onNavigateSuccess = { createdOpportunityId ->
                    navController.navigate(Screen.OpportunityDetail.createRoute(createdOpportunityId)) {
                        popUpTo(Screen.OpportunityForm.route) { inclusive = true }
                    }
                }
            )
        }
    }
}

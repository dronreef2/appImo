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
import com.imobiliario.presentation.screen.HomeScreen
import com.imobiliario.presentation.screen.ProfileScreen
import com.imobiliario.presentation.screen.SettingsScreen
import com.imovel.app.presentation.screen.PropertyDetailScreen
import com.imovel.app.presentation.screen.PropertyFormScreen
import com.imovel.app.presentation.screen.PropertyListScreen
import com.imovel.presentation.screen.OpportunityDetailScreen
import com.imovel.presentation.screen.OpportunityFormScreen
import com.imovel.presentation.screen.OpportunityKanbanScreen

/**
 * Navegação principal do app usando Navigation Compose
 * Inclui Interface Base & Navegação (Fase 1.5)
 */
@Composable
fun ImovelNavigation(
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route
    ) {
        // === AUTH SCREENS ===
        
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
        
        // === DASHBOARD PRINCIPAL (FASE 1.5) ===
        
        // Home Screen (Dashboard Principal com Bottom Navigation)
        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToPropertyList = {
                    navController.navigate(Screen.PropertyList.route)
                },
                onNavigateToLeadList = {
                    navController.navigate(Screen.LeadList.route)
                },
                onNavigateToFunnel = {
                    navController.navigate(Screen.OpportunityKanban.route)
                },
                onNavigateToProfile = {
                    navController.navigate(Screen.Profile.route)
                },
                onNavigateToSettings = {
                    navController.navigate(Screen.Settings.route)
                }
            )
        }
        
        // Profile Screen
        composable(Screen.Profile.route) {
            ProfileScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToSettings = {
                    navController.navigate(Screen.Settings.route)
                }
            )
        }
        
        // Settings Screen
        composable(Screen.Settings.route) {
            SettingsScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
        
        // === PROPERTY MANAGEMENT SCREENS ===
        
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
        
        // === LEAD CRM SCREENS ===
        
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
        
        // === SALES FUNNEL SCREENS ===
        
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
                    navController.navigate(Screen.Reports.route)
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
        
        // === FASE 1.5 - ADDITIONAL NAVIGATION ===
        
        // Quick Actions Screen
        composable(Screen.QuickActions.route) {
            // TODO: Implement QuickActionsScreen
            // Temporarily navigate to home
            navController.navigate(Screen.Home.route) {
                popUpTo(Screen.QuickActions.route) { inclusive = true }
            }
        }
        
        // Tasks Screen
        composable(Screen.Tasks.route) {
            // TODO: Implement TasksScreen
            // Temporarily navigate to home
            navController.navigate(Screen.Home.route) {
                popUpTo(Screen.Tasks.route) { inclusive = true }
            }
        }
        
        // Reports Screen
        composable(Screen.Reports.route) {
            // TODO: Implement ReportsScreen
            // Temporarily navigate to home
            navController.navigate(Screen.Home.route) {
                popUpTo(Screen.Reports.route) { inclusive = true }
            }
        }
        
        // Analytics Screen
        composable(Screen.Analytics.route) {
            // TODO: Implement AnalyticsScreen
            // Temporarily navigate to home
            navController.navigate(Screen.Home.route) {
                popUpTo(Screen.Analytics.route) { inclusive = true }
            }
        }
        
        // Dashboard Filters Screen
        composable(
            route = Screen.DashboardFilters.route,
            arguments = listOf(
                navArgument("filterType") { 
                    type = androidx.navigation.NavType.StringType
                    defaultValue = "general"
                }
            )
        ) { backStackEntry ->
            val filterType = backStackEntry.arguments?.getString("filterType") ?: "general"
            // TODO: Implement DashboardFiltersScreen with filterType parameter
            // Temporarily navigate back
            navController.popBackStack()
        }
    }
}

/**
 * Extensão para navegação com limpeza de pilha
 */
fun NavHostController.navigateWithClearStack(route: String) {
    this.navigate(route) {
        // Limpar toda a pilha de navegação
        popUpTo(0) {
            inclusive = true
        }
    }
}

/**
 * Extensão para navegação com parâmetros
 */
fun NavHostController.navigateWithArgs(route: String, args: Map<String, Any>) {
    var finalRoute = route
    args.forEach { (key, value) ->
        finalRoute = finalRoute.replace("{$key}", value.toString())
    }
    this.navigate(finalRoute)
}

/**
 * Helper para navegação condicional baseada em autenticação
 */
fun NavHostController.navigateBasedOnAuth(isLoggedIn: Boolean) {
    if (isLoggedIn) {
        this.navigateWithClearStack(Screen.Home.route)
    } else {
        this.navigateWithClearStack(Screen.Login.route)
    }
}
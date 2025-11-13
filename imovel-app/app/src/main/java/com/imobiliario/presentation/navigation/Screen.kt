package com.imobiliario.presentation.navigation

/**
 * Rotas de navegação do app
 */
sealed class Screen(val route: String) {
    // Auth
    object Splash : Screen("splash")
    object Login : Screen("login")
    object Register : Screen("register")
    
    // Main
    object Home : Screen("home")
    object Imoveis : Screen("imoveis")
    object ImovelDetail : Screen("imovel_detail/{imovelId}") {
        fun createRoute(imovelId: String) = "imovel_detail/$imovelId"
    }
    object AddImovel : Screen("add_imovel")
    
    object Leads : Screen("leads")
    object LeadDetail : Screen("lead_detail/{leadId}") {
        fun createRoute(leadId: String) = "lead_detail/$leadId"
    }
    object AddLead : Screen("add_lead")
    
    object Funil : Screen("funil")
    object Profile : Screen("profile")
    object Settings : Screen("settings")
}

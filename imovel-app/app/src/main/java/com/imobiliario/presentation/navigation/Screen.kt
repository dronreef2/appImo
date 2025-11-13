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
    object ImovelForm : Screen("imovel_form/{imovelId}") {
        fun createRoute(imovelId: String) = "imovel_form/$imovelId"
        fun createNewRoute() = "imovel_form/new"
    }
    object PropertyList : Screen("property_list")
    object PropertyDetail : Screen("property_detail/{propertyId}") {
        fun createRoute(propertyId: String) = "property_detail/$propertyId"
    }
    object PropertyForm : Screen("property_form/{propertyId}") {
        fun createRoute(propertyId: String) = "property_form/$propertyId"
        fun createNewRoute() = "property_form/new"
    }
    object Leads : Screen("leads")
    object LeadDetail : Screen("lead_detail/{leadId}") {
        fun createRoute(leadId: String) = "lead_detail/$leadId"
    }
    object AddLead : Screen("add_lead")
    
    object Funil : Screen("funil")
    object Profile : Screen("profile")
    object Settings : Screen("settings")
}

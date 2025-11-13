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
    
    // Leads CRM
    object LeadList : Screen("lead_list")
    object LeadDetail : Screen("lead_detail/{leadId}") {
        fun createRoute(leadId: String) = "lead_detail/$leadId"
    }
    object LeadForm : Screen("lead_form/{leadId}") {
        fun createRoute(leadId: String) = "lead_form/$leadId"
        fun createNewRoute() = "lead_form/new"
    }
    object AddLead : Screen("add_lead")
    object Leads : Screen("leads")
    
    // Funil de Vendas (Oportunidades)
    object OpportunityList : Screen("opportunity_list")
    object OpportunityDetail : Screen("opportunity_detail/{opportunityId}") {
        fun createRoute(opportunityId: String) = "opportunity_detail/$opportunityId"
    }
    object OpportunityForm : Screen("opportunity_form/{opportunityId}") {
        fun createRoute(opportunityId: String) = "opportunity_form/$opportunityId"
        fun createNewRoute() = "opportunity_form/new"
    }
    object OpportunityKanban : Screen("opportunity_kanban")
    object Funil : Screen("funil")
    
    // Interface Base & Navegação (Fase 1.5)
    object Profile : Screen("profile")
    object Settings : Screen("settings")
    
    // Quick Actions
    object QuickActions : Screen("quick_actions")
    object Tasks : Screen("tasks")
    object Reports : Screen("reports")
    object Analytics : Screen("analytics")
    
    // Dashboard com filtros
    object DashboardFilters : Screen("dashboard_filters")
}

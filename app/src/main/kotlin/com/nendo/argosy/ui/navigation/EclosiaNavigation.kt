package com.nendo.argosy.ui.navigation

/**
 * Screens that render their own dock must also own its clearance and bottom-edge input.
 * Filtered library routes retain the upstream screen and shared navigation bar.
 */
fun eclosiaBrowserOwnsDock(route: String?, source: String? = null, filters: String? = null): Boolean =
    when (route?.substringBefore('?')) {
        Screen.ROUTE_HOME -> true
        Screen.ROUTE_LIBRARY -> source == null && filters == null
        else -> false
    }

package com.funkick.app.navigation

import androidx.navigation.NavHostController

/** The only way screens move around, so they never hold a NavController. */
class NavActions(private val controller: NavHostController) {
    private fun go(route: Any) = controller.navigate(route) { launchSingleTop = true }
    fun back() { controller.popBackStack() }
    fun plan(id: String, from: String = "link") = go(PlanDetail(id, from))
    fun chat(planId: String) = go(Chat(planId))
    fun manage(planId: String) = go(ManagePlan(planId))
    fun review(planId: String) = go(ReviewCrew(planId))
    fun user(id: String) = go(UserProfile(id))
    fun create(planId: String? = null) = go(Create(planId))
    fun search() = go(Search)
    fun notifications() = go(Notifications)
    fun settings() = go(Settings)
    fun safety() = go(SafetyCentre)
    fun editProfile() = go(EditProfile)

    /** After publishing: replace the create flow with the new plan. */
    fun published(planId: String) {
        controller.popBackStack(Home, inclusive = false)
        go(PlanDetail(planId))
    }
}

package com.funkick.app.navigation

import kotlinx.serialization.Serializable

@Serializable data object Onboarding
@Serializable data object Auth
@Serializable data object Setup
@Serializable data object Home
@Serializable data object Search
@Serializable data class PlanDetail(val id: String, val from: String = "link")
@Serializable data class Create(val planId: String? = null)
@Serializable data class ManagePlan(val id: String)
@Serializable data class Chat(val planId: String)
@Serializable data class ReviewCrew(val planId: String)
@Serializable data class UserProfile(val id: String)
@Serializable data object Notifications
@Serializable data object Settings
@Serializable data object SafetyCentre
@Serializable data object EditProfile

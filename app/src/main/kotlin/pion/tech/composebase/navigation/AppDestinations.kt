package pion.tech.composebase.navigation

import kotlinx.serialization.Serializable

@Serializable
data object SplashDestination

/** Opened from Settings it returns there; in the opening flow it continues to onboarding. */
@Serializable
data class LanguageDestination(val isFromSettings: Boolean = false)

@Serializable
data object OnboardingDestination

/** Opened from Settings it returns there; in the opening flow it continues to Home. */
@Serializable
data class IapDestination(val isFromSettings: Boolean = false)

/** Home of the base. Replace it with the first real screen of the app. */
@Serializable
data object PostsDestination

@Serializable
data class PostDetailDestination(val postId: Int)

@Serializable
data object SettingsDestination

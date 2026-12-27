package pion.tech.composebase.navigation

import kotlinx.serialization.Serializable

@Serializable
data object PostsDestination

@Serializable
data class PostDetailDestination(val postId: Int)

@Serializable
data object SettingsDestination

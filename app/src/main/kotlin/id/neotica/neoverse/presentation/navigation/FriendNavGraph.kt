package id.neotica.neoverse.presentation.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import id.neotica.friend.FriendRoute
import id.neotica.routes.RootScreen
import id.neotica.routes.Screen

fun NavGraphBuilder.friendNavGraph(
    navController: NavController,
    paddingValues: PaddingValues,
) {
    navigation<RootScreen.FriendNav>(
        startDestination = Screen.FriendScreen,
    ) {
        composable<Screen.FriendScreen> {
            FriendRoute(navController, paddingValues)
        }
    }
}

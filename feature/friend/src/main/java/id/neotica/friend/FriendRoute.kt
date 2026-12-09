package id.neotica.friend

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavController
import id.neotica.routes.Screen
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun FriendRoute(
    navController: NavController,
    paddingValues: PaddingValues,
    viewModel: FriendViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.load()
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                FriendEvent.RequireLogin -> navController.navigate(Screen.LoginScreen) {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
                is FriendEvent.OpenConversation -> navController.navigate(
                    Screen.Conversation(
                        conversationId = event.conversation.id,
                        peerUsername = event.conversation.peerUsername,
                    )
                )
            }
        }
    }

    FriendView(
        state = state,
        paddingValues = paddingValues,
        onRetry = viewModel::load,
        onAddDialogOpen = viewModel::onAddDialogOpen,
        onAddDialogDismiss = viewModel::onAddDialogDismiss,
        onAddUsernameChange = viewModel::onAddUsernameChange,
        onSendRequest = viewModel::sendFriendRequest,
        onAccept = viewModel::acceptRequest,
        onDeclineOrCancel = viewModel::declineOrCancelRequest,
        onUnfriend = viewModel::unfriend,
        onStartChat = viewModel::startChat,
        onToastDismissed = viewModel::onToastDismissed,
    )
}

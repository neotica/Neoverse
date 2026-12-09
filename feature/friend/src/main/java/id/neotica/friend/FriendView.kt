package id.neotica.friend

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.painterResource
import id.neotica.domain.model.chat.Friend
import id.neotica.domain.model.chat.FriendRequest
import id.neotica.domain.model.chat.FriendRequestDirection
import id.neotica.res.MR
import id.neotica.ui.shared.components.BasicScaffold
import id.neotica.ui.shared.components.LoadingIndicator
import id.neotica.ui.shared.components.ToastHost
import id.neotica.ui.shared.theme.DarkPrimaryTransparent2
import id.neotica.ui.shared.theme.FontSize
import id.neotica.ui.shared.theme.TransparentText20
import org.jetbrains.compose.ui.tooling.preview.Preview

@Composable
fun FriendView(
    state: FriendState,
    paddingValues: PaddingValues,
    onRetry: () -> Unit,
    onAddDialogOpen: () -> Unit,
    onAddDialogDismiss: () -> Unit,
    onAddUsernameChange: (String) -> Unit,
    onSendRequest: () -> Unit,
    onAccept: (FriendRequest) -> Unit,
    onDeclineOrCancel: (FriendRequest) -> Unit,
    onUnfriend: (Friend) -> Unit,
    onStartChat: (Friend) -> Unit,
    onToastDismissed: () -> Unit,
) {
    BasicScaffold(
        topBarTitle = "Friends",
        paddingValues = paddingValues,
        trailingIcon = {
            IconButton(onClick = onAddDialogOpen) {
                Icon(
                    painter = painterResource(MR.images.ic_add_friend),
                    contentDescription = "Add friend",
                )
            }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            when {
                state.isLoading -> LoadingIndicator()
                state.error != null -> Column(Modifier.padding(16.dp)) {
                    Text(state.error, color = TransparentText20)
                    Text(
                        text = "Tap to retry",
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .clickable { onRetry() },
                    )
                }
                state.friends.isEmpty() && state.requests.isEmpty() -> Text(
                    modifier = Modifier.padding(16.dp),
                    text = "No friends yet. Add someone by exact username.",
                    color = TransparentText20,
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp),
                ) {
                    if (state.requests.isNotEmpty()) {
                        item { SectionHeader("Requests") }
                        items(state.requests, key = { it.id }) { request ->
                            RequestRow(
                                request = request,
                                onAccept = { onAccept(request) },
                                onDeclineOrCancel = { onDeclineOrCancel(request) },
                            )
                        }
                    }
                    if (state.friends.isNotEmpty()) {
                        item { SectionHeader("Friends") }
                        items(state.friends, key = { it.id }) { friend ->
                            FriendRow(
                                friend = friend,
                                onClick = { onStartChat(friend) },
                                onUnfriend = { onUnfriend(friend) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (state.isAddDialogVisible) {
        AddFriendDialog(
            username = state.addUsername,
            isSending = state.isSending,
            onUsernameChange = onAddUsernameChange,
            onSend = onSendRequest,
            onDismiss = onAddDialogDismiss,
        )
    }

    ToastHost(state.toastMessage, onToastDismissed)
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
        text = title,
        fontWeight = FontWeight.Bold,
        fontSize = FontSize.Big,
        color = Color.White,
    )
}

@Composable
private fun RequestRow(
    request: FriendRequest,
    onAccept: () -> Unit,
    onDeclineOrCancel: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = DarkPrimaryTransparent2),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = request.peerUsername.ifBlank { "Unknown" },
                    fontWeight = FontWeight.Bold,
                    fontSize = FontSize.Normal,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (request.direction == FriendRequestDirection.INCOMING) {
                        "Sent you a friend request"
                    } else {
                        "Friend request sent"
                    },
                    fontSize = FontSize.Small,
                    color = TransparentText20,
                )
            }
            Row(horizontalArrangement = Arrangement.End) {
                if (request.direction == FriendRequestDirection.INCOMING) {
                    TextButton(onClick = onAccept) { Text("Accept") }
                    TextButton(onClick = onDeclineOrCancel) { Text("Decline") }
                } else {
                    TextButton(onClick = onDeclineOrCancel) { Text("Cancel") }
                }
            }
        }
    }
}

@Composable
private fun FriendRow(
    friend: Friend,
    onClick: () -> Unit,
    onUnfriend: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = DarkPrimaryTransparent2),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                modifier = Modifier.weight(1f),
                text = friend.username.ifBlank { "Unknown" },
                fontWeight = FontWeight.Bold,
                fontSize = FontSize.Normal,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            TextButton(onClick = onUnfriend) { Text("Unfriend") }
        }
    }
}

@Composable
private fun AddFriendDialog(
    username: String,
    isSending: Boolean,
    onUsernameChange: (String) -> Unit,
    onSend: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add friend") },
        text = {
            OutlinedTextField(
                value = username,
                onValueChange = onUsernameChange,
                label = { Text("Username") },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(
                onClick = onSend,
                enabled = !isSending && username.isNotBlank(),
            ) {
                Text(if (isSending) "Sending..." else "Send")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSending) {
                Text("Cancel")
            }
        },
    )
}

@Preview
@Composable
private fun FriendViewPreview() {
    FriendView(
        state = FriendState(
            friends = listOf(
                Friend(id = "1", username = "jdoe", friendsSince = 1_780_000_000_000),
            ),
            requests = listOf(
                FriendRequest(
                    id = "2",
                    peerId = "3",
                    peerUsername = "alex",
                    direction = FriendRequestDirection.INCOMING,
                    createdAt = 1_780_000_100_000,
                ),
            ),
            isLoading = false,
        ),
        paddingValues = PaddingValues(),
        onRetry = {},
        onAddDialogOpen = {},
        onAddDialogDismiss = {},
        onAddUsernameChange = {},
        onSendRequest = {},
        onAccept = {},
        onDeclineOrCancel = {},
        onUnfriend = {},
        onStartChat = {},
        onToastDismissed = {},
    )
}

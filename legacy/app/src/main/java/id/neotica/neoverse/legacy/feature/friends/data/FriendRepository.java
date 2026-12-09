package id.neotica.neoverse.legacy.feature.friends.data;

import java.util.List;

import id.neotica.neoverse.legacy.model.Friend;
import id.neotica.neoverse.legacy.model.FriendRequest;
import id.neotica.neoverse.legacy.network.ApiResult;

public interface FriendRepository {

    ApiResult<List<Friend>> getFriends();

    ApiResult<List<FriendRequest>> getFriendRequests();

    ApiResult<FriendRequest> sendFriendRequest(String username);

    ApiResult<Friend> acceptFriendRequest(String requestId);

    ApiResult<Void> declineOrCancelFriendRequest(String requestId);

    ApiResult<Void> unfriend(String userId);
}

package id.neotica.neoverse.legacy.feature.friends.domain;

import java.util.ArrayList;
import java.util.List;

import id.neotica.neoverse.legacy.model.Friend;
import id.neotica.neoverse.legacy.model.FriendRequest;

public class FriendsData {

    public final List<FriendRequest> requests;
    public final List<Friend> friends;

    public FriendsData(List<FriendRequest> requests, List<Friend> friends) {
        this.requests = requests == null ? new ArrayList<FriendRequest>() : requests;
        this.friends = friends == null ? new ArrayList<Friend>() : friends;
    }

    public boolean isEmpty() {
        return requests.isEmpty() && friends.isEmpty();
    }
}

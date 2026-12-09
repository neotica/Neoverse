package id.neotica.neoverse.legacy.feature.friends.contract;

public interface AddFriendView {

    void showUsernameError();

    void showMessage(String message);

    void showLoginRequired();

    void finishScreen();
}

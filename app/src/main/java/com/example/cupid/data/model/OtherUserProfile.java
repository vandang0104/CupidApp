package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

/**
 * Hồ sơ người khác (GET /users/{id}) và một kết quả tìm kiếm (GET /users/search).
 * friendStatus quyết định nút kết bạn; matchId khác null là đang match.
 */
public class OtherUserProfile extends UserCard {

    public static final String FRIEND_NONE = "NONE";
    public static final String FRIEND_OUTGOING = "OUTGOING";
    public static final String FRIEND_INCOMING = "INCOMING";
    public static final String FRIEND_FRIENDS = "FRIENDS";

    @SerializedName("username")
    private String username;
    @SerializedName("matchId")
    private String matchId;
    @SerializedName("mySwipe")
    private String mySwipe;
    @SerializedName("friendStatus")
    private String friendStatus;
    @SerializedName("friendshipId")
    private String friendshipId;

    public String getUsername() { return username; }
    public String getMatchId() { return matchId; }
    public String getMySwipe() { return mySwipe; }
    public String getFriendStatus() { return friendStatus == null ? FRIEND_NONE : friendStatus; }
    public String getFriendshipId() { return friendshipId; }

    /** Cập nhật tại chỗ sau khi bấm nút kết bạn. */
    public void setFriendship(String friendStatus, String friendshipId) {
        this.friendStatus = friendStatus;
        this.friendshipId = friendshipId;
    }

    /** Luật chat: đang match hoặc là bạn bè. */
    public boolean canChat() {
        return matchId != null || FRIEND_FRIENDS.equals(getFriendStatus());
    }
}

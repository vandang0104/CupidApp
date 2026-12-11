package com.example.cupid.data.model;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/** Một cuộc gọi (android-video-call.md). {@code peer} là người kia nhìn từ phía mình, có thể null. */
public class CallInfo {

    public static final String TYPE_VIDEO = "VIDEO";
    public static final String TYPE_AUDIO = "AUDIO";

    public static final String STATUS_RINGING = "RINGING";
    public static final String STATUS_ACCEPTED = "ACCEPTED";
    public static final String STATUS_ENDED = "ENDED";

    public static final String REASON_HANGUP = "HANGUP";
    public static final String REASON_DISCONNECTED = "DISCONNECTED";
    public static final String REASON_BLOCKED = "BLOCKED";
    public static final String REASON_LOCKED = "LOCKED";

    @SerializedName("id")
    private String id;
    @SerializedName("type")
    private String type;
    @SerializedName("status")
    private String status;
    @SerializedName("callerId")
    private String callerId;
    @SerializedName("calleeId")
    private String calleeId;
    @SerializedName("createdAt")
    private String createdAt;
    @SerializedName("acceptedAt")
    private String acceptedAt;
    @SerializedName("endedAt")
    private String endedAt;
    @SerializedName("endedReason")
    private String endedReason;
    @SerializedName("peer")
    private UserCard peer;

    public String getId() { return id; }
    public String getType() { return type; }
    public String getStatus() { return status; }
    public String getCallerId() { return callerId; }
    public String getCalleeId() { return calleeId; }
    public String getCreatedAt() { return createdAt; }
    @Nullable public String getAcceptedAt() { return acceptedAt; }
    @Nullable public String getEndedAt() { return endedAt; }
    @Nullable public String getEndedReason() { return endedReason; }
    @Nullable public UserCard getPeer() { return peer; }

    /** Bỏ trống type thì server mặc định là gọi video. */
    public boolean isVideo() {
        return !TYPE_AUDIO.equals(type);
    }

    public boolean isRinging() {
        return STATUS_RINGING.equals(status);
    }

    public boolean isAccepted() {
        return STATUS_ACCEPTED.equals(status);
    }

    /**
     * Mình là người nhận? {@code peer} là người kia nên nếu peer là người gọi thì mình là người nhận. Khi
     * không có peer thì so với id của mình (nếu biết).
     */
    public boolean isIncomingFor(@Nullable String myId) {
        if (peer != null && peer.getId() != null) {
            return peer.getId().equals(callerId);
        }
        return myId != null && myId.equals(calleeId);
    }

    @Nullable
    public String getPeerName() {
        return peer == null ? null : peer.getDisplayName();
    }

    @Nullable
    public String getPeerPhotoUrl() {
        return peer == null ? null : peer.getMainPhotoUrl();
    }
}

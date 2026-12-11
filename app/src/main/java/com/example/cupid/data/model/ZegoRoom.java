package com.example.cupid.data.model;


import com.google.gson.annotations.SerializedName;

/**
 * Vé vào phòng ZEGOCLOUD do backend cấp khi tạo cuộc gọi hoặc bấm nghe: đưa thẳng vào UIKit. Token
 * (Token04, server ký bằng ServerSecret) sống {@code expiresIn} giây. App không chứa AppSign hay ServerSecret.
 */
public class ZegoRoom {

    @SerializedName("appId")
    private long appId;
    @SerializedName("token")
    private String token;
    @SerializedName("roomId")
    private String roomId;
    @SerializedName("userId")
    private String userId;
    @SerializedName("userName")
    private String userName;
    @SerializedName("expiresIn")
    private int expiresIn;

    public long getAppId() { return appId; }
    public String getToken() { return token; }
    public String getRoomId() { return roomId; }
    public String getUserId() { return userId; }
    public String getUserName() { return userName; }
    public int getExpiresIn() { return expiresIn; }
}

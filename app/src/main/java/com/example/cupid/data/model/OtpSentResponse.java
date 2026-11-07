package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

/** Kết quả gửi mã OTP: thời hạn mã và số giây phải chờ trước khi được gửi lại. */
public class OtpSentResponse {

    @SerializedName("expiresIn")
    private int expiresIn;

    @SerializedName("resendAfter")
    private int resendAfter;

    public int getExpiresIn() {
        return expiresIn;
    }

    public int getResendAfter() {
        return resendAfter;
    }
}

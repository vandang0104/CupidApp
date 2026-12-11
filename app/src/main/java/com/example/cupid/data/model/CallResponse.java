package com.example.cupid.data.model;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Kết quả các API cuộc gọi và payload sự kiện socket {@code call:*}: luôn có {@code call} (trừ
 * GET /calls/current khi không có cuộc gọi), có {@code zego} khi tạo cuộc gọi, bấm nghe, hoặc cuộc gọi
 * hiện tại đã ACCEPTED.
 */
public class CallResponse {

    @SerializedName("call")
    private CallInfo call;
    @SerializedName("zego")
    private ZegoRoom zego;

    @Nullable public CallInfo getCall() { return call; }
    @Nullable public ZegoRoom getZego() { return zego; }
}

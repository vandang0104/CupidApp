package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

/** Kết quả thả / bỏ cảm xúc: cập nhật tại chỗ, không cần tải lại feed. */
public class ReactionSummary {

    @SerializedName("reactions")
    private java.util.Map<String, Integer> reactions;

    @SerializedName("reactionCount")
    private int reactionCount;

    @SerializedName("myReaction")
    private String myReaction;

    public java.util.Map<String, Integer> getReactions() { return reactions; }
    public int getReactionCount() { return reactionCount; }
    public String getMyReaction() { return myReaction; }
}

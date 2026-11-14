package com.example.cupid.data.model;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.List;
import java.util.Map;

/** Bài viết. content có thể null (chỉ ảnh), images có thể rỗng (chỉ chữ). */
public class Post {

    public static final String[] REACTION_TYPES = {"LIKE", "LOVE", "HAHA", "WOW", "SAD", "ANGRY"};

    @SerializedName("id")
    private String id;
    @SerializedName("author")
    private UserCard author;
    @SerializedName("content")
    private String content;
    @SerializedName("images")
    private List<Image> images;
    @SerializedName("reactions")
    private Map<String, Integer> reactions;
    @SerializedName("reactionCount")
    private int reactionCount;
    @SerializedName("myReaction")
    private String myReaction;
    @SerializedName("commentCount")
    private int commentCount;
    @SerializedName("createdAt")
    private String createdAt;

    public String getId() { return id; }
    public UserCard getAuthor() { return author; }
    @Nullable public String getContent() { return content; }
    public List<Image> getImages() { return images; }
    public Map<String, Integer> getReactions() { return reactions; }
    public int getReactionCount() { return reactionCount; }
    @Nullable public String getMyReaction() { return myReaction; }
    public int getCommentCount() { return commentCount; }
    public String getCreatedAt() { return createdAt; }

    /** Cập nhật tại chỗ từ kết quả thả / bỏ cảm xúc. */
    public void applyReaction(ReactionSummary summary) {
        reactions = summary.getReactions();
        reactionCount = summary.getReactionCount();
        myReaction = summary.getMyReaction();
    }

    public void setCommentCount(int commentCount) {
        this.commentCount = commentCount;
    }

    public static class Image {
        @SerializedName("id")
        private String id;
        @SerializedName("url")
        private String url;
        @SerializedName("position")
        private int position;

        public String getId() { return id; }
        public String getUrl() { return url; }
        public int getPosition() { return position; }
    }
}

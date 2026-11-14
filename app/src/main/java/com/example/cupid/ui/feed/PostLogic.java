package com.example.cupid.ui.feed;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.cupid.data.model.Post;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Quy tắc của Bảng tin không phụ thuộc Android để test được. */
public final class PostLogic {

    public static final String DEFAULT_REACTION = "LIKE";

    private PostLogic() {
    }

    /**
     * Cảm xúc cần gửi khi bấm: bấm nhanh nút tim thì thả LIKE hoặc bỏ cảm xúc đang có; chọn trong bảng
     * thì đổi sang loại đó, chọn lại đúng loại đang có thì bỏ. Trả về null nghĩa là DELETE /reaction.
     */
    @Nullable
    public static String nextReaction(@Nullable String mine, @Nullable String chosen) {
        if (chosen == null) {
            return mine == null ? DEFAULT_REACTION : null;
        }
        return chosen.equals(mine) ? null : chosen;
    }

    /** Tối đa {@code max} loại cảm xúc nhiều nhất (có ít nhất 1 lượt), theo thứ tự REACTION_TYPES khi bằng nhau. */
    @NonNull
    public static List<String> topReactions(@Nullable Map<String, Integer> reactions, int max) {
        List<String> types = new ArrayList<>();
        if (reactions == null) {
            return types;
        }
        for (String type : Post.REACTION_TYPES) {
            Integer count = reactions.get(type);
            if (count != null && count > 0) {
                types.add(type);
            }
        }
        // Sắp xếp ổn định: nhiều trước, bằng nhau giữ thứ tự REACTION_TYPES.
        types.sort((a, b) -> reactions.get(b) - reactions.get(a));
        return types.size() > max ? new ArrayList<>(types.subList(0, max)) : types;
    }

    /** Ghép trang tiếp theo của feed: bỏ bài đã có (bài mới đăng chen vào làm lệch trang). */
    public static int appendPage(@NonNull List<Post> posts, @NonNull Collection<Post> page) {
        int added = 0;
        for (Post post : page) {
            if (indexOf(posts, post.getId()) < 0) {
                posts.add(post);
                added++;
            }
        }
        return added;
    }

    /** Thay bài đã đổi (cảm xúc, số bình luận) hoặc xóa nếu {@code updated} là null. Trả về true nếu có bài đó. */
    public static boolean replace(@NonNull List<Post> posts, @NonNull String postId, @Nullable Post updated) {
        int index = indexOf(posts, postId);
        if (index < 0) {
            return false;
        }
        if (updated == null) {
            posts.remove(index);
        } else {
            posts.set(index, updated);
        }
        return true;
    }

    public static int indexOf(@NonNull List<Post> posts, @NonNull String postId) {
        for (int i = 0; i < posts.size(); i++) {
            if (posts.get(i).getId().equals(postId)) {
                return i;
            }
        }
        return -1;
    }

    /** Tab "Bạn bè": chỉ bài của bạn bè (feed gồm cả bài của tôi và người đang ghép đôi). */
    @NonNull
    public static List<Post> byAuthors(@NonNull List<Post> posts, @NonNull Collection<String> authorIds) {
        List<Post> result = new ArrayList<>();
        for (Post post : posts) {
            if (post.getAuthor() != null && authorIds.contains(post.getAuthor().getId())) {
                result.add(post);
            }
        }
        return result;
    }
}

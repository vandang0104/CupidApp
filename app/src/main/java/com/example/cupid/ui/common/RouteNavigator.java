package com.example.cupid.ui.common;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.push.PushRoute;
import com.example.cupid.ui.chat.ChatFragment;
import com.example.cupid.ui.feed.CommentsFragment;
import com.example.cupid.ui.home.HomeFragment;
import com.example.cupid.ui.user.UserProfileFragment;

/** Mở màn tương ứng với một push hoặc một dòng ở màn Thông báo. */
public final class RouteNavigator {

    /** Push bấm lúc app chưa vào được Khám phá (đang ở màn chờ, đăng nhập): mở khi Home sẵn sàng. */
    @Nullable
    private static volatile PushRoute pending;

    private RouteNavigator() {
    }

    public static void setPending(@NonNull PushRoute route) {
        pending = route.getTarget() == PushRoute.Target.NONE ? null : route;
    }

    @Nullable
    public static PushRoute takePending() {
        PushRoute route = pending;
        pending = null;
        return route;
    }

    public static void clearPending() {
        pending = null;
    }

    public static void open(@NonNull Fragment from, @NonNull PushRoute route) {
        NavController nav = NavHostFragment.findNavController(from);
        String id = route.getId();
        switch (route.getTarget()) {
            case CHAT:
                nav.navigate(R.id.action_global_chat, ChatFragment.args(id));
                break;
            case USER_PROFILE:
                nav.navigate(R.id.action_global_userProfile, UserProfileFragment.args(id));
                break;
            case POST:
                nav.navigate(R.id.commentsFragment, CommentsFragment.args(id));
                break;
            case MATCHES:
                openTab(from, nav, R.id.tab_matches);
                break;
            case LIKES:
                nav.navigate(R.id.action_global_likesReceived);
                break;
            case FRIENDS:
                openTab(from, nav, R.id.tab_friends);
                break;
            case NONE:
                break;
        }
    }

    /** Ghép đôi và Bạn bè là tab của Home: đang ở Home thì đổi tab, không thì quay về Home rồi đổi. */
    private static void openTab(Fragment from, NavController nav, int tabId) {
        Fragment home = from;
        while (home != null && !(home instanceof HomeFragment)) {
            home = home.getParentFragment();
        }
        if (home != null) {
            ((HomeFragment) home).selectTab(tabId);
            return;
        }
        HomeFragment.requestTab(tabId);
        nav.popBackStack(R.id.homeFragment, false);
    }
}

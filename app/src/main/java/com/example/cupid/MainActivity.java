package com.example.cupid;

import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.call.CallActivity;
import com.example.cupid.call.CallMonitor;
import com.example.cupid.data.realtime.RealtimeClient;
import com.example.cupid.push.CupidMessagingService;
import com.example.cupid.push.PushRoute;
import com.example.cupid.ui.common.AccountLockedDialog;
import com.example.cupid.ui.common.RouteNavigator;
import com.example.cupid.ui.common.Session;
import com.example.cupid.ui.home.HomeFragment;

import java.util.HashMap;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Every screen has a light background, so keep dark system bar icons in both themes.
        SystemBarStyle lightBars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT);
        EdgeToEdge.enable(this, lightBars, lightBars);
        setContentView(R.layout.activity_main);
        CupidMessagingService.createChannel(this);
        CallMonitor.install(this);

        NavHostFragment host =
                (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.nav_host);
        Session.endedEvents().observe(this, event -> {
            Session.End end = Session.consumeEnd();
            if (end == null) {
                return;
            }
            if (end.locked) {
                AccountLockedDialog.show(this, end.reason);
            } else {
                Toast.makeText(this, R.string.session_expired, Toast.LENGTH_LONG).show();
            }
            NavController nav = host.getNavController();
            NavDestination current = nav.getCurrentDestination();
            if (current == null || current.getId() != R.id.loginFragment) {
                nav.navigate(R.id.action_global_login);
            }
        });
        host.getNavController().addOnDestinationChangedListener((controller, destination, arguments) ->
                setRequestedOrientation(isPortraitOnly(destination.getId())
                        ? ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        : ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED));
        if (savedInstanceState == null) {
            // Mở app bằng cách bấm push: màn chờ chuyển vào Home rồi Home mở đúng màn.
            RouteNavigator.setPending(routeOf(getIntent()));
            openCallFromPush(getIntent());
        }
    }

    /** Chỉ giữ socket khi app đang hiện; ở nền thì server gửi push tin nhắn thay vì socket. */
    @Override
    protected void onStart() {
        super.onStart();
        RealtimeClient.connect(this);
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (!isChangingConfigurations()) {
            RealtimeClient.pause();
        }
    }

    /** Bấm push khi app đang chạy. */
    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        if (openCallFromPush(intent)) {
            return;
        }
        PushRoute route = routeOf(intent);
        if (route.getTarget() == PushRoute.Target.NONE) {
            return;
        }
        RouteNavigator.setPending(route);
        NavHostFragment host =
                (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.nav_host);
        if (host == null) {
            return;
        }
        Fragment current = host.getChildFragmentManager().getPrimaryNavigationFragment();
        if (current instanceof HomeFragment && current.isResumed()) {
            PushRoute now = RouteNavigator.takePending();
            if (now != null) {
                RouteNavigator.open(current, now);
            }
            return;
        }
        NavController nav = host.getNavController();
        try {
            nav.getBackStackEntry(R.id.homeFragment);
            nav.popBackStack(R.id.homeFragment, false); // Home resume lại và mở màn của push.
        } catch (IllegalArgumentException notLoggedIn) {
            // Chưa vào Home (đang đăng nhập): giữ lại, vào Home sẽ mở.
        }
    }

    /**
     * Chạm push INCOMING_CALL khi app ở nền (hệ thống tự hiện push và mở MainActivity): mở màn Cuộc gọi
     * đến, màn đó tự hỏi server xem cuộc gọi còn đổ chuông không.
     */
    private boolean openCallFromPush(@Nullable Intent intent) {
        if (intent == null || intent.getExtras() == null
                || (intent.getFlags() & Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0
                || !PushRoute.TYPE_INCOMING_CALL.equals(intent.getExtras().getString("type"))) {
            return false;
        }
        CallActivity.openFromPush(this, intent.getExtras().getString("callId"));
        return true;
    }

    @NonNull
    private static PushRoute routeOf(@Nullable Intent intent) {
        if (intent == null || intent.getExtras() == null) {
            return PushRoute.NONE;
        }
        Map<String, String> data = new HashMap<>();
        for (String key : PushRoute.DATA_KEYS) {
            String value = intent.getExtras().getString(key);
            if (value != null) {
                data.put(key, value);
            }
        }
        return PushRoute.of(data);
    }

    /** The five home tabs stay upright; every other screen can rotate. */
    private static boolean isPortraitOnly(int destinationId) {
        return destinationId == R.id.homeFragment;
    }
}

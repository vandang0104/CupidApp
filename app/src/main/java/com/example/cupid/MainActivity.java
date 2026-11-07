package com.example.cupid;

import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.ui.common.Session;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Every screen has a light background, so keep dark system bar icons in both themes.
        SystemBarStyle lightBars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT);
        EdgeToEdge.enable(this, lightBars, lightBars);
        setContentView(R.layout.activity_main);

        NavHostFragment host =
                (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.nav_host);
        Session.expiredEvents().observe(this, event -> {
            if (Session.consumeExpired()) {
                Toast.makeText(this, R.string.session_expired, Toast.LENGTH_LONG).show();
                host.getNavController().navigate(R.id.action_global_login);
            }
        });
        host.getNavController().addOnDestinationChangedListener((controller, destination, arguments) ->
                setRequestedOrientation(isPortraitOnly(destination.getId())
                        ? ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        : ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED));
    }

    /** The five home tabs and the video call stay upright; every other screen can rotate. */
    private static boolean isPortraitOnly(int destinationId) {
        return destinationId == R.id.homeFragment || destinationId == R.id.videoCallFragment;
    }
}

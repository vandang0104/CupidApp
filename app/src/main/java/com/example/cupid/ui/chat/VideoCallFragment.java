package com.example.cupid.ui.chat;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.databinding.FragmentVideoCallBinding;

/** 8.2 Cuộc gọi Video — Màn hình cuộc gọi video với Thảo Linh. */
public class VideoCallFragment extends Fragment {

    private FragmentVideoCallBinding binding;
    private boolean isMutedMic = false;
    private boolean isMutedCam = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentVideoCallBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        // The video fills the whole screen, so only the overlays move below the status bar.
        int headerTop = ((ViewGroup.MarginLayoutParams) binding.headerInfo.getLayoutParams()).topMargin;
        int pipTop = ((ViewGroup.MarginLayoutParams) binding.pipContainer.getLayoutParams()).topMargin;
        ViewCompat.setOnApplyWindowInsetsListener(binding.root, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            setTopMargin(binding.headerInfo, headerTop + bars.top);
            setTopMargin(binding.pipContainer, pipTop + bars.top);
            return windowInsets;
        });

        // Nút Kết thúc cuộc gọi -> Quay lại màn hình Trò chuyện
        binding.btnEndCall.setOnClickListener(v -> {
            Toast.makeText(requireContext(), "Cuộc gọi đã kết thúc", Toast.LENGTH_SHORT).show();
            NavHostFragment.findNavController(this).popBackStack();
        });

        // Nút Tắt mic
        binding.btnMuteMic.setOnClickListener(v -> {
            isMutedMic = !isMutedMic;
            Toast.makeText(requireContext(), isMutedMic ? "Đã tắt mic" : "Đã bật mic", Toast.LENGTH_SHORT).show();
        });

        // Nút Tắt camera
        binding.btnMuteCam.setOnClickListener(v -> {
            isMutedCam = !isMutedCam;
            Toast.makeText(requireContext(), isMutedCam ? "Đã tắt camera" : "Đã bật camera", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        setLightStatusBar(false);
    }

    @Override
    public void onPause() {
        super.onPause();
        setLightStatusBar(true);
    }

    /** Every other screen is light; here the status bar sits on the dark video and needs white icons. */
    private void setLightStatusBar(boolean light) {
        WindowCompat.getInsetsController(requireActivity().getWindow(), binding.getRoot())
                .setAppearanceLightStatusBars(light);
    }

    private static void setTopMargin(View view, int top) {
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
        params.topMargin = top;
        view.setLayoutParams(params);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
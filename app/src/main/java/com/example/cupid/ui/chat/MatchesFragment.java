package com.example.cupid.ui.chat;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.databinding.FragmentMatchesBinding;
import com.example.cupid.ui.common.SystemBars;
import com.google.android.material.snackbar.Snackbar;

/** 8. Ghép đôi — Màn hình danh sách người muốn ghép đôi và các cuộc trò chuyện. */
public class MatchesFragment extends Fragment {

    private FragmentMatchesBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentMatchesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SystemBars.applyPadding(binding.root, true, false);

        // Click "Đồng ý" -> Chuyển sang màn hình Trò chuyện chi tiết
        binding.acceptBtn.setOnClickListener(v -> navigateToChat());

        // Click "Bỏ qua" -> Ẩn thẻ ghép đôi
        binding.skipBtn.setOnClickListener(v -> binding.matchRequestCard.setVisibility(View.GONE));

        // Click các cuộc trò chuyện -> Chuyển sang màn hình Trò chuyện chi tiết
        binding.chatItem1.setOnClickListener(v -> navigateToChat());
        binding.chatItem2.setOnClickListener(v -> navigateToChat());
        binding.chatItem3.setOnClickListener(v -> navigateToChat());

        binding.notifications.setOnClickListener(v ->
                Snackbar.make(binding.getRoot(), R.string.feature_coming_soon, Snackbar.LENGTH_SHORT).show()
        );
    }

    private void navigateToChat() {
        try {
            NavHostFragment.findNavController(this).navigate(R.id.action_home_to_chat);
        } catch (Exception ignored) {
            try {
                NavHostFragment.findNavController(requireParentFragment()).navigate(R.id.action_home_to_chat);
            } catch (Exception e) {
                // Fallback safe
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
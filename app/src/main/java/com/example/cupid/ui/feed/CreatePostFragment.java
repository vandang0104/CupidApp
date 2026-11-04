package com.example.cupid.ui.feed;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.databinding.FragmentCreatePostBinding;
import com.example.cupid.ui.common.SystemBars;
import com.google.android.material.snackbar.Snackbar;

/** 7.1 Đăng bài — Màn hình tạo và đăng bài viết mới. */
public class CreatePostFragment extends Fragment {

    private FragmentCreatePostBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentCreatePostBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SystemBars.applyPadding(binding.root, true, false);

        binding.back.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());

        // Dynamic character counter
        binding.postInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                int length = s != null ? s.length() : 0;
                binding.charCounter.setText(getString(R.string.post_char_count, length));
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Initialize character count
        int initLength = binding.postInput.getText() != null ? binding.postInput.getText().length() : 0;
        binding.charCounter.setText(getString(R.string.post_char_count, initLength));

        // Save draft
        binding.draftBtn.setOnClickListener(v -> {
            Toast.makeText(requireContext(), R.string.post_draft_toast, Toast.LENGTH_SHORT).show();
            NavHostFragment.findNavController(this).popBackStack();
        });

        // Privacy pill click
        binding.privacySelector.setOnClickListener(v ->
                Snackbar.make(binding.getRoot(), R.string.feature_coming_soon, Snackbar.LENGTH_SHORT).show()
        );

        // Add photo card click
        binding.addPhotoCard.setOnClickListener(v ->
                Snackbar.make(binding.getRoot(), R.string.feature_coming_soon, Snackbar.LENGTH_SHORT).show()
        );

        // Submit post
        binding.submitPostBtn.setOnClickListener(v -> {
            String content = binding.postInput.getText() != null ? binding.postInput.getText().toString().trim() : "";
            if (content.isEmpty()) {
                Toast.makeText(requireContext(), R.string.post_input_hint, Toast.LENGTH_SHORT).show();
                return;
            }
            Toast.makeText(requireContext(), R.string.post_success_toast, Toast.LENGTH_SHORT).show();
            NavHostFragment.findNavController(this).popBackStack();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
package com.example.cupid.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.databinding.FragmentSuccessBinding;
import com.example.cupid.ui.common.SystemBars;

/** 2.3 Thông báo thành công */
public class RegisterSuccessFragment extends Fragment {

    private FragmentSuccessBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSuccessBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SystemBars.applyPadding(binding.content, true, true);
        binding.title.setText(R.string.register_success_title);
        binding.caption.setText(R.string.register_success_caption);
        binding.action.setText(R.string.register_success_action);
        binding.action.setOnClickListener(v -> NavHostFragment.findNavController(this)
                .navigate(R.id.action_registerSuccess_to_birthday));
        SuccessAnimation.play(binding.check);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

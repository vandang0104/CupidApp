package com.example.cupid.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;

import com.example.cupid.databinding.FragmentComingSoonBinding;
import com.example.cupid.ui.common.SystemBars;

/** Tabs whose screens are not built yet (Bạn bè, Bảng tin, Ghép đôi). */
public class ComingSoonFragment extends Fragment {

    private static final String ARG_TITLE = "title";

    public static ComingSoonFragment newInstance(@StringRes int title) {
        ComingSoonFragment fragment = new ComingSoonFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_TITLE, title);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        FragmentComingSoonBinding binding = FragmentComingSoonBinding.inflate(inflater, container, false);
        binding.title.setText(requireArguments().getInt(ARG_TITLE));
        SystemBars.applyPadding(binding.root, true, false);
        return binding.getRoot();
    }
}

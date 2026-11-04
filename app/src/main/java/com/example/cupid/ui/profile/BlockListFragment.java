package com.example.cupid.ui.profile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.databinding.FragmentBlockListBinding;
import com.example.cupid.ui.common.SystemBars;

/** 10.2c Danh sách chặn — Màn hình quản lý người dùng đã bị chặn. */
public class BlockListFragment extends Fragment {

    private FragmentBlockListBinding binding;
    private int blockedCount = 4;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentBlockListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SystemBars.applyPadding(binding.root, true, false);

        binding.back.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());

        binding.unblockBtn1.setOnClickListener(v -> unblockUser(binding.blockedItem1, "Minh Khôi"));
        binding.unblockBtn2.setOnClickListener(v -> unblockUser(binding.blockedItem2, "Hoàng Nam"));
        binding.unblockBtn3.setOnClickListener(v -> unblockUser(binding.blockedItem3, "Bảo Trân"));
        binding.unblockBtn4.setOnClickListener(v -> unblockUser(binding.blockedItem4, "Gia Huy"));
    }

    private void unblockUser(View itemRow, String userName) {
        if (itemRow != null) {
            itemRow.setVisibility(View.GONE);
            blockedCount--;
            if (blockedCount < 0) blockedCount = 0;
            binding.blockedCountHeader.setText(getString(R.string.block_list_header, blockedCount));
            Toast.makeText(requireContext(), getString(R.string.block_list_unblocked_toast, userName), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
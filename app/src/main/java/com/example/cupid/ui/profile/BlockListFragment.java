package com.example.cupid.ui.profile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiCallback;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.model.BlockItem;
import com.example.cupid.data.model.Page;
import com.example.cupid.data.model.UserCard;
import com.example.cupid.databinding.FragmentBlockListBinding;
import com.example.cupid.databinding.ItemPersonActionBinding;
import com.example.cupid.ui.common.Images;
import com.example.cupid.ui.common.SystemBars;
import com.example.cupid.ui.common.TimeFormat;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

/** 10.2c Danh sách chặn — GET /blocks, bỏ chặn bằng DELETE /blocks/{userId}. */
public class BlockListFragment extends Fragment {

    private FragmentBlockListBinding binding;
    private final List<BlockItem> blocked = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentBlockListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SystemBars.applyPadding(binding.root, true, true);
        binding.back.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
        load();
    }

    private void load() {
        ApiClient.getApiService(requireContext()).getBlocks().enqueue(new ApiCallback<Page<BlockItem>>(this) {
            @Override
            protected void onSuccess(@Nullable Page<BlockItem> page) {
                blocked.clear();
                if (page != null) {
                    blocked.addAll(page.getItems());
                }
                render();
            }

            @Override
            protected void onError(@NonNull ApiError error) {
                binding.emptyText.setVisibility(View.VISIBLE);
                binding.emptyText.setText(error.getMessage());
            }
        });
    }

    private void render() {
        binding.blockedCountHeader.setText(getString(R.string.block_list_header, blocked.size()));
        binding.blockedListContainer.removeAllViews();
        binding.blockedListContainer.setVisibility(blocked.isEmpty() ? View.GONE : View.VISIBLE);
        binding.emptyText.setVisibility(blocked.isEmpty() ? View.VISIBLE : View.GONE);
        binding.emptyText.setText(R.string.block_list_empty);
        for (BlockItem item : blocked) {
            UserCard user = item.getUser();
            ItemPersonActionBinding row = ItemPersonActionBinding.inflate(getLayoutInflater(),
                    binding.blockedListContainer, false);
            Images.load(row.avatar, user.getMainPhotoUrl());
            row.name.setText(user.getAge() == null ? user.getDisplayName()
                    : getString(R.string.profile_name_age, user.getDisplayName(), user.getAge()));
            row.subtitle.setText(getString(R.string.block_list_since, TimeFormat.agoInSentence(item.getCreatedAt())));
            row.action.setText(R.string.block_list_unblock);
            row.action.setOnClickListener(v -> unblock(item, row));
            binding.blockedListContainer.addView(row.getRoot());
        }
    }

    private void unblock(BlockItem item, ItemPersonActionBinding row) {
        row.action.setEnabled(false);
        String name = item.getUser().getDisplayName();
        ApiClient.getApiService(requireContext()).unblock(item.getUser().getId())
                .enqueue(new ApiCallback<Void>(this) {
                    @Override
                    protected void onSuccess(@Nullable Void nothing) {
                        blocked.remove(item);
                        render();
                        Snackbar.make(binding.getRoot(), getString(R.string.block_list_unblocked_toast, name),
                                Snackbar.LENGTH_SHORT).show();
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        if (error.is("BLOCK_NOT_FOUND")) {
                            load();
                            return;
                        }
                        row.action.setEnabled(true);
                        Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG).show();
                    }
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

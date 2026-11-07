package com.example.cupid.ui.common;

import android.app.Dialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentManager;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.repo.InterestCatalog;
import com.example.cupid.databinding.SheetAddInterestBinding;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.chip.Chip;

import java.util.ArrayList;
import java.util.List;

/**
 * 4.4a / 5.1a "Thêm sở thích". Show it with the caller's child fragment manager and listen
 * for {@link #REQUEST_KEY}; the result holds the full selection under {@link #KEY_SELECTED}.
 */
public class AddInterestBottomSheet extends BottomSheetDialogFragment {

    public static final String REQUEST_KEY = "add_interest";
    public static final String KEY_SELECTED = "selected";
    private static final String TAG = "AddInterestBottomSheet";
    private static final int COLLAPSED_SUGGESTIONS = 5;

    private SheetAddInterestBinding binding;
    private ArrayList<String> selected;
    private boolean expanded;

    public static void show(FragmentManager manager, List<String> selected) {
        AddInterestBottomSheet sheet = new AddInterestBottomSheet();
        Bundle args = new Bundle();
        args.putStringArrayList(KEY_SELECTED, new ArrayList<>(selected));
        sheet.setArguments(args);
        sheet.show(manager, TAG);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Bundle source = savedInstanceState != null ? savedInstanceState : requireArguments();
        ArrayList<String> restored = source.getStringArrayList(KEY_SELECTED);
        selected = restored != null ? restored : new ArrayList<>();
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(savedInstanceState);
        dialog.getBehavior().setSkipCollapsed(true);
        dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = SheetAddInterestBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding.close.setOnClickListener(v -> dismiss());
        binding.done.setOnClickListener(v -> {
            Bundle result = new Bundle();
            result.putStringArrayList(KEY_SELECTED, new ArrayList<>(selected));
            getParentFragmentManager().setFragmentResult(REQUEST_KEY, result);
            dismiss();
        });
        binding.showMore.setOnClickListener(v -> {
            expanded = !expanded;
            renderSuggestions();
        });
        binding.input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                binding.inputLayout.setError(null);
                binding.inputLayout.setErrorEnabled(false);
                expanded = false;
                renderSuggestions();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        binding.input.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                addExactMatch();
                return true;
            }
            return false;
        });
        binding.inputLayout.setEndIconOnClickListener(v -> addExactMatch());
        renderSuggestions();
        renderSelected();
        InterestCatalog.ensureLoaded(requireContext(), new InterestCatalog.Listener() {
            @Override
            public void onReady() {
                if (binding != null) {
                    renderSuggestions();
                }
            }

            @Override
            public void onFailed(@NonNull ApiError error) {
                // Vẫn tìm được trong danh sách có sẵn; màn hình gọi sẽ báo lỗi lúc lưu.
            }
        });
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putStringArrayList(KEY_SELECTED, selected);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private String query() {
        Editable text = binding.input.getText();
        return text == null ? "" : text.toString().trim();
    }

    /** The list is fixed: pressing search only adds a full match, it never creates a new interest. */
    private void addExactMatch() {
        String raw = query();
        for (String item : Interests.catalog(requireContext())) {
            if (Interests.sameTag(item, raw)) {
                add(item);
                return;
            }
        }
    }

    private boolean isSelected(String label) {
        for (String item : selected) {
            if (Interests.sameTag(item, label)) {
                return true;
            }
        }
        return false;
    }

    private void add(String label) {
        if (isSelected(label)) {
            binding.input.setText(null);
            return;
        }
        if (selected.size() >= Interests.MAX_SELECTED) {
            binding.inputLayout.setError(getString(R.string.interests_limit));
            return;
        }
        selected.add(label);
        binding.input.setText(null);
        renderSelected();
        renderSuggestions();
    }

    private void renderSuggestions() {
        String query = query();
        String needle = Interests.normalize(query);
        List<String> matches = new ArrayList<>();
        boolean foundInCatalog = false;
        for (String item : Interests.catalog(requireContext())) {
            if (Interests.normalize(item).contains(needle)) {
                foundInCatalog = true;
                if (!isSelected(item)) {
                    matches.add(item);
                }
            }
        }
        binding.noResults.setVisibility(foundInCatalog ? View.GONE : View.VISIBLE);
        binding.suggestionsTitle.setText(query.isEmpty()
                ? getString(R.string.add_interest_suggestions)
                : getString(R.string.add_interest_suggestions_for, query.replace("#", "")));
        binding.suggestions.removeAllViews();
        int limit = expanded ? matches.size() : Math.min(COLLAPSED_SUGGESTIONS, matches.size());
        for (int i = 0; i < limit; i++) {
            String label = matches.get(i);
            Chip chip = Interests.chip(requireContext(), label, false);
            chip.setOnClickListener(v -> add(label));
            binding.suggestions.addView(chip);
        }
        boolean hasMore = matches.size() > COLLAPSED_SUGGESTIONS;
        binding.showMore.setVisibility(hasMore ? View.VISIBLE : View.GONE);
        binding.showMore.setText(expanded ? R.string.add_interest_show_less : R.string.add_interest_show_more);
        binding.suggestionsTitle.setVisibility(matches.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void renderSelected() {
        binding.count.setText(getString(R.string.interests_count, selected.size()));
        binding.selected.removeAllViews();
        for (String label : selected) {
            Chip chip = Interests.badge(requireContext(), label);
            chip.setChipIconVisible(Interests.iconFor(requireContext(), label) != 0);
            chip.setCloseIconVisible(true);
            chip.setCloseIconContentDescription(getString(R.string.action_close) + " " + label);
            chip.setOnCloseIconClickListener(v -> {
                selected.remove(label);
                renderSelected();
                renderSuggestions();
            });
            binding.selected.addView(chip);
        }
    }
}

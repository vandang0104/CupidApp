package com.example.cupid.ui.profile;

import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.databinding.FragmentReportBinding;
import com.example.cupid.ui.common.SystemBars;

/** 10.2b Báo cáo — Màn hình báo cáo người dùng. */
public class ReportFragment extends Fragment {

    private FragmentReportBinding binding;
    private static final String STATE_REASON = "reason";

    private int selectedReasonIndex = 2; // Default option 3 (Quấy rối hoặc đe dọa)

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            selectedReasonIndex = savedInstanceState.getInt(STATE_REASON, selectedReasonIndex);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentReportBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SystemBars.applyPadding(binding.root, true, false);

        binding.back.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());

        // Radio option selections
        LinearLayout[] reasonRows = {
                binding.reason1, binding.reason2, binding.reason3,
                binding.reason4, binding.reason5, binding.reason6
        };

        for (int i = 0; i < reasonRows.length; i++) {
            final int index = i;
            reasonRows[i].setOnClickListener(v -> {
                selectedReasonIndex = index;
                updateReasonOptions(reasonRows);
            });
        }

        // Character counter
        binding.reportInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                int len = s != null ? s.length() : 0;
                binding.reportCharCounter.setText(len + "/300");
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Submit Report
        binding.submitReportBtn.setOnClickListener(v -> {
            Toast.makeText(requireContext(), R.string.report_success_toast, Toast.LENGTH_SHORT).show();
            NavHostFragment.findNavController(this).popBackStack();
        });
    }

    private void updateReasonOptions(LinearLayout[] rows) {
        ImageView[] radios = {
                binding.radio1, binding.radio2, binding.radio3,
                binding.radio4, binding.radio5, binding.radio6
        };
        TextView[] texts = {
                binding.text1, binding.text2, binding.text3,
                binding.text4, binding.text5, binding.text6
        };

        for (int i = 0; i < rows.length; i++) {
            boolean isSelected = (i == selectedReasonIndex);
            rows[i].setBackgroundResource(isSelected ? R.drawable.bg_add_photo : R.drawable.bg_card);
            radios[i].setImageResource(isSelected ? R.drawable.ic_radio_checked : R.drawable.ic_radio_unchecked);
            radios[i].setColorFilter(ContextCompat.getColor(requireContext(), isSelected ? R.color.cupid_rose : R.color.cupid_pink));
            texts[i].setTextColor(ContextCompat.getColor(requireContext(), isSelected ? R.color.cupid_rose : R.color.cupid_text_dark));
            texts[i].setTypeface(null, isSelected ? Typeface.BOLD : Typeface.NORMAL);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_REASON, selectedReasonIndex);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
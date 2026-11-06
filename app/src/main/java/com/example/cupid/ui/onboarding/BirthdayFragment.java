package com.example.cupid.ui.onboarding;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.databinding.FragmentBirthdayBinding;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Locale;

/** 4.1 Chọn ngày sinh */
public class BirthdayFragment extends Fragment {

    private static final int MIN_AGE = 18;
    private static final int MAX_AGE = 80;
    private static final String STATE_DAY = "day";
    private static final String STATE_MONTH = "month";
    private static final String STATE_YEAR = "year";

    private FragmentBirthdayBinding binding;
    private final int currentYear = Calendar.getInstance().get(Calendar.YEAR);
    // Design default: 12 / 06 / 2004
    private int day = 12;
    private int month = 6;
    private int year = Math.min(2004, currentYear - MIN_AGE);

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            day = savedInstanceState.getInt(STATE_DAY, day);
            month = savedInstanceState.getInt(STATE_MONTH, month);
            year = savedInstanceState.getInt(STATE_YEAR, year);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentBirthdayBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        OnboardingSteps.bind(this, binding.root, binding.header, binding.actions, 1);

        binding.month.setItems(range(1, 12), month - 1);
        binding.year.setItems(range(firstYear(), lastYear()), year - firstYear());
        refreshDays();

        binding.day.setOnValueChangeListener((picker, index) -> day = index + 1);
        binding.month.setOnValueChangeListener((picker, index) -> {
            month = index + 1;
            refreshDays();
        });
        binding.year.setOnValueChangeListener((picker, index) -> {
            year = firstYear() + index;
            refreshDays();
        });

        binding.actions.next.setOnClickListener(v -> {
            if (!isAdult()) {
                Snackbar.make(v, R.string.birthday_note, Snackbar.LENGTH_SHORT).show();
                return;
            }
            String birthDateStr = String.format(Locale.ROOT, "%04d-%02d-%02d", year, month, day);
            OnboardingData.getInstance().setBirthDate(birthDateStr);
            NavHostFragment.findNavController(this).navigate(R.id.action_birthday_to_gender);
        });
    }

    private int firstYear() {
        return currentYear - MAX_AGE;
    }

    private int lastYear() {
        return currentYear - MIN_AGE;
    }

    /** Keeps the day list in sync with the month length (e.g. 29/02 only in leap years). */
    private void refreshDays() {
        int daysInMonth = new GregorianCalendar(year, month - 1, 1).getActualMaximum(Calendar.DAY_OF_MONTH);
        day = Math.min(day, daysInMonth);
        binding.day.setItems(range(1, daysInMonth), day - 1);
    }

    private boolean isAdult() {
        Calendar adultFrom = new GregorianCalendar(year + MIN_AGE, month - 1, day);
        return !adultFrom.after(Calendar.getInstance());
    }

    private static List<String> range(int from, int to) {
        List<String> values = new ArrayList<>();
        for (int i = from; i <= to; i++) {
            values.add(String.format(Locale.ROOT, "%02d", i));
        }
        return values;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_DAY, day);
        outState.putInt(STATE_MONTH, month);
        outState.putInt(STATE_YEAR, year);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

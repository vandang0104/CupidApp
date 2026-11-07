package com.example.cupid.ui.onboarding;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiCallback;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.model.CityModel;
import com.example.cupid.data.model.UpdateProfileRequest;
import com.example.cupid.databinding.FragmentCityBinding;
import com.example.cupid.databinding.ItemCityBinding;
import com.example.cupid.ui.common.Interests;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

/** 4.3 Chọn thành phố */
public class CityFragment extends Fragment {

    private static final String STATE_SELECTED_ID = "selected_id";
    private static final int NONE = -1;

    private FragmentCityBinding binding;
    private final CityAdapter adapter = new CityAdapter();
    @Nullable
    private List<CityModel> allCities;
    private int selectedId = NONE;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            selectedId = savedInstanceState.getInt(STATE_SELECTED_ID, NONE);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentCityBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        OnboardingSteps.bind(this, binding.root, binding.header, binding.actions, 3);
        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.list.setAdapter(adapter);
        makeRoomForKeyboard();
        binding.search.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                hideKeyboard();
                return true;
            }
            return false;
        });

        binding.search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                showMatches();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        if (allCities != null) {
            showMatches();
        } else {
            loadCities();
        }

        binding.actions.next.setOnClickListener(v -> {
            UpdateProfileRequest request = new UpdateProfileRequest();
            request.setCityId(selectedId);
            OnboardingSteps.save(this, binding.actions.next, request, () ->
                    NavHostFragment.findNavController(this).navigate(R.id.action_city_to_interests));
        });
        updateNext();
    }

    /**
     * Màn hình dọc nhỏ hoặc cỡ chữ lớn: tiêu đề và nút chiếm hết chỗ còn lại khi bàn phím mở, làm mất ô
     * tìm kiếm và danh sách. Trong lúc gõ thì ẩn chúng đi. Màn ngang đã chia hai cột nên không cần.
     */
    private void makeRoomForKeyboard() {
        if (binding.introTitle == null || binding.introSubtitle == null) {
            return;
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.searchLayout, (v, insets) -> {
            boolean typing = insets.isVisible(WindowInsetsCompat.Type.ime());
            int visibility = typing ? View.GONE : View.VISIBLE;
            binding.introTitle.setVisibility(visibility);
            binding.introSubtitle.setVisibility(visibility);
            binding.actions.getRoot().setVisibility(visibility);
            return insets;
        });
    }

    private void hideKeyboard() {
        WindowInsetsControllerCompat controller = ViewCompat.getWindowInsetsController(binding.search);
        if (controller != null) {
            controller.hide(WindowInsetsCompat.Type.ime());
        }
        binding.search.clearFocus();
    }

    private String query() {
        return binding.search.getText() == null ? "" : binding.search.getText().toString().trim();
    }

    /** Server chỉ tìm đúng dấu, nên tải cả danh sách một lần rồi lọc trên máy: "da nang" vẫn ra Đà Nẵng. */
    private void loadCities() {
        ApiClient.getApiService(requireContext()).getCities(null)
                .enqueue(new ApiCallback<List<CityModel>>(this) {
                    @Override
                    protected void onSuccess(@Nullable List<CityModel> cities) {
                        allCities = cities == null ? new ArrayList<>() : cities;
                        showMatches();
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_INDEFINITE)
                                .setAction(R.string.action_retry, v -> loadCities())
                                .show();
                    }
                });
    }

    private void showMatches() {
        if (allCities == null) {
            return;
        }
        String needle = Interests.normalize(query());
        List<CityModel> items = new ArrayList<>();
        for (CityModel city : allCities) {
            if (needle.isEmpty() ? city.isPopular() : Interests.normalize(city.getName()).contains(needle)) {
                items.add(city);
            }
        }
        binding.listTitle.setText(needle.isEmpty() ? R.string.city_popular : R.string.city_results);
        binding.empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        adapter.submit(items);
    }

    private void updateNext() {
        binding.actions.next.setEnabled(selectedId != NONE);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_SELECTED_ID, selectedId);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private final class CityAdapter extends RecyclerView.Adapter<CityAdapter.Holder> {
        private final List<CityModel> items = new ArrayList<>();

        void submit(List<CityModel> values) {
            items.clear();
            items.addAll(values);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(ItemCityBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            CityModel city = items.get(position);
            boolean on = city.getId() == selectedId;
            ItemCityBinding row = holder.row;
            row.name.setText(city.getName());
            row.getRoot().setSelected(on);
            row.pin.setImageResource(on ? R.drawable.ic_map_pin_selected : R.drawable.ic_map_pin);
            row.check.setVisibility(on ? View.VISIBLE : View.GONE);
            row.name.setTextColor(ContextCompat.getColor(row.getRoot().getContext(),
                    on ? R.color.cupid_rose : R.color.cupid_text_muted));
            row.name.setTypeface(ResourcesCompat.getFont(row.getRoot().getContext(),
                    on ? R.font.baloo2_semibold : R.font.baloo2_regular));
            row.getRoot().setOnClickListener(v -> {
                selectedId = city.getId();
                notifyDataSetChanged();
                updateNext();
                hideKeyboard();
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        final class Holder extends RecyclerView.ViewHolder {
            final ItemCityBinding row;

            Holder(ItemCityBinding row) {
                super(row.getRoot());
                this.row = row;
            }
        }
    }
}

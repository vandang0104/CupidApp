package com.example.cupid.ui.onboarding;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.model.CityModel;
import com.example.cupid.databinding.FragmentCityBinding;
import com.example.cupid.databinding.ItemCityBinding;
import com.example.cupid.ui.common.Interests;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** 4.3 Chọn thành phố */
public class CityFragment extends Fragment {

    private static final String STATE_SELECTED = "selected";

    private FragmentCityBinding binding;
    private final CityAdapter adapter = new CityAdapter();
    @Nullable
    private String selected;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            selected = savedInstanceState.getString(STATE_SELECTED);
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
        binding.search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filter(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        filter(binding.search.getText() == null ? "" : binding.search.getText().toString());

        binding.actions.next.setOnClickListener(v -> {
            OnboardingData.getInstance().setCityId(1);
            NavHostFragment.findNavController(this).navigate(R.id.action_city_to_interests);
        });
        updateNext();
    }

    private void filter(String query) {
        String q = query != null ? query.trim() : "";
        ApiClient.getApiService(requireContext()).getCities(q.isEmpty() ? null : q).enqueue(new Callback<List<CityModel>>() {
            @Override
            public void onResponse(@NonNull Call<List<CityModel>> call, @NonNull Response<List<CityModel>> response) {
                if (response.isSuccessful() && response.body() != null && binding != null) {
                    List<CityModel> cities = response.body();
                    List<String> cityNames = new ArrayList<>();
                    for (CityModel c : cities) {
                        cityNames.add(c.getName());
                    }
                    binding.listTitle.setText(q.isEmpty() ? R.string.city_popular : R.string.city_results);
                    binding.empty.setVisibility(cityNames.isEmpty() ? View.VISIBLE : View.GONE);
                    adapter.submit(cityNames);
                } else {
                    filterLocal(q);
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<CityModel>> call, @NonNull Throwable t) {
                if (binding != null) {
                    filterLocal(q);
                }
            }
        });
    }

    private void filterLocal(String query) {
        String needle = Interests.normalize(query);
        List<String> items = new ArrayList<>();
        if (needle.isEmpty()) {
            items.addAll(Arrays.asList(getResources().getStringArray(R.array.popular_cities)));
        } else {
            Set<String> all = new LinkedHashSet<>(Arrays.asList(getResources().getStringArray(R.array.popular_cities)));
            all.addAll(Arrays.asList(getResources().getStringArray(R.array.provinces)));
            for (String city : all) {
                if (Interests.normalize(city).contains(needle)) {
                    items.add(city);
                }
            }
        }
        binding.listTitle.setText(needle.isEmpty() ? R.string.city_popular : R.string.city_results);
        binding.empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        adapter.submit(items);
    }

    private void updateNext() {
        binding.actions.next.setEnabled(selected != null);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SELECTED, selected);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private final class CityAdapter extends RecyclerView.Adapter<CityAdapter.Holder> {
        private final List<String> items = new ArrayList<>();

        void submit(List<String> values) {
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
            String city = items.get(position);
            boolean on = city.equals(selected);
            ItemCityBinding row = holder.row;
            row.name.setText(city);
            row.getRoot().setSelected(on);
            row.pin.setImageResource(on ? R.drawable.ic_map_pin_selected : R.drawable.ic_map_pin);
            row.check.setVisibility(on ? View.VISIBLE : View.GONE);
            row.name.setTextColor(ContextCompat.getColor(row.getRoot().getContext(),
                    on ? R.color.cupid_rose : R.color.cupid_text_muted));
            row.name.setTypeface(ResourcesCompat.getFont(row.getRoot().getContext(),
                    on ? R.font.baloo2_semibold : R.font.baloo2_regular));
            row.getRoot().setOnClickListener(v -> {
                selected = city;
                notifyDataSetChanged();
                updateNext();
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
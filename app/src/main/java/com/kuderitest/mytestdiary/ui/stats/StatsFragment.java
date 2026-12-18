package com.kuderitest.mytestdiary.ui.stats;

import com.kuderitest.mytestdiary.util.HelpUtil;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.kuderitest.mytestdiary.data.repository.JournalRepository;
import com.kuderitest.mytestdiary.databinding.FragmentStatsBinding;

import java.util.Locale;

public class StatsFragment extends Fragment {

    private FragmentStatsBinding binding;
    private JournalRepository repo;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentStatsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.btnHelp.setOnClickListener(v -> HelpUtil.show(requireContext(), HelpUtil.STATS));
        repo = new JournalRepository(requireContext());
        loadStats();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadStats();
    }

    private void loadStats() {
        repo.getExecutor().execute(() -> {
            int total = repo.getTotalCount();
            float avgMood = repo.getAvgMood();
            requireActivity().runOnUiThread(() -> {
                binding.tvTotalCount.setText(total + " 편");
                if (avgMood > 0) {
                    binding.tvAvgMood.setText(String.format(Locale.getDefault(), "%.1f / 5.0", avgMood));
                } else {
                    binding.tvAvgMood.setText("-");
                }
            });
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

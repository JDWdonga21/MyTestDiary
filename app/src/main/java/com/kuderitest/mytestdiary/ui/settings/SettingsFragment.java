package com.kuderitest.mytestdiary.ui.settings;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;

import com.kuderitest.mytestdiary.BuildConfig;
import com.kuderitest.mytestdiary.databinding.FragmentSettingsBinding;
import com.kuderitest.mytestdiary.util.BackupUtil;

public class SettingsFragment extends Fragment {

    private FragmentSettingsBinding binding;

    private final ActivityResultLauncher<Intent> backupLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    BackupUtil.exportToUri(requireContext(), uri, success -> {
                        requireActivity().runOnUiThread(() ->
                            Toast.makeText(requireContext(), success ? "백업 완료" : "백업 실패", Toast.LENGTH_SHORT).show());
                    });
                }
            });

    private final ActivityResultLauncher<Intent> restoreLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    BackupUtil.importFromUri(requireContext(), uri, success -> {
                        requireActivity().runOnUiThread(() ->
                            Toast.makeText(requireContext(), success ? "복원 완료. 앱을 재시작해 주세요." : "복원 실패", Toast.LENGTH_LONG).show());
                    });
                }
            });

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.tvVersion.setText("버전 " + BuildConfig.VERSION_NAME);

        // 현재 테마에 맞게 RadioButton 초기 선택
        int currentMode = AppCompatDelegate.getDefaultNightMode();
        if (currentMode == AppCompatDelegate.MODE_NIGHT_NO) {
            binding.rbThemeLight.setChecked(true);
        } else if (currentMode == AppCompatDelegate.MODE_NIGHT_YES) {
            binding.rbThemeDark.setChecked(true);
        } else {
            binding.rbThemeSystem.setChecked(true);
        }

        // 테마 설정
        binding.rgTheme.setOnCheckedChangeListener((group, checkedId) -> {
            int mode;
            if (checkedId == binding.rbThemeLight.getId()) {
                mode = AppCompatDelegate.MODE_NIGHT_NO;
            } else if (checkedId == binding.rbThemeDark.getId()) {
                mode = AppCompatDelegate.MODE_NIGHT_YES;
            } else {
                mode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
            }
            // 같은 모드면 재생성 불필요
            if (AppCompatDelegate.getDefaultNightMode() == mode) return;
            AppCompatDelegate.setDefaultNightMode(mode);
            // Activity 재생성 시 점멸 애니메이션 제거
            if (getActivity() != null) {
                getActivity().overridePendingTransition(0, 0);
            }
        });

        // 백업
        binding.btnBackup.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.setType("application/json");
            intent.putExtra(Intent.EXTRA_TITLE, "diary_backup.json");
            backupLauncher.launch(intent);
        });

        // 복원
        binding.btnRestore.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.setType("application/json");
            restoreLauncher.launch(intent);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

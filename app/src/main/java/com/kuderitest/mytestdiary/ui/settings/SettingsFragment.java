package com.kuderitest.mytestdiary.ui.settings;

import com.kuderitest.mytestdiary.util.HelpUtil;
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
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.kuderitest.mytestdiary.BuildConfig;
import com.kuderitest.mytestdiary.R;
import com.kuderitest.mytestdiary.databinding.FragmentSettingsBinding;
import com.kuderitest.mytestdiary.sync.SyncManager;
import com.kuderitest.mytestdiary.util.BackupUtil;

public class SettingsFragment extends Fragment {

    private FragmentSettingsBinding binding;
    private GoogleSignInClient googleSignInClient;
    private FirebaseAuth firebaseAuth;

    private final ActivityResultLauncher<Intent> googleSignInLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getData() == null) return;
                try {
                    GoogleSignInAccount account = GoogleSignIn.getSignedInAccountFromIntent(result.getData())
                            .getResult(ApiException.class);
                    firebaseAuthWithGoogle(account.getIdToken());
                } catch (ApiException e) {
                    Toast.makeText(requireContext(), "로그인 실패: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });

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
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        firebaseAuth = FirebaseAuth.getInstance();
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        googleSignInClient = GoogleSignIn.getClient(requireActivity(), gso);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.btnHelp.setOnClickListener(v -> HelpUtil.show(requireContext(), HelpUtil.SETTINGS));

        binding.tvVersion.setText("버전 " + BuildConfig.VERSION_NAME);
        updateSyncUI();

        // Google 로그인
        binding.btnGoogleSignIn.setOnClickListener(v ->
                googleSignInLauncher.launch(googleSignInClient.getSignInIntent()));

        // 로그아웃
        binding.btnSignOut.setOnClickListener(v ->
                new AlertDialog.Builder(requireContext())
                        .setTitle("로그아웃")
                        .setMessage("로그아웃하면 이 기기에서 동기화가 중단됩니다. 계속할까요?")
                        .setPositiveButton("로그아웃", (d, w) -> signOut())
                        .setNegativeButton("취소", null)
                        .show());

        // 테마 설정
        int currentMode = AppCompatDelegate.getDefaultNightMode();
        if (currentMode == AppCompatDelegate.MODE_NIGHT_NO) {
            binding.rbThemeLight.setChecked(true);
        } else if (currentMode == AppCompatDelegate.MODE_NIGHT_YES) {
            binding.rbThemeDark.setChecked(true);
        } else {
            binding.rbThemeSystem.setChecked(true);
        }
        binding.rgTheme.setOnCheckedChangeListener((group, checkedId) -> {
            int mode;
            if (checkedId == binding.rbThemeLight.getId()) {
                mode = AppCompatDelegate.MODE_NIGHT_NO;
            } else if (checkedId == binding.rbThemeDark.getId()) {
                mode = AppCompatDelegate.MODE_NIGHT_YES;
            } else {
                mode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
            }
            if (AppCompatDelegate.getDefaultNightMode() == mode) return;
            AppCompatDelegate.setDefaultNightMode(mode);
            if (getActivity() != null) getActivity().overridePendingTransition(0, 0);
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

    private void firebaseAuthWithGoogle(String idToken) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        firebaseAuth.signInWithCredential(credential)
                .addOnSuccessListener(authResult -> {
                    boolean isNewUser = authResult.getAdditionalUserInfo() != null
                            && authResult.getAdditionalUserInfo().isNewUser();
                    SyncManager sync = SyncManager.getInstance();
                    if (isNewUser) {
                        // 첫 로그인: 로컬 데이터 클라우드로 업로드
                        sync.uploadAllToCloud();
                    } else {
                        // 재로그인: 클라우드 데이터를 로컬로 가져오기
                        sync.syncFromCloud(() ->
                                requireActivity().runOnUiThread(() ->
                                        Toast.makeText(requireContext(), "동기화 완료", Toast.LENGTH_SHORT).show()));
                    }
                    updateSyncUI();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(requireContext(), "로그인 실패: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void signOut() {
        firebaseAuth.signOut();
        googleSignInClient.signOut();
        updateSyncUI();
        Toast.makeText(requireContext(), "로그아웃되었습니다.", Toast.LENGTH_SHORT).show();
    }

    private void updateSyncUI() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user != null) {
            binding.tvSyncStatus.setText("✓ " + user.getEmail() + " 로 동기화 중");
            binding.btnGoogleSignIn.setVisibility(View.GONE);
            binding.btnSignOut.setVisibility(View.VISIBLE);
        } else {
            binding.tvSyncStatus.setText("로그인하면 다른 기기에서도 일기를 읽고 쓸 수 있습니다.");
            binding.btnGoogleSignIn.setVisibility(View.VISIBLE);
            binding.btnSignOut.setVisibility(View.GONE);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

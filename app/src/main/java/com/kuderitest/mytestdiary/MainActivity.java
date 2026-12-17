package com.kuderitest.mytestdiary;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.MobileAds;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.kuderitest.mytestdiary.databinding.ActivityMainBinding;
import com.kuderitest.mytestdiary.sync.SyncManager;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // 테마 전환 재생성 시 점멸 제거
        overridePendingTransition(0, 0);
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), true);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // SyncManager 초기화 및 클라우드 동기화
        SyncManager.getInstance().init(this);
        SyncManager.getInstance().syncFromCloud(null);

        // AdMob 초기화
        MobileAds.initialize(this, initializationStatus -> {});
        binding.adView.loadAd(new AdRequest.Builder().build());

        // 하단 내비게이션 + NavController 연결
        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        NavController navController = navHostFragment.getNavController();
        NavigationUI.setupWithNavController(binding.bottomNav, navController);
    }
}

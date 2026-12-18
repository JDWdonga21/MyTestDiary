package com.kuderitest.mytestdiary.ui.today;

import com.kuderitest.mytestdiary.util.HelpUtil;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.tabs.TabLayout;
import com.kuderitest.mytestdiary.data.entity.JournalEntry;
import com.kuderitest.mytestdiary.data.entity.MomentNote;
import com.kuderitest.mytestdiary.data.repository.JournalRepository;
import com.kuderitest.mytestdiary.databinding.FragmentTodayBinding;
import com.kuderitest.mytestdiary.databinding.LayoutTodayJournalPreviewBinding;
import com.kuderitest.mytestdiary.ui.diary.DiaryEditActivity;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class TodayFragment extends Fragment {

    private static final String[] WEATHER_EMOJI = {"☀", "🌤", "☁", "🌧", "🌨", "❄"};
    private static final String[] MOOD_EMOJI    = {"", "😞", "😕", "😐", "🙂", "😄"};

    private FragmentTodayBinding binding;
    private JournalRepository repo;
    private MomentNoteAdapter momentAdapter;
    private final List<MomentNote> momentList = new ArrayList<>();
    private Calendar currentDate;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentTodayBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.btnHelp.setOnClickListener(v -> HelpUtil.show(requireContext(), HelpUtil.TODAY));

        repo = new JournalRepository(requireContext());
        currentDate = Calendar.getInstance();

        setupTabs();
        setupMomentInput();
        setupNavButtons();

        loadForDate();
    }

    private void setupTabs() {
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("일기"));
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("순간 메모"));
        binding.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                boolean isJournal = tab.getPosition() == 0;
                binding.containerJournal.setVisibility(isJournal ? View.VISIBLE : View.GONE);
                binding.containerMoment.setVisibility(isJournal ? View.GONE : View.VISIBLE);
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void setupMomentInput() {
        momentAdapter = new MomentNoteAdapter(momentList, note -> {
            new android.app.AlertDialog.Builder(requireContext())
                .setTitle("순간 메모 삭제")
                .setMessage("이 메모를 삭제하시겠습니까?")
                .setPositiveButton("삭제", (d, w) -> {
                    repo.getExecutor().execute(() -> {
                        repo.deleteMomentNote(note.id);
                        List<MomentNote> updated = repo.getMomentNotesByDate(getDateString());
                        requireActivity().runOnUiThread(() -> refreshMoments(updated));
                    });
                })
                .setNegativeButton("취소", null)
                .show();
        });
        momentAdapter.setEditListener(note -> showEditMomentDialog(note));
        binding.rvMoments.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvMoments.setAdapter(momentAdapter);

        binding.etMoment.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                binding.tvCharCount.setText(s.length() + "/300");
            }
        });

        binding.btnSaveMoment.setOnClickListener(v -> {
            String text = binding.etMoment.getText().toString().trim();
            if (text.isEmpty()) return;
            MomentNote note = new MomentNote();
            note.recordDate = getDateString();
            note.recordedAt = System.currentTimeMillis();
            note.content = text;
            repo.getExecutor().execute(() -> {
                repo.saveMomentNote(note);
                List<MomentNote> updated = repo.getMomentNotesByDate(getDateString());
                requireActivity().runOnUiThread(() -> {
                    binding.etMoment.setText("");
                    refreshMoments(updated);
                    Toast.makeText(requireContext(), "순간이 기록되었습니다.", Toast.LENGTH_SHORT).show();
                });
            });
        });
    }

    private void setupNavButtons() {
        binding.btnPrevDay.setOnClickListener(v -> {
            currentDate.add(Calendar.DAY_OF_MONTH, -1);
            loadForDate();
        });
        binding.btnNextDay.setOnClickListener(v -> {
            currentDate.add(Calendar.DAY_OF_MONTH, 1);
            loadForDate();
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadForDate();
    }

    private void loadForDate() {
        String dateStr = getDateString();
        String display = new SimpleDateFormat("yyyy년 M월 d일 (E)", Locale.KOREAN).format(currentDate.getTime());
        binding.tvDateHeader.setText(display);

        repo.getExecutor().execute(() -> {
            List<JournalEntry> journals = repo.getByDate(dateStr);
            List<MomentNote> moments = repo.getMomentNotesByDate(dateStr);
            requireActivity().runOnUiThread(() -> {
                if (journals.isEmpty()) {
                    showNoJournalState();
                } else {
                    showJournalPreview(journals.get(0));
                }
                refreshMoments(moments);
            });
        });
    }

    private void showNoJournalState() {
        binding.layoutNoJournal.setVisibility(View.VISIBLE);
        binding.layoutHasJournal.setVisibility(View.GONE);
        binding.fabWrite.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), DiaryEditActivity.class);
            intent.putExtra("mode", "write");
            intent.putExtra("date", getDateString());
            startActivity(intent);
        });
    }

    private void showJournalPreview(JournalEntry entry) {
        binding.layoutNoJournal.setVisibility(View.GONE);
        binding.layoutHasJournal.setVisibility(View.VISIBLE);

        LayoutTodayJournalPreviewBinding preview = binding.journalPreview;

        // 날씨
        int w = entry.weatherType;
        preview.tvPreviewWeather.setText((w >= 0 && w < WEATHER_EMOJI.length) ? WEATHER_EMOJI[w] : "");

        // 감정
        int m = entry.moodScore;
        preview.tvPreviewMood.setText((m >= 1 && m <= 5) ? MOOD_EMOJI[m] : "");

        // 즐겨찾기
        preview.tvPreviewFavorite.setText(entry.isFavorite == 1 ? "★" : "");

        // 제목 (없으면 본문 첫 줄)
        String title = (entry.title != null && !entry.title.isEmpty())
            ? entry.title
            : (entry.content != null ? entry.content.split("\n")[0] : "");
        preview.tvPreviewTitle.setText(title);

        // 본문 미리보기
        preview.tvPreviewContent.setText(entry.content != null ? entry.content : "");

        // 감사 일기
        if (entry.gratitude != null && !entry.gratitude.isEmpty()) {
            String[] lines = entry.gratitude.split("\n", -1);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < lines.length; i++) {
                if (!lines[i].trim().isEmpty()) {
                    if (sb.length() > 0) sb.append("\n");
                    sb.append((i + 1)).append(". ").append(lines[i].trim());
                }
            }
            if (sb.length() > 0) {
                preview.tvPreviewGratitude.setText(sb.toString());
                preview.llPreviewGratitude.setVisibility(View.VISIBLE);
            } else {
                preview.llPreviewGratitude.setVisibility(View.GONE);
            }
        } else {
            preview.llPreviewGratitude.setVisibility(View.GONE);
        }

        // 버튼
        preview.btnPreviewView.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), DiaryEditActivity.class);
            intent.putExtra("journalId", entry.id);
            intent.putExtra("mode", "detail");
            startActivity(intent);
        });
        preview.btnPreviewEdit.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), DiaryEditActivity.class);
            intent.putExtra("journalId", entry.id);
            intent.putExtra("mode", "modify");
            startActivity(intent);
        });
    }

    private void refreshMoments(List<MomentNote> updated) {
        momentList.clear();
        momentList.addAll(updated);
        momentAdapter.notifyDataSetChanged();
        boolean hasMoments = !momentList.isEmpty();
        binding.rvMoments.setVisibility(hasMoments ? View.VISIBLE : View.GONE);
        binding.tvEmptyMoment.setVisibility(hasMoments ? View.GONE : View.VISIBLE);
    }

    private void showEditMomentDialog(MomentNote note) {
        android.widget.EditText et = new android.widget.EditText(requireContext());
        et.setText(note.content);
        et.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        et.setMaxLines(5);
        et.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(300)});
        int dp16 = (int) (16 * getResources().getDisplayMetrics().density);
        et.setPadding(dp16, dp16, dp16, dp16);

        new android.app.AlertDialog.Builder(requireContext())
            .setTitle("순간 메모 수정")
            .setView(et)
            .setPositiveButton("저장", (d, w) -> {
                String newContent = et.getText().toString().trim();
                if (newContent.isEmpty()) return;
                note.content = newContent;
                repo.getExecutor().execute(() -> {
                    repo.updateMomentNote(note);
                    List<MomentNote> updated = repo.getMomentNotesByDate(getDateString());
                    requireActivity().runOnUiThread(() -> refreshMoments(updated));
                });
            })
            .setNegativeButton("취소", null)
            .show();
    }

    private String getDateString() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(currentDate.getTime());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

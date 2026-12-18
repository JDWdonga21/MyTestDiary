package com.kuderitest.mytestdiary.ui.records;

import com.kuderitest.mytestdiary.util.HelpUtil;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.tabs.TabLayout;
import com.kuderitest.mytestdiary.R;
import com.kuderitest.mytestdiary.data.entity.JournalEntry;
import com.kuderitest.mytestdiary.data.entity.MomentNote;
import com.kuderitest.mytestdiary.data.repository.JournalRepository;
import com.kuderitest.mytestdiary.databinding.FragmentRecordsBinding;
import com.kuderitest.mytestdiary.ui.diary.DiaryEditActivity;

import java.util.ArrayList;
import java.util.List;

public class RecordsFragment extends Fragment {

    private FragmentRecordsBinding binding;
    private JournalRepository repo;
    private JournalAdapter journalAdapter;
    private MomentRecordAdapter momentAdapter;
    private final List<MomentNote> momentList = new ArrayList<>();
    private String currentFilter = "all";
    private boolean showingMoments = false;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentRecordsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.btnHelp.setOnClickListener(v -> HelpUtil.show(requireContext(), HelpUtil.RECORDS));

        repo = new JournalRepository(requireContext());

        journalAdapter = new JournalAdapter(entry -> {
            Intent intent = new Intent(requireContext(), DiaryEditActivity.class);
            intent.putExtra("journalId", entry.id);
            intent.putExtra("mode", currentFilter.equals("trash") ? "trash" : "detail");
            startActivity(intent);
        });
        journalAdapter.setSelectionListener(count -> {
            binding.tvSelectionCount.setText(count + "개 선택됨");
            binding.btnConfirmDelete.setEnabled(count > 0);
        });

        binding.rvRecords.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvRecords.setAdapter(journalAdapter);

        momentAdapter = new MomentRecordAdapter(momentList);
        momentAdapter.setActionListener(new MomentRecordAdapter.OnActionListener() {
            @Override
            public void onEdit(com.kuderitest.mytestdiary.data.entity.MomentNote note) {
                showEditMomentDialog(note);
            }
            @Override
            public void onDelete(com.kuderitest.mytestdiary.data.entity.MomentNote note) {
                showDeleteMomentConfirm(note);
            }
        });
        binding.rvMomentRecords.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvMomentRecords.setAdapter(momentAdapter);

        // 메인 탭
        binding.tabRecords.addTab(binding.tabRecords.newTab().setText("일기"));
        binding.tabRecords.addTab(binding.tabRecords.newTab().setText("순간 메모"));
        binding.tabRecords.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                showingMoments = tab.getPosition() == 1;
                binding.containerJournalRecords.setVisibility(showingMoments ? View.GONE : View.VISIBLE);
                binding.rvMomentRecords.setVisibility(showingMoments ? View.VISIBLE : View.GONE);
                if (showingMoments) loadMoments();
                else loadJournals(getSearchQuery());
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        // 검색
        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!showingMoments) loadJournals(s.toString().trim());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        // 필터 칩
        binding.chipGroupFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            exitSelectionModeIfActive();
            int id = checkedIds.get(0);
            if (id == R.id.chip_all)           currentFilter = "all";
            else if (id == R.id.chip_favorite) currentFilter = "favorite";
            else if (id == R.id.chip_trash)    currentFilter = "trash";
            updateTrashActionsVisibility();
            loadJournals(getSearchQuery());
        });

        // 휴지통 액션
        binding.btnEmptyTrash.setOnClickListener(v -> confirmEmptyTrash());
        binding.btnSelectDelete.setOnClickListener(v -> enterSelectionMode());
        binding.btnCancelSelection.setOnClickListener(v -> exitSelectionModeIfActive());
        binding.btnConfirmDelete.setOnClickListener(v -> confirmDeleteSelected());

        loadJournals("");
    }

    private void updateTrashActionsVisibility() {
        boolean isTrash = currentFilter.equals("trash");
        binding.llTrashActions.setVisibility(isTrash ? View.VISIBLE : View.GONE);
        if (!isTrash) binding.llSelectionBar.setVisibility(View.GONE);
    }

    private void enterSelectionMode() {
        binding.llTrashActions.setVisibility(View.GONE);
        binding.llSelectionBar.setVisibility(View.VISIBLE);
        binding.tvSelectionCount.setText("0개 선택됨");
        binding.btnConfirmDelete.setEnabled(false);
        journalAdapter.enterSelectionMode();
    }

    private void exitSelectionModeIfActive() {
        if (binding.llSelectionBar.getVisibility() == View.VISIBLE) {
            binding.llSelectionBar.setVisibility(View.GONE);
            updateTrashActionsVisibility();
            journalAdapter.exitSelectionMode();
        }
    }

    private void confirmEmptyTrash() {
        new AlertDialog.Builder(requireContext())
                .setTitle("휴지통 비우기")
                .setMessage("휴지통의 모든 일기를 완전히 삭제합니다.\n이 작업은 되돌릴 수 없습니다.")
                .setPositiveButton("전체 삭제", (d, w) -> {
                    repo.getExecutor().execute(() -> {
                        repo.hardDeleteAll();
                        requireActivity().runOnUiThread(() -> loadJournals(getSearchQuery()));
                    });
                })
                .setNegativeButton("취소", null)
                .show();
    }

    private void confirmDeleteSelected() {
        List<Integer> ids = journalAdapter.getSelectedIds();
        if (ids.isEmpty()) return;
        new AlertDialog.Builder(requireContext())
                .setTitle("선택 삭제")
                .setMessage(ids.size() + "개의 일기를 완전히 삭제합니다.\n이 작업은 되돌릴 수 없습니다.")
                .setPositiveButton("삭제", (d, w) -> {
                    repo.getExecutor().execute(() -> {
                        repo.hardDeleteByIds(ids);
                        requireActivity().runOnUiThread(() -> {
                            exitSelectionModeIfActive();
                            loadJournals(getSearchQuery());
                        });
                    });
                })
                .setNegativeButton("취소", null)
                .show();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (showingMoments) loadMoments();
        else loadJournals(getSearchQuery());
    }

    private void loadJournals(String query) {
        repo.getExecutor().execute(() -> {
            List<JournalEntry> list;
            if (currentFilter.equals("favorite")) list = repo.getFavorites();
            else if (currentFilter.equals("trash")) list = repo.getDeleted();
            else if (!query.isEmpty()) list = repo.search(query);
            else list = repo.getAll();
            requireActivity().runOnUiThread(() -> journalAdapter.submitList(list));
        });
    }

    private void loadMoments() {
        repo.getExecutor().execute(() -> {
            List<MomentNote> list = repo.getAllMomentNotes();
            requireActivity().runOnUiThread(() -> {
                momentList.clear();
                momentList.addAll(list);
                momentAdapter.notifyDataSetChanged();
            });
        });
    }

    private String getSearchQuery() {
        return binding.etSearch.getText() != null
                ? binding.etSearch.getText().toString().trim() : "";
    }

    private void showEditMomentDialog(com.kuderitest.mytestdiary.data.entity.MomentNote note) {
        EditText et = new EditText(requireContext());
        et.setText(note.content);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        et.setMaxLines(5);
        et.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(300)});
        int dp16 = (int) (16 * getResources().getDisplayMetrics().density);
        et.setPadding(dp16, dp16, dp16, dp16);

        new AlertDialog.Builder(requireContext())
            .setTitle("순간 메모 수정")
            .setView(et)
            .setPositiveButton("저장", (d, w) -> {
                String newContent = et.getText().toString().trim();
                if (newContent.isEmpty()) return;
                note.content = newContent;
                repo.getExecutor().execute(() -> {
                    repo.updateMomentNote(note);
                    requireActivity().runOnUiThread(this::loadMoments);
                });
            })
            .setNegativeButton("취소", null)
            .show();
    }

    private void showDeleteMomentConfirm(com.kuderitest.mytestdiary.data.entity.MomentNote note) {
        new AlertDialog.Builder(requireContext())
            .setTitle("순간 메모 삭제")
            .setMessage("이 메모를 삭제하시겠습니까?")
            .setPositiveButton("삭제", (d, w) -> {
                repo.getExecutor().execute(() -> {
                    repo.deleteMomentNote(note.id);
                    requireActivity().runOnUiThread(this::loadMoments);
                });
            })
            .setNegativeButton("취소", null)
            .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

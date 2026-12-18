package com.kuderitest.mytestdiary.ui.calendar;

import com.kuderitest.mytestdiary.util.HelpUtil;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.NumberPicker;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.kuderitest.mytestdiary.R;
import com.kuderitest.mytestdiary.data.entity.JournalEntry;
import com.kuderitest.mytestdiary.data.entity.MomentNote;
import com.kuderitest.mytestdiary.data.repository.JournalRepository;
import com.kuderitest.mytestdiary.databinding.FragmentCalendarBinding;
import com.kuderitest.mytestdiary.ui.diary.DiaryEditActivity;
import com.kuderitest.mytestdiary.ui.records.JournalAdapter;
import com.kuderitest.mytestdiary.ui.today.MomentNoteAdapter;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class CalendarFragment extends Fragment {

    private FragmentCalendarBinding binding;
    private JournalRepository repo;
    private JournalAdapter journalAdapter;
    private MomentNoteAdapter momentAdapter;
    private final List<MomentNote> momentList = new ArrayList<>();
    private Calendar displayMonth;
    private Set<String> datesWithEntries = new HashSet<>();
    private String selectedDate;

    private static final String[] DAY_NAMES = {"일", "월", "화", "수", "목", "금", "토"};
    private static final String[] MONTH_NAMES = {"1월","2월","3월","4월","5월","6월","7월","8월","9월","10월","11월","12월"};

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentCalendarBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.btnHelp.setOnClickListener(v -> HelpUtil.show(requireContext(), HelpUtil.CALENDAR));

        repo = new JournalRepository(requireContext());
        displayMonth = Calendar.getInstance();
        selectedDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(displayMonth.getTime());

        journalAdapter = new JournalAdapter(entry -> {
            Intent intent = new Intent(requireContext(), DiaryEditActivity.class);
            intent.putExtra("journalId", entry.id);
            intent.putExtra("mode", "detail");
            startActivity(intent);
        });
        binding.rvDayJournals.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvDayJournals.setAdapter(journalAdapter);

        momentAdapter = new MomentNoteAdapter(momentList, note -> {}, false);
        binding.rvDayMoments.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvDayMoments.setAdapter(momentAdapter);

        for (String day : DAY_NAMES) {
            binding.gridDayNames.addView(makeDayNameView(day));
        }

        binding.btnPrevMonth.setOnClickListener(v -> {
            displayMonth.add(Calendar.MONTH, -1);
            loadMonth();
        });
        binding.btnNextMonth.setOnClickListener(v -> {
            displayMonth.add(Calendar.MONTH, 1);
            loadMonth();
        });

        binding.tvYearTitle.setOnClickListener(v -> showYearPicker());
        binding.tvMonthTitle.setOnClickListener(v -> showMonthPicker());

        loadMonth();
        loadForDate(selectedDate);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadMonth();
        loadForDate(selectedDate);
    }

    private void loadMonth() {
        int year = displayMonth.get(Calendar.YEAR);
        int month = displayMonth.get(Calendar.MONTH) + 1;
        binding.tvYearTitle.setText(year + "년");
        binding.tvMonthTitle.setText(month + "월");

        repo.getExecutor().execute(() -> {
            List<String> dates = repo.getDatesWithEntries();
            datesWithEntries = new HashSet<>(dates);
            requireActivity().runOnUiThread(this::buildCalendarGrid);
        });
    }

    private void buildCalendarGrid() {
        binding.gridCalendar.removeAllViews();

        Calendar cal = (Calendar) displayMonth.clone();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        int firstDow = cal.get(Calendar.DAY_OF_WEEK) - 1;
        int daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        int year = cal.get(Calendar.YEAR);
        int month = cal.get(Calendar.MONTH) + 1;

        for (int i = 0; i < firstDow; i++) binding.gridCalendar.addView(makeEmptyCell());

        for (int day = 1; day <= daysInMonth; day++) {
            String dateStr = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month, day);
            boolean hasEntry = datesWithEntries.contains(dateStr);
            boolean isSelected = dateStr.equals(selectedDate);
            binding.gridCalendar.addView(makeDayCell(day, hasEntry, isSelected, dateStr));
        }
    }

    private void loadForDate(String date) {
        this.selectedDate = date;
        binding.tvSelectedDate.setText(date + " 일기");

        repo.getExecutor().execute(() -> {
            List<JournalEntry> journals = repo.getByDate(date);
            List<MomentNote> moments = repo.getMomentNotesByDate(date);
            requireActivity().runOnUiThread(() -> {
                journalAdapter.submitList(journals);
                binding.tvNoJournal.setVisibility(journals.isEmpty() ? View.VISIBLE : View.GONE);

                momentList.clear();
                momentList.addAll(moments);
                momentAdapter.notifyDataSetChanged();
                boolean hasMoments = !moments.isEmpty();
                binding.tvMomentsHeader.setVisibility(hasMoments ? View.VISIBLE : View.GONE);
                binding.rvDayMoments.setVisibility(hasMoments ? View.VISIBLE : View.GONE);
            });
        });
    }

    private void showYearPicker() {
        int currentYear = displayMonth.get(Calendar.YEAR);
        NumberPicker picker = new NumberPicker(requireContext());
        picker.setMinValue(currentYear - 10);
        picker.setMaxValue(currentYear + 10);
        picker.setValue(currentYear);
        picker.setWrapSelectorWheel(false);

        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        new AlertDialog.Builder(requireContext())
                .setTitle("년도 선택")
                .setView(picker)
                .setPositiveButton("확인", (d, w) -> {
                    displayMonth.set(Calendar.YEAR, picker.getValue());
                    loadMonth();
                })
                .setNegativeButton("취소", null)
                .show();
    }

    private void showMonthPicker() {
        new AlertDialog.Builder(requireContext())
                .setTitle("월 선택")
                .setItems(MONTH_NAMES, (d, which) -> {
                    displayMonth.set(Calendar.MONTH, which);
                    loadMonth();
                })
                .show();
    }

    private int getColorAttr(int attr) {
        TypedValue typedValue = new TypedValue();
        requireContext().getTheme().resolveAttribute(attr, typedValue, true);
        return typedValue.data;
    }

    private TextView makeDayNameView(String text) {
        TextView tv = new TextView(requireContext());
        GridLayout.LayoutParams params = new GridLayout.LayoutParams();
        params.width = 0;
        params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        tv.setLayoutParams(params);
        tv.setText(text);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(4, 8, 4, 8);
        tv.setTextSize(12f);
        return tv;
    }

    private TextView makeEmptyCell() {
        TextView tv = new TextView(requireContext());
        GridLayout.LayoutParams params = new GridLayout.LayoutParams();
        params.width = 0;
        params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        tv.setLayoutParams(params);
        return tv;
    }

    private TextView makeDayCell(int day, boolean hasEntry, boolean isSelected, String dateStr) {
        TextView tv = new TextView(requireContext());
        GridLayout.LayoutParams params = new GridLayout.LayoutParams();
        params.width = 0;
        params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        tv.setLayoutParams(params);
        tv.setText(String.valueOf(day));
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(4, 12, 4, 12);
        tv.setTextSize(14f);

        if (isSelected) {
            tv.setBackgroundResource(R.drawable.shape_calendar_selected);
            tv.setTextColor(Color.WHITE);
        } else if (hasEntry) {
            tv.setTextColor(getColorAttr(com.google.android.material.R.attr.colorPrimary));
        }

        tv.setOnClickListener(v -> {
            selectedDate = dateStr;
            buildCalendarGrid();
            loadForDate(dateStr);
        });

        return tv;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

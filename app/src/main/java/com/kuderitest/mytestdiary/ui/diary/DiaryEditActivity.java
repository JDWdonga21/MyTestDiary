package com.kuderitest.mytestdiary.ui.diary;

import com.kuderitest.mytestdiary.util.HelpUtil;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import androidx.core.view.WindowCompat;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.chip.Chip;
import com.kuderitest.mytestdiary.R;
import com.kuderitest.mytestdiary.data.entity.Attachment;
import com.kuderitest.mytestdiary.data.entity.JournalEntry;
import com.kuderitest.mytestdiary.data.entity.MomentNote;
import com.kuderitest.mytestdiary.data.entity.Tag;
import com.kuderitest.mytestdiary.data.repository.JournalRepository;
import com.kuderitest.mytestdiary.databinding.ActivityDiaryEditBinding;
import com.kuderitest.mytestdiary.util.DateUtil;
import com.kuderitest.mytestdiary.util.ImageUtil;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class DiaryEditActivity extends AppCompatActivity {

    private ActivityDiaryEditBinding binding;
    private JournalRepository repo;
    private String mode = "write"; // write, detail, modify, trash
    private int journalId = -1;
    private JournalEntry currentEntry;
    private String selectedDate;
    private int isFavorite = 0;
    private List<Integer> selectedTagIds = new ArrayList<>();
    private List<Attachment> attachments = new ArrayList<>();
    private AttachmentAdapter attachmentAdapter;

    private final ActivityResultLauncher<androidx.activity.result.PickVisualMediaRequest> photoLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    repo.getExecutor().execute(() -> {
                        String path = ImageUtil.copyImageToInternal(this, uri);
                        if (path != null && journalId > 0) {
                            Attachment att = new Attachment();
                            att.journalId = journalId;
                            att.filePath = path;
                            att.mimeType = "image/jpeg";
                            att.sortOrder = attachments.size();
                            long id = repo.saveAttachment(att);
                            att.id = (int) id;
                            runOnUiThread(() -> {
                                attachments.add(att);
                                attachmentAdapter.notifyItemInserted(attachments.size() - 1);
                            });
                        }
                    });
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), true);
        binding = ActivityDiaryEditBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repo = new JournalRepository(this);

        mode = getIntent().getStringExtra("mode");
        if (mode == null) mode = "write";
        journalId = getIntent().getIntExtra("journalId", -1);
        selectedDate = getIntent().getStringExtra("date");
        if (selectedDate == null) selectedDate = DateUtil.today();

        setupToolbar();
        setupAttachmentRecycler();
        setupDatePicker();

        binding.etRecordDate.setText(selectedDate);

        if (journalId > 0) {
            loadJournal();
        } else {
            setEditMode(true);
            // write 모드: 순간 메모가 있으면 자동으로 불러오기 다이얼로그 표시
            if (mode.equals("write")) {
                promptMomentsIfAny();
            }
        }

        // 감사 일기 초기 3칸
        addGratitudeFields(3, null);
        binding.btnAddGratitude.setOnClickListener(v -> addGratitudeField("", true));

        binding.btnSave.setOnClickListener(v -> saveJournal());
        binding.btnFavorite.setOnClickListener(v -> toggleFavorite());
        binding.btnAddPhoto.setOnClickListener(v -> pickPhoto());
        binding.btnAddTag.setOnClickListener(v -> showTagDialog());
        binding.btnLoadMoments.setOnClickListener(v -> showMomentPickerDialog());
    }

    private void promptMomentsIfAny() {
        repo.getExecutor().execute(() -> {
            List<MomentNote> notes = repo.getMomentNotesByDate(selectedDate);
            if (!notes.isEmpty()) {
                runOnUiThread(() -> showMomentPickerDialogWith(notes));
            }
        });
    }

    private void setupToolbar() {
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        switch (mode) {
            case "detail": binding.toolbar.setTitle("일기 상세"); break;
            case "modify": binding.toolbar.setTitle("일기 수정"); break;
            case "trash":  binding.toolbar.setTitle("휴지통"); break;
            default:       binding.toolbar.setTitle("일기 작성"); break;
        }
        // 상세보기 모드에서 수정 메뉴
        if (mode.equals("detail")) {
            binding.toolbar.inflateMenu(R.menu.menu_diary_detail);
            binding.toolbar.setOnMenuItemClickListener(item -> {
                int id = item.getItemId();
                if (id == R.id.action_edit) {
                    mode = "modify";
                    binding.toolbar.setTitle("일기 수정");
                    setEditMode(true);
                    return true;
                } else if (id == R.id.action_delete) {
                    confirmDelete();
                    return true;
                } else if (id == R.id.action_help) {
                    HelpUtil.show(this, HelpUtil.DIARY_DETAIL);
                    return true;
                }
                return false;
            });
        } else if (mode.equals("trash")) {
            binding.toolbar.inflateMenu(R.menu.menu_diary_trash);
            binding.toolbar.setOnMenuItemClickListener(item -> {
                int id = item.getItemId();
                if (id == R.id.action_restore) {
                    confirmRestore();
                    return true;
                } else if (id == R.id.action_hard_delete) {
                    confirmHardDelete();
                    return true;
                } else if (id == R.id.action_help) {
                    HelpUtil.show(this, HelpUtil.DIARY_TRASH);
                    return true;
                }
                return false;
            });
        } else {
            binding.toolbar.inflateMenu(R.menu.menu_help);
            binding.toolbar.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == R.id.action_help) {
                    HelpUtil.show(this, HelpUtil.DIARY_WRITE);
                    return true;
                }
                return false;
            });
        }
    }

    private void setupAttachmentRecycler() {
        attachmentAdapter = new AttachmentAdapter(attachments, att -> {
            // 삭제
            repo.getExecutor().execute(() -> {
                repo.deleteAttachment(att.id);
                ImageUtil.deleteImage(att.filePath);
                runOnUiThread(() -> {
                    int idx = attachments.indexOf(att);
                    if (idx >= 0) {
                        attachments.remove(idx);
                        attachmentAdapter.notifyItemRemoved(idx);
                    }
                });
            });
        });
        binding.rvAttachments.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        binding.rvAttachments.setAdapter(attachmentAdapter);
    }

    private void setupDatePicker() {
        binding.etRecordDate.setOnClickListener(v -> {
            if (!mode.equals("detail") && !mode.equals("trash")) {
                String[] parts = selectedDate.split("-");
                int y = Integer.parseInt(parts[0]);
                int m = Integer.parseInt(parts[1]) - 1;
                int d = Integer.parseInt(parts[2]);
                new DatePickerDialog(this, (dp, year, month, day) -> {
                    selectedDate = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, day);
                    binding.etRecordDate.setText(selectedDate);
                }, y, m, d).show();
            }
        });
    }

    private void loadJournal() {
        repo.getExecutor().execute(() -> {
            currentEntry = repo.getById(journalId);
            List<Tag> tags = repo.getTagsForJournal(journalId);
            List<Attachment> atts = repo.getAttachments(journalId);
            runOnUiThread(() -> {
                if (currentEntry == null) { finish(); return; }
                selectedDate = currentEntry.recordDate;
                isFavorite = currentEntry.isFavorite;
                binding.etRecordDate.setText(currentEntry.recordDate);
                binding.etTitle.setText(currentEntry.title);
                binding.etContent.setText(currentEntry.content);
                setWeatherRadio(currentEntry.weatherType);
                setMoodRadio(currentEntry.moodScore);
                binding.btnFavorite.setText(isFavorite == 1 ? "★" : "☆");
                for (Tag t : tags) addTagChip(t, false);
                attachments.addAll(atts);
                attachmentAdapter.notifyDataSetChanged();
                // 감사 일기 복원
                binding.llGratitudeContainer.removeAllViews();
                if (currentEntry.gratitude != null && !currentEntry.gratitude.isEmpty()) {
                    String[] lines = currentEntry.gratitude.split("\n", -1);
                    addGratitudeFields(Math.max(3, lines.length), lines);
                } else {
                    addGratitudeFields(3, null);
                }
                boolean isReadOnly = mode.equals("detail") || mode.equals("trash");
                setEditMode(!isReadOnly);
            });
        });
    }

    private void setEditMode(boolean editable) {
        binding.etTitle.setEnabled(editable);
        binding.etContent.setEnabled(editable);
        binding.etRecordDate.setEnabled(editable);
        for (int i = 0; i < binding.rgWeather.getChildCount(); i++)
            binding.rgWeather.getChildAt(i).setEnabled(editable);
        for (int i = 0; i < binding.rgMood.getChildCount(); i++)
            binding.rgMood.getChildAt(i).setEnabled(editable);
        binding.btnSave.setVisibility(editable ? View.VISIBLE : View.GONE);
        binding.btnAddPhoto.setVisibility(editable ? View.VISIBLE : View.GONE);
        binding.btnAddTag.setVisibility(editable ? View.VISIBLE : View.GONE);
        binding.btnFavorite.setVisibility(editable ? View.VISIBLE : View.GONE);
        binding.btnLoadMoments.setVisibility(editable ? View.VISIBLE : View.GONE);
        binding.btnAddGratitude.setVisibility(editable ? View.VISIBLE : View.GONE);
        for (int i = 0; i < binding.llGratitudeContainer.getChildCount(); i++) {
            View child = binding.llGratitudeContainer.getChildAt(i);
            if (child instanceof LinearLayout) {
                EditText et = ((LinearLayout) child).findViewWithTag("gratitude_input");
                if (et != null) et.setEnabled(editable);
            }
        }
    }

    private void saveJournal() {
        String title = binding.etTitle.getText() != null ? binding.etTitle.getText().toString().trim() : "";
        String content = binding.etContent.getText() != null ? binding.etContent.getText().toString().trim() : "";

        if (content.isEmpty()) {
            Toast.makeText(this, "내용을 입력해 주세요.", Toast.LENGTH_SHORT).show();
            return;
        }

        int weatherType = getWeatherType();
        int moodScore = getMoodScore();
        String gratitude = collectGratitude();

        repo.getExecutor().execute(() -> {
            if (currentEntry == null) {
                JournalEntry entry = new JournalEntry();
                entry.recordDate = selectedDate;
                entry.title = title;
                entry.content = content;
                entry.weatherType = weatherType;
                entry.moodScore = moodScore;
                entry.isFavorite = isFavorite;
                entry.gratitude = gratitude;
                long newId = repo.saveJournal(entry);
                journalId = (int) newId;
                repo.setTagsForJournal(journalId, selectedTagIds);
            } else {
                currentEntry.recordDate = selectedDate;
                currentEntry.title = title;
                currentEntry.content = content;
                currentEntry.weatherType = weatherType;
                currentEntry.moodScore = moodScore;
                currentEntry.isFavorite = isFavorite;
                currentEntry.gratitude = gratitude;
                repo.updateJournal(currentEntry);
                repo.setTagsForJournal(journalId, selectedTagIds);
            }
            runOnUiThread(() -> {
                Toast.makeText(this, "저장되었습니다.", Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }

    private void toggleFavorite() {
        isFavorite = isFavorite == 1 ? 0 : 1;
        binding.btnFavorite.setText(isFavorite == 1 ? "★" : "☆");
    }

    private void pickPhoto() {
        if (journalId < 0) {
            // 새 글이면 먼저 임시 저장
            String title = binding.etTitle.getText() != null ? binding.etTitle.getText().toString().trim() : "";
            String content = binding.etContent.getText() != null ? binding.etContent.getText().toString().trim() : "";
            JournalEntry entry = new JournalEntry();
            entry.recordDate = selectedDate;
            entry.title = title;
            entry.content = content.isEmpty() ? "(임시 저장)" : content;
            entry.weatherType = getWeatherType();
            entry.moodScore = getMoodScore();
            entry.isFavorite = isFavorite;
            repo.getExecutor().execute(() -> {
                journalId = (int) repo.saveJournal(entry);
                currentEntry = repo.getById(journalId);
                runOnUiThread(this::launchPhotoPicker);
            });
        } else {
            launchPhotoPicker();
        }
    }

    private void launchPhotoPicker() {
        photoLauncher.launch(new androidx.activity.result.PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
            .setTitle("일기 삭제")
            .setMessage("이 일기를 휴지통으로 이동하시겠습니까?")
            .setPositiveButton("삭제", (d, w) -> {
                repo.getExecutor().execute(() -> {
                    repo.softDeleteJournal(journalId);
                    runOnUiThread(() -> {
                        Toast.makeText(this, "휴지통으로 이동했습니다.", Toast.LENGTH_SHORT).show();
                        finish();
                    });
                });
            })
            .setNegativeButton("취소", null)
            .show();
    }

    private void confirmRestore() {
        new AlertDialog.Builder(this)
            .setTitle("일기 복원")
            .setMessage("이 일기를 복원하시겠습니까?")
            .setPositiveButton("복원", (d, w) -> {
                repo.getExecutor().execute(() -> {
                    repo.restoreJournal(journalId);
                    runOnUiThread(() -> {
                        Toast.makeText(this, "일기를 복원했습니다.", Toast.LENGTH_SHORT).show();
                        finish();
                    });
                });
            })
            .setNegativeButton("취소", null)
            .show();
    }

    private void confirmHardDelete() {
        new AlertDialog.Builder(this)
            .setTitle("완전 삭제")
            .setMessage("이 일기를 완전히 삭제합니다.\n이 작업은 되돌릴 수 없습니다.")
            .setPositiveButton("삭제", (d, w) -> {
                repo.getExecutor().execute(() -> {
                    repo.hardDeleteJournal(journalId);
                    runOnUiThread(() -> {
                        Toast.makeText(this, "완전히 삭제되었습니다.", Toast.LENGTH_SHORT).show();
                        finish();
                    });
                });
            })
            .setNegativeButton("취소", null)
            .show();
    }

    private void showTagDialog() {
        repo.getExecutor().execute(() -> {
            List<Tag> allTags = repo.getAllTags();
            runOnUiThread(() -> {
                // 새 태그 입력
                android.widget.EditText et = new android.widget.EditText(this);
                et.setHint("새 태그 이름");
                new AlertDialog.Builder(this)
                    .setTitle("태그 추가")
                    .setView(et)
                    .setPositiveButton("추가", (d, w) -> {
                        String name = et.getText().toString().trim();
                        if (!name.isEmpty()) {
                            repo.getExecutor().execute(() -> {
                                Tag tag = new Tag();
                                tag.name = name;
                                tag.colorHex = "#448AFF";
                                long tagId = repo.saveTag(tag);
                                tag.id = (int) tagId;
                                selectedTagIds.add(tag.id);
                                runOnUiThread(() -> addTagChip(tag, true));
                            });
                        }
                    })
                    .setNegativeButton("취소", null)
                    .show();
            });
        });
    }

    private void addTagChip(Tag tag, boolean removable) {
        Chip chip = new Chip(this);
        chip.setText(tag.name);
        chip.setCloseIconVisible(removable);
        if (removable) {
            chip.setOnCloseIconClickListener(v -> {
                binding.chipGroupTags.removeView(chip);
                selectedTagIds.remove((Integer) tag.id);
            });
            if (!selectedTagIds.contains(tag.id)) selectedTagIds.add(tag.id);
        }
        binding.chipGroupTags.addView(chip);
    }

    private int getWeatherType() {
        int checked = binding.rgWeather.getCheckedRadioButtonId();
        if (checked == R.id.rb_sun) return 0;
        if (checked == R.id.rb_partly) return 1;
        if (checked == R.id.rb_cloud) return 2;
        if (checked == R.id.rb_dark_cloud) return 3;
        if (checked == R.id.rb_rain) return 4;
        if (checked == R.id.rb_snow) return 5;
        return -1;
    }

    private int getMoodScore() {
        int checked = binding.rgMood.getCheckedRadioButtonId();
        if (checked == R.id.rb_mood1) return 1;
        if (checked == R.id.rb_mood2) return 2;
        if (checked == R.id.rb_mood3) return 3;
        if (checked == R.id.rb_mood4) return 4;
        if (checked == R.id.rb_mood5) return 5;
        return 0;
    }

    private void setWeatherRadio(int type) {
        int[] ids = {R.id.rb_sun, R.id.rb_partly, R.id.rb_cloud, R.id.rb_dark_cloud, R.id.rb_rain, R.id.rb_snow};
        if (type >= 0 && type < ids.length) binding.rgWeather.check(ids[type]);
    }

    private void setMoodRadio(int score) {
        int[] ids = {0, R.id.rb_mood1, R.id.rb_mood2, R.id.rb_mood3, R.id.rb_mood4, R.id.rb_mood5};
        if (score >= 1 && score <= 5) binding.rgMood.check(ids[score]);
    }

    // 감사 일기 필드를 count개 추가, values가 있으면 채움
    private void addGratitudeFields(int count, String[] values) {
        for (int i = 0; i < count; i++) {
            String val = (values != null && i < values.length) ? values[i] : "";
            addGratitudeField(val, false);
        }
    }

    private void addGratitudeField(String initialText, boolean requestFocus) {
        int index = binding.llGratitudeContainer.getChildCount() + 1;

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        rowParams.bottomMargin = 4;
        row.setLayoutParams(rowParams);

        // 번호 텍스트
        android.widget.TextView tvNum = new android.widget.TextView(this);
        tvNum.setText(index + ". ");
        tvNum.setTextSize(14f);
        tvNum.setTextColor(0xFF448AFF);
        tvNum.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams numParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        tvNum.setLayoutParams(numParams);
        row.addView(tvNum);

        // 입력창
        EditText et = new EditText(this);
        et.setTag("gratitude_input");
        et.setHint("감사한 일을 적어보세요");
        et.setText(initialText);
        et.setTextSize(14f);
        et.setSingleLine(true);
        et.setInputType(InputType.TYPE_CLASS_TEXT);
        et.setBackground(null);
        LinearLayout.LayoutParams etParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        et.setLayoutParams(etParams);
        row.addView(et);

        binding.llGratitudeContainer.addView(row);

        if (requestFocus) et.requestFocus();
    }

    private String collectGratitude() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < binding.llGratitudeContainer.getChildCount(); i++) {
            View child = binding.llGratitudeContainer.getChildAt(i);
            if (child instanceof LinearLayout) {
                EditText et = ((LinearLayout) child).findViewWithTag("gratitude_input");
                if (et != null) {
                    String text = et.getText().toString().trim();
                    if (i > 0) sb.append("\n");
                    sb.append(text);
                }
            }
        }
        // 모두 비어있으면 null 반환
        String result = sb.toString().replace("\n", "").trim();
        return result.isEmpty() ? null : sb.toString();
    }

    private void showMomentPickerDialog() {
        repo.getExecutor().execute(() -> {
            List<MomentNote> notes = repo.getMomentNotesByDate(selectedDate);
            runOnUiThread(() -> {
                if (notes.isEmpty()) {
                    Toast.makeText(this, "이 날의 순간 메모가 없습니다.", Toast.LENGTH_SHORT).show();
                    return;
                }
                showMomentPickerDialogWith(notes);
            });
        });
    }

    private void showMomentPickerDialogWith(List<MomentNote> notes) {
        java.text.SimpleDateFormat timeFmt =
            new java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault());
        String[] items = new String[notes.size()];
        boolean[] checked = new boolean[notes.size()];
        for (int i = 0; i < notes.size(); i++) {
            items[i] = timeFmt.format(new java.util.Date(notes.get(i).recordedAt))
                + "  " + notes.get(i).content;
        }
        new AlertDialog.Builder(this)
            .setTitle("순간 메모를 일기에 반영할까요?")
            .setMultiChoiceItems(items, checked, (dialog, which, isChecked) ->
                checked[which] = isChecked)
            .setPositiveButton("삽입", (dialog, w) -> {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < notes.size(); i++) {
                    if (checked[i]) {
                        sb.append("[")
                          .append(timeFmt.format(new java.util.Date(notes.get(i).recordedAt)))
                          .append("] ")
                          .append(notes.get(i).content)
                          .append("\n");
                    }
                }
                if (sb.length() > 0) {
                    String current = binding.etContent.getText() != null
                        ? binding.etContent.getText().toString() : "";
                    String separator = current.isEmpty() ? "" : "\n\n";
                    binding.etContent.setText(current + separator + sb.toString().trim());
                }
            })
            .setNegativeButton("건너뛰기", null)
            .show();
    }
}

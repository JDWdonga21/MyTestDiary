package com.kuderitest.mytestdiary.sync;

import android.content.Context;
import android.util.Log;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.kuderitest.mytestdiary.data.db.AppDatabase;
import com.kuderitest.mytestdiary.data.entity.JournalEntry;
import com.kuderitest.mytestdiary.data.entity.MomentNote;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SyncManager {

    private static final String TAG = "SyncManager";
    private static SyncManager instance;

    private final FirebaseFirestore db;
    private final FirebaseAuth auth;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private AppDatabase localDb;

    private SyncManager() {
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
    }

    public static SyncManager getInstance() {
        if (instance == null) instance = new SyncManager();
        return instance;
    }

    public void init(Context context) {
        localDb = AppDatabase.getInstance(context);
    }

    public boolean isSignedIn() {
        return auth.getCurrentUser() != null;
    }

    public FirebaseUser getCurrentUser() {
        return auth.getCurrentUser();
    }

    private String uid() {
        FirebaseUser user = auth.getCurrentUser();
        return user != null ? user.getUid() : null;
    }

    // ── 일기 ──────────────────────────────────────────

    public void uploadJournal(JournalEntry entry) {
        String uid = uid();
        if (uid == null) return;
        Map<String, Object> data = journalToMap(entry);
        db.collection("users").document(uid)
                .collection("journals").document(String.valueOf(entry.id))
                .set(data, SetOptions.merge())
                .addOnFailureListener(e -> Log.e(TAG, "uploadJournal failed", e));
    }

    public void deleteJournalCloud(int journalId, String updatedAt) {
        String uid = uid();
        if (uid == null) return;
        Map<String, Object> data = new HashMap<>();
        data.put("isDeleted", 1);
        data.put("updatedAt", updatedAt);
        db.collection("users").document(uid)
                .collection("journals").document(String.valueOf(journalId))
                .set(data, SetOptions.merge())
                .addOnFailureListener(e -> Log.e(TAG, "deleteJournalCloud failed", e));
    }

    // ── 순간 메모 ──────────────────────────────────────

    public void uploadMomentNote(MomentNote note) {
        String uid = uid();
        if (uid == null) return;
        Map<String, Object> data = momentToMap(note);
        db.collection("users").document(uid)
                .collection("moments").document(String.valueOf(note.id))
                .set(data, SetOptions.merge())
                .addOnFailureListener(e -> Log.e(TAG, "uploadMomentNote failed", e));
    }

    public void deleteMomentCloud(int noteId, long updatedAt) {
        String uid = uid();
        if (uid == null) return;
        Map<String, Object> data = new HashMap<>();
        data.put("isDeleted", 1);
        data.put("updatedAt", updatedAt);
        db.collection("users").document(uid)
                .collection("moments").document(String.valueOf(noteId))
                .set(data, SetOptions.merge())
                .addOnFailureListener(e -> Log.e(TAG, "deleteMomentCloud failed", e));
    }

    // ── 전체 동기화 (앱 시작 시 호출) ────────────────────

    public void syncFromCloud(Runnable onComplete) {
        String uid = uid();
        if (uid == null) { if (onComplete != null) onComplete.run(); return; }

        // 일기 동기화
        db.collection("users").document(uid).collection("journals")
                .get()
                .addOnSuccessListener(snapshots -> executor.execute(() -> {
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        try {
                            int id = Integer.parseInt(doc.getId());
                            JournalEntry cloud = mapToJournal(doc, id);
                            JournalEntry local = localDb.journalDao().getById(id);
                            if (local == null) {
                                localDb.journalDao().insert(cloud);
                            } else {
                                // 최신 updatedAt 우선
                                String localTime = local.updatedAt != null ? local.updatedAt : "";
                                String cloudTime = cloud.updatedAt != null ? cloud.updatedAt : "";
                                if (cloudTime.compareTo(localTime) > 0) {
                                    cloud.id = id;
                                    localDb.journalDao().update(cloud);
                                }
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "journal sync error", e);
                        }
                    }
                    syncMomentsFromCloud(uid, onComplete);
                }))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "journal fetch failed", e);
                    if (onComplete != null) onComplete.run();
                });
    }

    private void syncMomentsFromCloud(String uid, Runnable onComplete) {
        db.collection("users").document(uid).collection("moments")
                .get()
                .addOnSuccessListener(snapshots -> executor.execute(() -> {
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        try {
                            int id = Integer.parseInt(doc.getId());
                            MomentNote cloud = mapToMoment(doc, id);
                            MomentNote local = localDb.momentNoteDao().getById(id);
                            if (local == null) {
                                if (cloud.isDeleted == 0) localDb.momentNoteDao().insert(cloud);
                            } else {
                                if (cloud.updatedAt > local.updatedAt) {
                                    cloud.id = id;
                                    if (cloud.isDeleted == 1) {
                                        localDb.momentNoteDao().deleteById(id);
                                    } else {
                                        localDb.momentNoteDao().update(cloud);
                                    }
                                }
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "moment sync error", e);
                        }
                    }
                    if (onComplete != null) onComplete.run();
                }))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "moment fetch failed", e);
                    if (onComplete != null) onComplete.run();
                });
    }

    // 로컬 데이터를 클라우드로 전부 업로드 (첫 로그인 시)
    public void uploadAllToCloud() {
        String uid = uid();
        if (uid == null || localDb == null) return;
        executor.execute(() -> {
            List<JournalEntry> journals = localDb.journalDao().getAll();
            for (JournalEntry e : journals) uploadJournal(e);
            List<MomentNote> moments = localDb.momentNoteDao().getAll();
            for (MomentNote m : moments) uploadMomentNote(m);
        });
    }

    // ── 변환 헬퍼 ─────────────────────────────────────

    private Map<String, Object> journalToMap(JournalEntry e) {
        Map<String, Object> m = new HashMap<>();
        m.put("recordDate", e.recordDate);
        m.put("title", e.title);
        m.put("content", e.content);
        m.put("weatherType", e.weatherType);
        m.put("moodScore", e.moodScore);
        m.put("isFavorite", e.isFavorite);
        m.put("isDeleted", e.isDeleted);
        m.put("gratitude", e.gratitude);
        m.put("createdAt", e.createdAt);
        m.put("updatedAt", e.updatedAt);
        return m;
    }

    private JournalEntry mapToJournal(DocumentSnapshot doc, int id) {
        JournalEntry e = new JournalEntry();
        e.id = id;
        e.recordDate = doc.getString("recordDate");
        e.title = doc.getString("title");
        e.content = doc.getString("content");
        e.weatherType = doc.getLong("weatherType") != null ? doc.getLong("weatherType").intValue() : 0;
        e.moodScore = doc.getLong("moodScore") != null ? doc.getLong("moodScore").intValue() : 0;
        e.isFavorite = doc.getLong("isFavorite") != null ? doc.getLong("isFavorite").intValue() : 0;
        e.isDeleted = doc.getLong("isDeleted") != null ? doc.getLong("isDeleted").intValue() : 0;
        e.gratitude = doc.getString("gratitude");
        e.createdAt = doc.getString("createdAt");
        e.updatedAt = doc.getString("updatedAt");
        return e;
    }

    private Map<String, Object> momentToMap(MomentNote n) {
        Map<String, Object> m = new HashMap<>();
        m.put("recordDate", n.recordDate);
        m.put("recordedAt", n.recordedAt);
        m.put("content", n.content);
        m.put("updatedAt", n.updatedAt);
        m.put("isDeleted", n.isDeleted);
        return m;
    }

    private MomentNote mapToMoment(DocumentSnapshot doc, int id) {
        MomentNote n = new MomentNote();
        n.id = id;
        n.recordDate = doc.getString("recordDate");
        n.recordedAt = doc.getLong("recordedAt") != null ? doc.getLong("recordedAt") : 0;
        n.content = doc.getString("content");
        n.updatedAt = doc.getLong("updatedAt") != null ? doc.getLong("updatedAt") : 0;
        n.isDeleted = doc.getLong("isDeleted") != null ? doc.getLong("isDeleted").intValue() : 0;
        return n;
    }
}

# ARCHITECTURE.md

## 프로젝트 개요

- 앱 이름: 달밤의 다이어리 (Life Log)
- 패키지: com.kuderitest.mytestdiary
- 플랫폼: Android (minSdk 21, targetSdk 36)
- 언어: Java
- DB: Room ORM (SQLite)

---

## 기술 스택

| 영역 | 기술 |
|------|------|
| 언어 | Java |
| UI | Fragment + ViewBinding + Material Design 3 |
| DB | Room ORM (SQLite) |
| 이미지 | Glide |
| 광고 | Google AdMob |
| 빌드 | Gradle 8.8 + AGP 8.1.0 |

---

## 패키지 구조

```
com.kuderitest.mytestdiary/
├── data/
│   ├── db/
│   │   ├── AppDatabase.java          # Room DB 싱글턴
│   │   └── migration/                # DB 마이그레이션
│   ├── entity/                       # Room Entity 클래스
│   ├── dao/                          # Room DAO 인터페이스
│   └── repository/                   # Repository 클래스
├── ui/
│   ├── main/
│   │   └── MainActivity.java         # 하단 내비게이션 호스트
│   ├── today/
│   │   └── TodayFragment.java
│   ├── calendar/
│   │   └── CalendarFragment.java
│   ├── records/
│   │   ├── RecordsFragment.java
│   │   └── DiaryListAdapter.java
│   ├── stats/
│   │   └── StatsFragment.java
│   ├── settings/
│   │   └── SettingsFragment.java
│   └── diary/
│       └── DiaryEditActivity.java    # 일기 작성/수정/상세
├── model/                            # 기존 DiaryModel 대체 → Entity 사용
└── util/
    ├── BackupUtil.java
    ├── DateUtil.java
    └── ImageUtil.java
```

---

## 화면 구성

```
MainActivity (하단 내비게이션)
├── TodayFragment       — 오늘 날짜 종합 기록
├── CalendarFragment    — 월간 달력
├── RecordsFragment     — 전체 일기 목록 + 검색
├── StatsFragment       — 통계 (Phase 1: 기본)
└── SettingsFragment    — 설정 (테마, 백업, 보안)

DiaryEditActivity       — 일기 작성/수정/상세보기 (별도 Activity)
```

---

## 데이터 흐름

```
UI Fragment/Activity
    ↓ ↑
Repository
    ↓ ↑
Room DAO
    ↓ ↑
SQLite DB
```

---

## DB 마이그레이션

기존 `DiaryInfo` 테이블 → 새 스키마로 마이그레이션
- DB_VERSION 1 → 2
- 기존 데이터를 `JournalEntry` 테이블로 이전
- 마이그레이션 실패 시 fallbackToDestructiveMigration 미사용 (데이터 보호)

---

## 확장성 설계 원칙

- Repository 패턴으로 데이터 접근 추상화
- Entity와 UI 모델 분리
- 모듈별 Fragment 독립
- Phase 2~3 기능 추가 시 기존 코드 최소 수정

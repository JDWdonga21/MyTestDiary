# TASKS.md

## Phase 1 — 기본 다이어리 MVP

### 1. 프로젝트 기반 설정
- [x] Gradle 버전 업그레이드 (8.8)
- [x] AGP 8.3.2, compileSdk/targetSdk 34
- [x] AdMob 연동
- [x] Room, Glide, ViewBinding 의존성 추가
- [x] 패키지 구조 재편

### 2. 데이터베이스
- [x] Room Entity 작성 (JournalEntry, Tag, JournalTag, Attachment, AppSettings)
- [x] DAO 작성
- [x] AppDatabase 싱글턴 작성
- [x] DB 마이그레이션 (v1 → v2, 기존 DiaryInfo 데이터 보존)
- [x] Repository 작성

### 3. 하단 내비게이션
- [x] MainActivity 재설계 (BottomNavigationView + NavGraph)
- [x] 5개 Fragment 기본 틀 생성 (오늘, 달력, 기록, 통계, 설정)

### 4. 오늘 화면 (TodayFragment)
- [x] 현재 날짜 표시
- [x] 오늘의 일기 목록
- [x] 날짜 이동 시 해당 날짜 기록 조회

### 5. 월간 달력 (CalendarFragment)
- [x] 월간 달력 표시
- [x] 일기 작성 여부 표시 (점 표시)
- [x] 날짜 선택 시 해당 날짜 기록 이동

### 6. 일기 CRUD (DiaryEditActivity)
- [x] 작성 / 수정 / 상세보기 모드
- [x] 제목 + 본문
- [x] 날씨 선택
- [x] 감정 점수 선택 (1~5)
- [x] 태그 추가/삭제
- [x] 사진 첨부 (갤러리 선택, 썸네일)
- [x] 즐겨찾기
- [x] 소프트 삭제 (휴지통)

### 7. 기록 화면 (RecordsFragment)
- [x] 전체 일기 목록 (최신순)
- [x] 전체 텍스트 검색
- [x] 즐겨찾기 필터
- [x] 휴지통 필터

### 8. 통계 화면 (StatsFragment)
- [x] 일기 작성 횟수
- [x] 감정 평균

### 9. 설정 화면 (SettingsFragment)
- [x] 다크모드 / 라이트모드 / 시스템 연동
- [x] 백업 (JSON 내보내기)
- [x] 복원 (JSON 가져오기)

### 10. 검증
- [x] 빌드 성공
- [ ] 기존 데이터 마이그레이션 확인
- [ ] CRUD 동작 확인
- [ ] 사진 첨부 확인
- [ ] 검색 확인
- [ ] 백업/복원 확인

---

## Phase 2 — 일상 관리 기능 (예정)
- 일정 관리, 반복 일정
- 할 일 관리
- 습관 트래커
- 감정 트래커
- 10초 다이어리
- 알림

## Phase 3 — 차별화 기능 (예정)
- 모듈형 다이어리
- 커스텀 트래커
- 사용자 정의 템플릿
- 목표 관리
- 과거의 오늘
- 연간 히트맵
- 통계 고도화
- 데이터 내보내기

## Phase 4 — 고도화 (예정)
- AI 기능
- 클라우드 동기화
- 위젯

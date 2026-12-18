package com.kuderitest.mytestdiary.util;

import android.content.Context;

import androidx.appcompat.app.AlertDialog;

public final class HelpUtil {

    public static final String TODAY = "today";
    public static final String CALENDAR = "calendar";
    public static final String RECORDS = "records";
    public static final String STATS = "stats";
    public static final String SETTINGS = "settings";
    public static final String DIARY_WRITE = "diary_write";
    public static final String DIARY_DETAIL = "diary_detail";
    public static final String DIARY_TRASH = "diary_trash";

    private HelpUtil() {}

    public static void show(Context context, String screen) {
        String title;
        String message;
        switch (screen) {
            case TODAY:
                title = "오늘 화면 도움말";
                message = "• < > 버튼으로 날짜를 이동해 지난 날짜의 기록도 볼 수 있습니다.\n\n"
                        + "• [일기] 탭: 그날의 일기를 작성하고, 작성한 일기는 미리보기로 확인합니다. 미리보기를 누르면 상세 화면으로 이동합니다.\n\n"
                        + "• [순간 메모] 탭: 하루 중 떠오르는 생각을 300자 이내로 짧게 남깁니다. 연필 아이콘으로 수정, 휴지통 아이콘으로 삭제할 수 있습니다.";
                break;
            case CALENDAR:
                title = "달력 화면 도움말";
                message = "• 일기가 있는 날짜는 강조 색으로 표시됩니다.\n\n"
                        + "• 날짜를 누르면 아래에 그날의 일기와 순간 메모가 표시됩니다.\n\n"
                        + "• 상단의 연도 또는 월을 누르면 원하는 연도/월로 빠르게 이동할 수 있습니다.\n\n"
                        + "• < > 버튼으로 이전/다음 달로 이동합니다.";
                break;
            case RECORDS:
                title = "기록 화면 도움말";
                message = "• [일기] 탭: 작성한 모든 일기를 검색하고 모아봅니다.\n"
                        + "   - 검색창에 제목이나 내용을 입력해 찾을 수 있습니다.\n"
                        + "   - 전체 / 즐겨찾기 / 휴지통 필터로 구분해 볼 수 있습니다.\n\n"
                        + "• 휴지통: 삭제한 일기가 보관됩니다. 일기를 열어 복원하거나 완전 삭제할 수 있고, 상단 버튼으로 선택 삭제 또는 전체 비우기가 가능합니다. 완전 삭제하면 되돌릴 수 없습니다.\n\n"
                        + "• [순간 메모] 탭: 과거의 순간 메모를 모아보고 수정/삭제할 수 있습니다.";
                break;
            case STATS:
                title = "통계 화면 도움말";
                message = "• 총 일기 수: 지금까지 작성한 일기의 개수입니다. 휴지통의 일기는 제외됩니다.\n\n"
                        + "• 평균 감정 점수: 일기에 기록한 감정 점수(1~5)의 평균입니다. 감정을 선택하지 않은 일기는 계산에서 제외됩니다.";
                break;
            case SETTINGS:
                title = "설정 화면 도움말";
                message = "• 클라우드 동기화: Google 계정으로 로그인하면 일기와 순간 메모가 다른 기기와 동기화됩니다. 로그인하지 않아도 앱은 기기에 저장하며 정상 동작합니다.\n\n"
                        + "• 테마: 시스템 설정 / 라이트 / 다크 모드 중에서 선택합니다.\n\n"
                        + "• JSON 백업: 일기 데이터를 파일로 내보내거나, 백업 파일에서 가져옵니다. 가져온 뒤에는 앱을 다시 시작해 주세요.";
                break;
            case DIARY_DETAIL:
                title = "일기 상세 도움말";
                message = "• 상단의 [수정]을 누르면 내용을 고칠 수 있습니다.\n\n"
                        + "• [삭제]하면 휴지통으로 이동하며, 기록 탭의 휴지통에서 복원할 수 있습니다.";
                break;
            case DIARY_TRASH:
                title = "휴지통 일기 도움말";
                message = "• [복원]: 일기를 다시 원래 목록으로 되돌립니다.\n\n"
                        + "• [완전 삭제]: 일기를 영구 삭제합니다. 되돌릴 수 없습니다.";
                break;
            case DIARY_WRITE:
            default:
                title = "일기 작성 도움말";
                message = "• 날짜를 눌러 일기를 쓸 날짜를 바꿀 수 있습니다.\n\n"
                        + "• [순간 메모 불러오기]로 그날 남긴 순간 메모를 본문에 가져올 수 있습니다.\n\n"
                        + "• 감사 일기는 항목을 추가해 여러 개 적을 수 있고, 날씨와 감정 점수를 선택하면 통계에 반영됩니다.\n\n"
                        + "• 사진은 갤러리에서 선택해 첨부하며 앱 내부에 복사되어 저장됩니다. 태그로 일기를 분류할 수 있습니다.\n\n"
                        + "• 하단의 ☆로 즐겨찾기를 지정하고, [저장]을 누르면 완료됩니다. 로그인되어 있으면 자동으로 동기화됩니다.";
                break;
        }
        new AlertDialog.Builder(context)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("확인", null)
                .show();
    }
}

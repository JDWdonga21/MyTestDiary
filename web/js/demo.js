// ?demo 로 열었을 때 로그인 없이 화면을 확인하기 위한 샘플 데이터 (Firestore 에는 쓰지 않는다).
import { pad } from "./util.js";

const day = (offset) => { const d = new Date(); d.setDate(d.getDate() + offset); return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`; };

export default function demoData() {
  const ts = (o, hh = 21) => `${day(o)} ${pad(hh)}:10:00`;
  const base = Math.floor(Date.now() / 1000);
  const j = (n, o, title, content, mood, weather, fav = 0, del = 0) =>
    [base - n, { recordDate: day(o), title, content, gratitude: "건강한 하루\n맛있는 저녁", weatherType: weather, moodScore: mood, isFavorite: fav, isDeleted: del, createdAt: ts(o), updatedAt: ts(o) }];
  const t = Date.now();
  return {
    journals: [
      j(1, 0, "포근한 일요일", "오랜만에 느긋하게 보낸 하루였다. 창밖으로 눈이 내려서 따뜻한 차를 마시며 책을 읽었다.\n\n저녁에는 가족과 함께 식사를 했다.", 5, 5, 1),
      j(2, -1, "바쁜 금요일", "마감 때문에 정신없이 지나갔다. 그래도 끝내고 나니 후련하다.", 3, 2),
      j(3, -3, "비 오는 날", "하루 종일 비가 와서 우울했지만 커피가 맛있었다.", 2, 4, 1),
      j(4, -6, "산책", "공원을 한 시간 걸었다. 바람이 좋았다.", 4, 0),
      j(5, -9, "지운 일기", "휴지통에 있는 일기입니다.", 3, 1, 0, 1),
    ],
    moments: [
      [base - 11, { recordDate: day(0), recordedAt: t - 3600e3, content: "오늘 저녁은 뭘 먹지? 김치찌개가 땡긴다.", updatedAt: t, isDeleted: 0 }],
      [base - 12, { recordDate: day(0), recordedAt: t - 7200e3, content: "아침 햇살이 예쁘다.", updatedAt: t, isDeleted: 0 }],
      [base - 13, { recordDate: day(-1), recordedAt: t - 90000e3, content: "회의가 길어졌다. 다음엔 안건을 미리 정리하자.", updatedAt: t, isDeleted: 0 }],
    ],
  };
}

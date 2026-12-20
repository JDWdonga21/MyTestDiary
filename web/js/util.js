export const WEATHER = ["☀", "🌤", "☁", "🌧", "🌨", "❄"]; // 앱 weatherType 0~5, -1=미선택
export const WEATHER_LABEL = ["맑음", "구름 조금", "흐림", "먹구름", "비", "눈"];
export const MOOD = ["😞", "😕", "😐", "🙂", "😄"];        // 앱 moodScore 1~5, 0=미선택
export const MOOD_LABEL = ["매우 나쁨", "나쁨", "보통", "좋음", "매우 좋음"];

export const pad = (n) => String(n).padStart(2, "0");
export const todayStr = () => { const d = new Date(); return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`; };
// 앱과 같은 'yyyy-MM-dd HH:mm:ss' 형식 (문자열 비교로 최신 여부를 판단한다)
export const nowStr = () => { const d = new Date(); return `${todayStr()} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`; };

const DOW = ["일", "월", "화", "수", "목", "금", "토"];
export function formatKoDate(s) {
  const [y, m, d] = s.split("-").map(Number);
  return `${y}년 ${m}월 ${d}일 (${DOW[new Date(y, m - 1, d).getDay()]})`;
}
export const formatTime = (ms) => { const d = new Date(ms || 0); return `${pad(d.getHours())}:${pad(d.getMinutes())}`; };

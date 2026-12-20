import { auth, GoogleAuthProvider, signInWithPopup, onAuthStateChanged } from "./firebase.js";
import * as store from "./store.js";
import * as router from "./router.js";
import { applyTheme, toast } from "./ui.js";
import today from "./views/today.js";
import calendar from "./views/calendar.js";
import records from "./views/records.js";
import stats from "./views/stats.js";
import settings from "./views/settings.js";

applyTheme();
// 화면 추가: views/ 에 파일을 만들고 여기에 register() 한 줄만 추가한다. (메뉴 순서 = 등록 순서)
[today, calendar, records, stats, settings].forEach(router.register);

const $ = (id) => document.getElementById(id);
const demo = new URLSearchParams(location.search).has("demo");

store.setErrorHandler((e) => toast("데이터를 불러오지 못했습니다: " + e.message, true));
store.subscribe(router.update);

function showLogin() { $("login").hidden = false; $("shell").hidden = true; }
function showApp(user) {
  $("login").hidden = true; $("shell").hidden = false;
  $("useremail").textContent = user.email || "";
  router.start($("view"), $("nav"));
}

$("btn-signin").onclick = async () => {
  $("login-error").textContent = "";
  try { await signInWithPopup(auth, new GoogleAuthProvider()); }
  catch (e) { $("login-error").textContent = "로그인 실패: " + e.message; }
};

if (demo) {
  store.connectDemo((await import("./demo.js")).default());
  showApp(store.currentUser());
} else {
  onAuthStateChanged(auth, (user) => {
    if (user) { store.connect(user); showApp(user); }
    else { store.disconnect(); showLogin(); }
  });
}

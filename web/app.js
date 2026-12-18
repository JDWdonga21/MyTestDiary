import { initializeApp } from "https://www.gstatic.com/firebasejs/11.0.2/firebase-app.js";
import { getAuth, GoogleAuthProvider, signInWithPopup, signOut, onAuthStateChanged }
  from "https://www.gstatic.com/firebasejs/11.0.2/firebase-auth.js";
import { getFirestore, collection, doc, getDoc, setDoc, deleteDoc, onSnapshot }
  from "https://www.gstatic.com/firebasejs/11.0.2/firebase-firestore.js";
import { firebaseConfig } from "./firebase-config.js";

const WEATHER = ["☀", "🌤", "☁", "🌧", "🌨", "❄"]; // 앱의 weatherType 0~5, -1=미선택
const MOOD = ["😞", "😕", "😐", "🙂", "😄"];        // 앱의 moodScore 1~5, 0=미선택

const $ = (id) => document.getElementById(id);
const pad = (n) => String(n).padStart(2, "0");
const todayStr = () => { const d = new Date(); return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`; };
const nowStr = () => { const d = new Date(); return `${todayStr()} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`; };

const app = initializeApp(firebaseConfig);
const auth = getAuth(app);
const db = getFirestore(app);

let uid = null;
let unsubs = [];
const journals = new Map();   // id(string) -> data
const moments = new Map();
let selectedId = null;        // 선택/편집 중인 일기 id (null이면 신규)
let weather = -1, mood = 0, fav = 0;

function toast(msg) {
  const t = $("toast");
  t.textContent = msg;
  t.classList.add("show");
  setTimeout(() => t.classList.remove("show"), 2200);
}

const col = (name) => collection(db, "users", uid, name);
const ref = (name, id) => doc(db, "users", uid, name, String(id));

// 앱의 로컬 autoincrement id 와 충돌하지 않도록 초 단위 epoch 를 int 범위 id 로 사용
async function newId(name) {
  let id = Math.floor(Date.now() / 1000);
  while ((await getDoc(ref(name, id))).exists()) id++;
  return id;
}

// ── 인증 ──
$("btn-signin").onclick = async () => {
  $("login-error").textContent = "";
  try { await signInWithPopup(auth, new GoogleAuthProvider()); }
  catch (e) { $("login-error").textContent = "로그인 실패: " + e.message; }
};
$("btn-signout").onclick = () => signOut(auth);

onAuthStateChanged(auth, (user) => {
  unsubs.forEach((u) => u()); unsubs = [];
  journals.clear(); moments.clear();
  uid = user ? user.uid : null;
  $("login").hidden = !!user;
  $("app").hidden = !user;
  $("userbox").hidden = !user;
  if (!user) return;
  $("useremail").textContent = user.email;
  unsubs.push(onSnapshot(col("journals"), (snap) => {
    snap.docs.forEach((d) => journals.set(d.id, d.data()));
    snap.docChanges().filter((c) => c.type === "removed").forEach((c) => journals.delete(c.doc.id));
    renderJournals();
  }, (e) => toast("일기 불러오기 실패: " + e.message)));
  unsubs.push(onSnapshot(col("moments"), (snap) => {
    snap.docs.forEach((d) => moments.set(d.id, d.data()));
    snap.docChanges().filter((c) => c.type === "removed").forEach((c) => moments.delete(c.doc.id));
    renderMoments();
  }, (e) => toast("순간 메모 불러오기 실패: " + e.message)));
});

// ── 탭 ──
document.querySelectorAll(".tab").forEach((b) => b.onclick = () => {
  document.querySelectorAll(".tab").forEach((x) => x.classList.toggle("active", x === b));
  $("pane-journals").hidden = b.dataset.tab !== "journals";
  $("pane-moments").hidden = b.dataset.tab !== "moments";
});

// ── 일기 목록 ──
const filterMode = () => document.querySelector('input[name="filter"]:checked').value;
$("search").oninput = renderJournals;
document.querySelectorAll('input[name="filter"]').forEach((r) => r.onchange = renderJournals);

function renderJournals() {
  const q = $("search").value.trim().toLowerCase();
  const mode = filterMode();
  const rows = [...journals.entries()].filter(([, j]) => {
    if (!j.recordDate) return false;
    const trashed = j.isDeleted === 1;
    if (mode === "trash") { if (!trashed) return false; }
    else if (trashed || j.isDeleted === 2) return false;
    if (mode === "fav" && j.isFavorite !== 1) return false;
    if (q && !((j.title || "") + " " + (j.content || "")).toLowerCase().includes(q)) return false;
    return true;
  }).sort(([, a], [, b]) =>
    (b.recordDate || "").localeCompare(a.recordDate || "") || (b.createdAt || "").localeCompare(a.createdAt || ""));

  const ul = $("journal-list");
  ul.replaceChildren();
  if (!rows.length) { const li = document.createElement("li"); li.textContent = "일기가 없습니다."; ul.append(li); }
  rows.forEach(([id, j]) => {
    const li = document.createElement("li");
    if (id === selectedId) li.className = "sel";
    const meta = document.createElement("div"); meta.className = "meta";
    meta.textContent = j.recordDate + (j.isFavorite === 1 ? "  ★" : "");
    const t = document.createElement("div"); t.className = "t"; t.textContent = j.title || "(제목 없음)";
    const s = document.createElement("div"); s.className = "snip"; s.textContent = (j.content || "").replace(/\s+/g, " ");
    li.append(meta, t, s);
    li.onclick = () => openJournal(id);
    ul.append(li);
  });
}

// ── 일기 편집 ──
function buildChoices(el, items, getVal, setVal, base) {
  el.replaceChildren();
  items.forEach((emoji, i) => {
    const b = document.createElement("button");
    b.type = "button"; b.textContent = emoji;
    b.onclick = () => { setVal(getVal() === i + base ? (base === 0 ? -1 : 0) : i + base); paint(); };
    el.append(b);
  });
  function paint() { [...el.children].forEach((c, i) => c.classList.toggle("on", getVal() === i + base)); }
  paint();
  el._paint = paint;
}
buildChoices($("j-weather"), WEATHER, () => weather, (v) => weather = v, 0);
buildChoices($("j-mood"), MOOD, () => mood, (v) => mood = v, 1);

function paintFav() { $("j-fav").textContent = fav ? "★" : "☆"; }
$("j-fav").onclick = () => { fav = fav ? 0 : 1; paintFav(); };

function showEditor(id, j) {
  selectedId = id;
  const trashed = j && j.isDeleted === 1;
  $("editor").hidden = false; $("editor-empty").hidden = true;
  $("j-date").value = j?.recordDate || todayStr();
  $("j-title").value = j?.title || "";
  $("j-content").value = j?.content || "";
  $("j-gratitude").value = j?.gratitude || "";
  weather = j && Number.isInteger(j.weatherType) ? j.weatherType : -1;
  mood = j && Number.isInteger(j.moodScore) ? j.moodScore : 0;
  fav = j?.isFavorite === 1 ? 1 : 0;
  $("j-weather")._paint(); $("j-mood")._paint(); paintFav();
  ["j-date", "j-title", "j-content", "j-gratitude", "j-fav", "j-save"].forEach((x) => $(x).disabled = !!trashed);
  $("j-delete").hidden = !id || trashed;
  $("j-restore").hidden = !trashed;
  $("j-hard").hidden = !trashed;
  renderJournals();
}
function openJournal(id) { showEditor(id, journals.get(id)); }
$("btn-new-journal").onclick = () => showEditor(null, null);

$("j-save").onclick = async () => {
  const recordDate = $("j-date").value;
  const title = $("j-title").value.trim();
  const content = $("j-content").value;
  if (!recordDate) return toast("날짜를 선택하세요.");
  if (!title && !content.trim()) return toast("제목이나 내용을 입력하세요.");
  const now = nowStr();
  try {
    const id = selectedId ?? String(await newId("journals"));
    const prev = journals.get(id);
    await setDoc(ref("journals", id), {
      recordDate, title, content,
      gratitude: $("j-gratitude").value.trim(),
      weatherType: weather, moodScore: mood, isFavorite: fav,
      isDeleted: 0,
      createdAt: prev?.createdAt || now,
      updatedAt: now,
    }, { merge: true });
    selectedId = id;
    toast("저장했습니다.");
  } catch (e) { toast("저장 실패: " + e.message); }
};

async function patchJournal(patch, msg) {
  try { await setDoc(ref("journals", selectedId), { ...patch, updatedAt: nowStr() }, { merge: true }); toast(msg); }
  catch (e) { toast("실패: " + e.message); }
}
$("j-delete").onclick = async () => {
  if (!confirm("이 일기를 휴지통으로 이동할까요?")) return;
  await patchJournal({ isDeleted: 1 }, "휴지통으로 이동했습니다.");
  closeEditor();
};
$("j-restore").onclick = async () => { await patchJournal({ isDeleted: 0 }, "복원했습니다."); closeEditor(); };
$("j-hard").onclick = async () => {
  if (!confirm("완전 삭제하면 되돌릴 수 없습니다. 삭제할까요?")) return;
  try { await deleteDoc(ref("journals", selectedId)); toast("완전 삭제했습니다."); closeEditor(); }
  catch (e) { toast("삭제 실패: " + e.message); }
};
function closeEditor() {
  selectedId = null;
  $("editor").hidden = true; $("editor-empty").hidden = false;
  renderJournals();
}

// ── 순간 메모 ──
function renderMoments() {
  const rows = [...moments.entries()].filter(([, m]) => m.isDeleted !== 1 && m.recordDate)
    .sort(([, a], [, b]) => (b.recordedAt || 0) - (a.recordedAt || 0));
  const ul = $("moment-list");
  ul.replaceChildren();
  if (!rows.length) { const li = document.createElement("li"); li.textContent = "순간 메모가 없습니다."; ul.append(li); }
  rows.forEach(([id, m]) => {
    const li = document.createElement("li"); li.className = "moment";
    const body = document.createElement("div"); body.className = "body";
    const d = new Date(m.recordedAt || 0);
    const meta = document.createElement("div"); meta.className = "meta";
    meta.textContent = `${m.recordDate} ${pad(d.getHours())}:${pad(d.getMinutes())}`;
    const txt = document.createElement("div"); txt.textContent = m.content || "";
    body.append(meta, txt);
    const btns = document.createElement("div"); btns.className = "btns";
    const edit = document.createElement("button"); edit.textContent = "수정";
    edit.onclick = async () => {
      const v = prompt("순간 메모 수정 (최대 300자)", m.content || "");
      if (v === null || !v.trim()) return;
      try { await setDoc(ref("moments", id), { content: v.trim().slice(0, 300), updatedAt: Date.now() }, { merge: true }); }
      catch (e) { toast("수정 실패: " + e.message); }
    };
    const del = document.createElement("button"); del.className = "danger"; del.textContent = "삭제";
    del.onclick = async () => {
      if (!confirm("이 메모를 삭제하시겠습니까?")) return;
      try { await setDoc(ref("moments", id), { isDeleted: 1, updatedAt: Date.now() }, { merge: true }); }
      catch (e) { toast("삭제 실패: " + e.message); }
    };
    btns.append(edit, del);
    li.append(body, btns);
    ul.append(li);
  });
}

$("m-add").onclick = async () => {
  const content = $("m-input").value.trim();
  if (!content) return;
  try {
    const id = await newId("moments");
    const now = Date.now();
    await setDoc(ref("moments", id), {
      recordDate: todayStr(), recordedAt: now, content: content.slice(0, 300), updatedAt: now, isDeleted: 0,
    });
    $("m-input").value = "";
  } catch (e) { toast("추가 실패: " + e.message); }
};
$("m-input").onkeydown = (e) => { if (e.key === "Enter") $("m-add").click(); };

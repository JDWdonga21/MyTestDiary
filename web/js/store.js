// 데이터 계층: Firestore(또는 데모용 메모리)와 화면 사이의 유일한 통로.
// 화면은 이 모듈의 함수만 사용하고 Firestore 를 직접 만지지 않는다.
import { db, collection, doc, getDoc, setDoc, deleteDoc, onSnapshot } from "./firebase.js";
import { nowStr, todayStr } from "./util.js";

const state = { uid: null, user: null, demo: false, journals: new Map(), moments: new Map() };
const subs = new Set();
let unsubs = [];
let errorHandler = () => {};

const emit = () => subs.forEach((f) => f());
const bucket = (name) => (name === "journals" ? state.journals : state.moments);

export const subscribe = (fn) => { subs.add(fn); return () => subs.delete(fn); };
export const setErrorHandler = (fn) => { errorHandler = fn; };
export const currentUser = () => state.user;
export const isDemo = () => state.demo;

export function connect(user) {
  disconnect();
  state.uid = user.uid;
  state.user = user;
  for (const name of ["journals", "moments"]) {
    unsubs.push(onSnapshot(collection(db, "users", user.uid, name), (snap) => {
      snap.docChanges().forEach((c) => {
        if (c.type === "removed") bucket(name).delete(c.doc.id);
        else bucket(name).set(c.doc.id, c.doc.data());
      });
      emit();
    }, (e) => errorHandler(e)));
  }
}

export function connectDemo(data) {
  disconnect();
  state.demo = true;
  state.user = { email: "demo@example.com" };
  data.journals.forEach(([id, v]) => state.journals.set(String(id), v));
  data.moments.forEach(([id, v]) => state.moments.set(String(id), v));
  emit();
}

export function disconnect() {
  unsubs.forEach((u) => u());
  unsubs = [];
  state.uid = null; state.user = null; state.demo = false;
  state.journals.clear(); state.moments.clear();
  emit();
}

const ref = (name, id) => doc(db, "users", state.uid, name, String(id));

async function write(name, id, data) {
  id = String(id);
  if (state.demo) { bucket(name).set(id, { ...(bucket(name).get(id) || {}), ...data }); emit(); return; }
  await setDoc(ref(name, id), data, { merge: true });
}

async function remove(name, id) {
  id = String(id);
  if (state.demo) { bucket(name).delete(id); emit(); return; }
  await deleteDoc(ref(name, id));
}

// 앱의 로컬 autoincrement id 와 겹치지 않도록 초 단위 epoch 를 id 로 쓴다 (int 범위, 2038년까지).
async function newId(name) {
  let id = Math.floor(Date.now() / 1000);
  if (state.demo) { while (bucket(name).has(String(id))) id++; return String(id); }
  while ((await getDoc(ref(name, id))).exists()) id++;
  return String(id);
}

// ── 일기 ──
const toList = (m) => [...m.entries()].map(([id, v]) => ({ id, ...v }));
export const journal = (id) => { const v = state.journals.get(String(id)); return v ? { id: String(id), ...v } : null; };
// recordDate 가 없는 문서는 삭제 표시만 남은 조각이라 제외한다. isDeleted: 0 정상, 1 휴지통, 2 숨김.
export const journals = () => toList(state.journals).filter((j) => j.recordDate && j.isDeleted !== 1 && j.isDeleted !== 2)
  .sort((a, b) => b.recordDate.localeCompare(a.recordDate) || (b.createdAt || "").localeCompare(a.createdAt || ""));
export const trashedJournals = () => toList(state.journals).filter((j) => j.recordDate && j.isDeleted === 1)
  .sort((a, b) => (b.updatedAt || "").localeCompare(a.updatedAt || ""));

export async function saveJournal(id, f) {
  const now = nowStr();
  id = id ?? await newId("journals");
  const prev = state.journals.get(String(id));
  await write("journals", id, {
    recordDate: f.date, title: f.title, content: f.content, gratitude: f.gratitude,
    weatherType: f.weather, moodScore: f.mood, isFavorite: f.fav ? 1 : 0, isDeleted: 0,
    createdAt: prev?.createdAt || now, updatedAt: now,
  });
  return { id: String(id), updatedAt: now };
}
export const trashJournal = (id) => write("journals", id, { isDeleted: 1, updatedAt: nowStr() });
export const restoreJournal = (id) => write("journals", id, { isDeleted: 0, updatedAt: nowStr() });
export const purgeJournal = (id) => remove("journals", id);

// ── 순간 메모 ──
export const moments = () => toList(state.moments).filter((m) => m.recordDate && m.isDeleted !== 1)
  .sort((a, b) => (b.recordedAt || 0) - (a.recordedAt || 0));

export async function addMoment(content) {
  const now = Date.now();
  const id = await newId("moments");
  await write("moments", id, { recordDate: todayStr(), recordedAt: now, content: content.slice(0, 300), updatedAt: now, isDeleted: 0 });
  return id;
}
export const editMoment = (id, content) => write("moments", id, { content: content.slice(0, 300), updatedAt: Date.now() });
export const deleteMoment = (id) => write("moments", id, { isDeleted: 1, updatedAt: Date.now() });

import { h, toast, confirmDialog, promptDialog } from "./ui.js";
import * as store from "./store.js";
import { formatTime } from "./util.js";

const PENCIL = "M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04a1 1 0 0 0 0-1.41l-2.34-2.34a1 1 0 0 0-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z";
const TRASH = "M6 19a2 2 0 0 0 2 2h8a2 2 0 0 0 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z";
export const svgIcon = (path, size = 18) => {
  const s = document.createElementNS("http://www.w3.org/2000/svg", "svg");
  s.setAttribute("viewBox", "0 0 24 24"); s.setAttribute("width", size); s.setAttribute("height", size);
  s.setAttribute("fill", "currentColor");
  const p = document.createElementNS("http://www.w3.org/2000/svg", "path");
  p.setAttribute("d", path); s.append(p);
  return s;
};

export function emptyState(icon, text) {
  return h("div", { class: "empty" }, h("div", { class: "big" }, icon), h("div", {}, text));
}

// 순간 메모 한 줄. 오늘/기록 화면이 함께 사용한다.
export function momentItem(m, { onEdit, onDelete, showDate = false }) {
  return h("li", { class: "item moment" },
    h("div", { class: "body" },
      h("div", { class: "meta" }, (showDate ? m.recordDate + " " : "") + formatTime(m.recordedAt)),
      h("div", {}, m.content || "")),
    h("div", { class: "acts" },
      h("button", { class: "btn ghost icon", "aria-label": "수정", title: "수정", onclick: () => onEdit(m) }, svgIcon(PENCIL)),
      h("button", { class: "btn ghost icon", "aria-label": "삭제", title: "삭제", onclick: () => onDelete(m) }, svgIcon(TRASH))));
}

// 순간 메모 수정/삭제 동작 (오늘·달력·기록 화면 공통)
export const momentHandlers = {
  async onEdit(m) {
    const v = await promptDialog({ title: "순간 메모 수정", value: m.content || "" });
    if (v) store.editMoment(m.id, v).catch((e) => toast("수정 실패: " + e.message, true));
  },
  async onDelete(m) {
    if (await confirmDialog("이 메모를 삭제하시겠습니까?", { title: "메모 삭제", okText: "삭제", danger: true }))
      store.deleteMoment(m.id).catch((e) => toast("삭제 실패: " + e.message, true));
  },
};

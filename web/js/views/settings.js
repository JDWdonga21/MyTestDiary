import { h, getThemeMode, setThemeMode } from "../ui.js";
import { auth, signOut } from "../firebase.js";
import * as store from "../store.js";

export default {
  id: "settings", label: "설정",
  icon: "M19.14 12.94c.04-.3.06-.61.06-.94 0-.32-.02-.64-.07-.94l2.03-1.58a.5.5 0 0 0 .12-.61l-1.92-3.32a.5.5 0 0 0-.59-.22l-2.39.96c-.5-.38-1.03-.7-1.62-.94l-.36-2.54a.5.5 0 0 0-.48-.41h-3.84a.5.5 0 0 0-.47.41l-.36 2.54c-.59.24-1.13.57-1.62.94l-2.39-.96a.5.5 0 0 0-.59.22L2.74 8.87a.5.5 0 0 0 .12.61l2.03 1.58c-.05.3-.09.63-.09.94s.02.64.07.94l-2.03 1.58a.5.5 0 0 0-.12.61l1.92 3.32c.12.22.37.29.59.22l2.39-.96c.5.38 1.03.7 1.62.94l.36 2.54c.05.24.24.41.48.41h3.84c.24 0 .44-.17.47-.41l.36-2.54c.59-.24 1.13-.56 1.62-.94l2.39.96c.22.08.47 0 .59-.22l1.92-3.32a.5.5 0 0 0-.12-.61l-2.01-1.58zM12 15.6A3.6 3.6 0 1 1 12 8.4a3.6 3.6 0 0 1 0 7.2z",
  mount(root) {
    const user = store.currentUser();
    const seg = h("div", { class: "seg" });
    const paint = () => [...seg.children].forEach((b) => b.classList.toggle("on", b.dataset.mode === getThemeMode()));
    [["system", "시스템"], ["light", "라이트"], ["dark", "다크"]].forEach(([mode, label]) =>
      seg.append(h("button", { "data-mode": mode, onclick: () => { setThemeMode(mode); paint(); } }, label)));
    paint();

    root.append(
      h("div", { class: "view-head" }, h("h2", {}, "설정")),
      h("div", { style: "max-width:640px" },
        h("div", { class: "card" }, h("h3", {}, "계정"),
          h("p", { style: "margin:0 0 12px" }, user?.email || ""),
          store.isDemo() ? h("span", { class: "hint" }, "데모 모드입니다. 변경 사항은 저장되지 않습니다.")
            : h("button", { class: "btn", onclick: () => signOut(auth) }, "로그아웃")),
        h("div", { class: "card" }, h("h3", {}, "화면 테마"), seg),
        h("div", { class: "card" }, h("h3", {}, "안내"),
          h("p", { class: "hint", style: "margin:0" }, "일기와 순간 메모는 앱과 실시간으로 공유됩니다. 사진과 태그는 앱에서만 관리됩니다."))));
    return {};
  },
};

// 공용 UI 도구: DOM 헬퍼, 토스트, 모달, 테마.
export function h(tag, props, ...kids) {
  const e = document.createElement(tag);
  for (const [k, v] of Object.entries(props || {})) {
    if (v == null || v === false) continue;
    if (k === "class") e.className = v;
    else if (k.startsWith("on")) e.addEventListener(k.slice(2).toLowerCase(), v);
    else if (k === "value" || k === "checked" || k === "disabled") e[k] = v;
    else e.setAttribute(k, v === true ? "" : v);
  }
  for (const kid of kids.flat()) if (kid != null && kid !== false) e.append(kid);
  return e;
}

export function toast(msg, isError = false) {
  const root = document.getElementById("toast-root");
  const t = h("div", { class: "toast" + (isError ? " err" : ""), role: "status" }, msg);
  root.append(t);
  setTimeout(() => t.remove(), 2600);
}

function openDialog(build) {
  return new Promise((resolve) => {
    const d = h("dialog", { class: "dlg" });
    let result = null;
    const close = (v) => { result = v; d.close(); };
    d.addEventListener("close", () => { d.remove(); resolve(result); });
    build(d, close);
    document.body.append(d);
    d.showModal();
  });
}

export function confirmDialog(message, { title = "확인", okText = "확인", danger = false } = {}) {
  return openDialog((d, close) => {
    d.append(
      h("h3", {}, title), h("p", {}, message),
      h("div", { class: "actions" },
        h("button", { class: "btn", onclick: () => close(false) }, "취소"),
        h("button", { class: "btn " + (danger ? "danger" : "primary"), autofocus: true, onclick: () => close(true) }, okText)));
  }).then((v) => v === true);
}

export function promptDialog({ title, value = "", max = 300, okText = "저장" }) {
  return openDialog((d, close) => {
    const ta = h("textarea", { class: "input", rows: 5, maxlength: max });
    ta.value = value;
    const counter = h("span", { class: "counter" }, `${value.length}/${max}`);
    ta.addEventListener("input", () => { counter.textContent = `${ta.value.length}/${max}`; });
    d.append(h("h3", {}, title), ta, h("div", { class: "actions" }, counter, h("span", { style: "flex:1" }),
      h("button", { class: "btn", onclick: () => close(null) }, "취소"),
      h("button", { class: "btn primary", onclick: () => close(ta.value.trim() || null) }, okText)));
    setTimeout(() => ta.focus(), 0);
  });
}

// ── 테마: system | light | dark ──
const mq = window.matchMedia("(prefers-color-scheme: dark)");
export const getThemeMode = () => localStorage.getItem("theme") || "system";
export function applyTheme() {
  const mode = getThemeMode();
  document.documentElement.dataset.theme = mode === "system" ? (mq.matches ? "dark" : "light") : mode;
}
export function setThemeMode(mode) { localStorage.setItem("theme", mode); applyTheme(); }
mq.addEventListener("change", applyTheme);

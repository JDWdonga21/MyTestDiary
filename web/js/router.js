// 화면 등록소. 새 기능은 views/ 에 파일을 만들고 main.js 의 register() 에 한 줄 추가하면 된다.
// view = { id, label, icon(svg path), soon?, mount(root, params) -> { update?, destroy? } }
import { h } from "./ui.js";
import { emptyState } from "./components.js";

const views = new Map();
let root = null, nav = null, ctrl = null, started = false;

export const register = (view) => views.set(view.id, view);

function parse() {
  const [id, ...params] = (location.hash.replace(/^#\/?/, "") || "today").split("/");
  return { view: views.get(id) || views.get("today"), params };
}

function go() {
  const { view, params } = parse();
  ctrl?.destroy?.();
  root.replaceChildren();
  const inner = h("div", { class: "view-inner" });
  root.append(inner);
  root.scrollTop = 0;
  ctrl = view.soon ? mountSoon(inner, view) : view.mount(inner, params);
  nav.querySelectorAll("a").forEach((a) => a.classList.toggle("active", a.dataset.id === view.id));
  document.title = `${view.label} · 달밤의 다이어리`;
}

function mountSoon(el, view) {
  el.append(h("div", { class: "view-head" }, h("h2", {}, view.label)),
    h("div", { class: "card" }, emptyState("🚧", "준비 중인 기능입니다.")));
  return {};
}

export function start(viewRoot, navRoot) {
  root = viewRoot; nav = navRoot;
  nav.replaceChildren(...[...views.values()].map((v) => {
    const svg = document.createElementNS("http://www.w3.org/2000/svg", "svg");
    svg.setAttribute("viewBox", "0 0 24 24");
    const p = document.createElementNS("http://www.w3.org/2000/svg", "path");
    p.setAttribute("d", v.icon); svg.append(p);
    return h("a", { href: `#/${v.id}`, "data-id": v.id }, svg, v.label, v.soon ? h("span", { class: "tag" }, "준비 중") : null);
  }));
  if (!started) { window.addEventListener("hashchange", go); started = true; }
  go();
}

export const update = () => ctrl?.update?.();

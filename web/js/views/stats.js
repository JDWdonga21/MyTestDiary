import { h } from "../ui.js";
import { MOOD, MOOD_LABEL, todayStr } from "../util.js";
import * as store from "../store.js";

const stat = (k, v) => h("div", { class: "card stat" }, h("div", { class: "k" }, k), h("div", { class: "v" }, v));

export default {
  id: "stats", label: "통계",
  icon: "M5 9.2h3V19H5zM10.6 5h2.8v14h-2.8zm5.6 8H19v6h-2.8z",
  mount(root) {
    const body = h("div");
    root.append(h("div", { class: "view-head" }, h("h2", {}, "통계")), body);

    function render() {
      const js = store.journals();
      const rated = js.filter((j) => j.moodScore > 0);
      const avg = rated.length ? (rated.reduce((s, j) => s + j.moodScore, 0) / rated.length).toFixed(1) : "-";
      const month = todayStr().slice(0, 7);
      const days = new Set(js.filter((j) => j.recordDate.startsWith(month)).map((j) => j.recordDate)).size;
      const dist = [1, 2, 3, 4, 5].map((m) => js.filter((j) => j.moodScore === m).length);
      const max = Math.max(1, ...dist);
      body.replaceChildren(
        h("div", { class: "grid-stats" },
          stat("총 일기 수", `${js.length} 편`),
          stat("평균 감정 점수", avg),
          stat("이번 달 작성한 날", `${days} 일`),
          stat("순간 메모", `${store.moments().length} 개`)),
        h("div", { class: "card" }, h("h3", {}, "감정 분포"),
          h("div", { class: "bars" }, dist.map((n, i) => h("div", { class: "bar-row", title: MOOD_LABEL[i] },
            h("span", {}, MOOD[i]),
            h("div", { class: "bar-track" }, h("div", { class: "bar-fill", style: `width:${(n / max) * 100}%` })),
            h("span", { class: "counter" }, String(n)))))));
    }
    render();
    return { update: render };
  },
};

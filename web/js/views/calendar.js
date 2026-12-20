import { h } from "../ui.js";
import { emptyState, momentItem, momentHandlers } from "../components.js";
import { MOOD, WEATHER, formatKoDate, pad, todayStr } from "../util.js";
import * as store from "../store.js";

const DOW = ["일", "월", "화", "수", "목", "금", "토"];
const now = new Date();
// 화면을 떠났다 돌아와도 보던 달/날짜를 유지한다.
let viewYear = now.getFullYear(), viewMonth = now.getMonth() + 1, selected = todayStr();

const ymd = (y, m, d) => `${y}-${pad(m)}-${pad(d)}`;

export default {
  id: "calendar", label: "달력",
  icon: "M19 4h-1V2h-2v2H8V2H6v2H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6a2 2 0 0 0-2-2zm0 16H5V10h14v10zM5 8V6h14v2H5z",
  mount(root) {
    const grid = h("div", { class: "cal-grid", role: "grid" });
    const detail = h("div");
    const yearSel = h("select", { class: "input cal-select", "aria-label": "연도" });
    const monthSel = h("select", { class: "input cal-select", "aria-label": "월" });

    const thisYear = now.getFullYear();
    for (let y = thisYear - 15; y <= thisYear + 1; y++) yearSel.append(h("option", { value: y }, `${y}년`));
    for (let m = 1; m <= 12; m++) monthSel.append(h("option", { value: m }, `${m}월`));
    yearSel.onchange = () => { viewYear = Number(yearSel.value); render(); };
    monthSel.onchange = () => { viewMonth = Number(monthSel.value); render(); };

    const shift = (delta) => {
      viewMonth += delta;
      if (viewMonth < 1) { viewMonth = 12; viewYear--; }
      if (viewMonth > 12) { viewMonth = 1; viewYear++; }
      render();
    };
    const goToday = () => { viewYear = now.getFullYear(); viewMonth = now.getMonth() + 1; selected = todayStr(); render(); };

    root.append(
      h("div", { class: "view-head" }, h("h2", {}, "달력"),
        h("div", { class: "view-actions" },
          h("button", { class: "btn icon", "aria-label": "이전 달", onclick: () => shift(-1) }, "‹"),
          yearSel, monthSel,
          h("button", { class: "btn icon", "aria-label": "다음 달", onclick: () => shift(1) }, "›"),
          h("button", { class: "btn", onclick: goToday }, "오늘"))),
      h("div", { class: "cal-layout" },
        h("div", { class: "card" }, h("div", { class: "cal-dow" }, DOW.map((d, i) => h("span", { class: i === 0 ? "sun" : i === 6 ? "sat" : "" }, d))), grid),
        detail));

    function render() {
      yearSel.value = viewYear; monthSel.value = viewMonth;
      const journals = store.journals(), moments = store.moments();
      const jDates = new Set(journals.map((j) => j.recordDate));
      const mDates = new Set(moments.map((m) => m.recordDate));
      const today = todayStr();
      const first = new Date(viewYear, viewMonth - 1, 1).getDay();
      const days = new Date(viewYear, viewMonth, 0).getDate();

      grid.replaceChildren();
      for (let i = 0; i < first; i++) grid.append(h("span"));
      for (let d = 1; d <= days; d++) {
        const date = ymd(viewYear, viewMonth, d);
        const dow = (first + d - 1) % 7;
        grid.append(h("button", {
          class: "cal-cell" + (date === selected ? " sel" : "") + (date === today ? " today" : "") + (dow === 0 ? " sun" : dow === 6 ? " sat" : ""),
          "aria-label": `${viewMonth}월 ${d}일` + (jDates.has(date) ? ", 일기 있음" : ""),
          "aria-pressed": date === selected,
          onclick: () => { selected = date; render(); },
        }, h("span", {}, String(d)),
          h("span", { class: "dots" }, jDates.has(date) ? h("i", { class: "dot j" }) : null, mDates.has(date) ? h("i", { class: "dot m" }) : null)));
      }
      renderDetail(journals, moments);
    }

    function renderDetail(journals, moments) {
      const js = journals.filter((j) => j.recordDate === selected);
      const ms = moments.filter((m) => m.recordDate === selected).sort((a, b) => a.recordedAt - b.recordedAt);
      const jList = h("div", { class: "list" });
      if (!js.length) jList.append(emptyState("📖", "이 날의 일기가 없습니다."));
      js.forEach((j) => jList.append(h("a", { class: "item", href: `#/records/${j.id}`, style: "display:block;text-decoration:none;color:inherit" },
        h("div", { class: "meta" }, j.isFavorite === 1 ? "★" : "", j.weatherType >= 0 ? WEATHER[j.weatherType] : "", j.moodScore > 0 ? MOOD[j.moodScore - 1] : ""),
        h("div", { class: "t" }, j.title || "(제목 없음)"),
        h("div", { class: "snip" }, j.content || ""))));
      const mList = h("ul", { class: "list" });
      if (!ms.length) mList.append(emptyState("💭", "이 날의 순간 메모가 없습니다."));
      ms.forEach((m) => mList.append(momentItem(m, momentHandlers)));

      detail.replaceChildren(h("div", { class: "card" },
        h("div", { class: "card-head" }, h("h3", {}, formatKoDate(selected)),
          h("a", { class: "btn primary small", href: `#/records/new/${selected}` }, "+ 일기 쓰기")),
        h("div", { class: "label", style: "margin-bottom:8px" }, "일기"), jList,
        h("div", { class: "label", style: "margin:16px 0 8px" }, "순간 메모"), mList));
    }

    render();
    return { update: render };
  },
};

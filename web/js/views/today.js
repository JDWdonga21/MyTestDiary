import { h, toast, confirmDialog, promptDialog } from "../ui.js";
import { emptyState, momentItem } from "../components.js";
import { formatKoDate, todayStr, MOOD, WEATHER } from "../util.js";
import * as store from "../store.js";

export default {
  id: "today", label: "오늘",
  icon: "M10 20v-6h4v6h5v-8h3L12 3 2 12h3v8z",
  mount(root) {
    const today = todayStr();
    const journalBox = h("div");
    const momentList = h("ul", { class: "list" });
    const input = h("textarea", { class: "input", rows: 2, maxlength: 300, placeholder: "지금 떠오른 생각을 적어 보세요" });
    const counter = h("span", { class: "counter" }, "0/300");
    const addBtn = h("button", { class: "btn primary" }, "추가");

    input.addEventListener("input", () => { counter.textContent = `${input.value.length}/300`; });
    input.addEventListener("keydown", (e) => { if (e.key === "Enter" && (e.ctrlKey || e.metaKey)) addBtn.click(); });
    addBtn.onclick = async () => {
      const v = input.value.trim();
      if (!v) return;
      addBtn.disabled = true;
      try { await store.addMoment(v); input.value = ""; counter.textContent = "0/300"; }
      catch (e) { toast("추가 실패: " + e.message, true); }
      addBtn.disabled = false;
    };

    root.append(
      h("div", { class: "view-head" }, h("div", {}, h("h2", {}, "오늘"), h("div", { class: "sub" }, formatKoDate(today)))),
      h("div", { class: "grid-2" },
        h("div", { class: "card" }, h("div", { class: "card-head" }, h("h3", {}, "오늘의 일기")), journalBox),
        h("div", { class: "card" }, h("div", { class: "card-head" }, h("h3", {}, "순간 메모")),
          h("div", { class: "field" }, input),
          h("div", { class: "sticky-actions" }, counter, h("span", { class: "spacer" }), addBtn),
          h("div", { style: "height:12px" }), momentList)));

    function render() {
      const mine = store.journals().filter((j) => j.recordDate === today);
      journalBox.replaceChildren();
      if (!mine.length) {
        journalBox.append(emptyState("✏️", "오늘 쓴 일기가 없습니다."),
          h("div", { style: "text-align:center" }, h("a", { class: "btn primary", href: "#/records/new" }, "오늘 일기 쓰기")));
      }
      mine.forEach((j) => journalBox.append(h("a", { class: "item", href: `#/records/${j.id}`, style: "display:block;text-decoration:none;color:inherit;margin-bottom:8px" },
        h("div", { class: "meta" }, j.weatherType >= 0 ? WEATHER[j.weatherType] : "", j.moodScore > 0 ? MOOD[j.moodScore - 1] : ""),
        h("div", { class: "t" }, j.title || "(제목 없음)"),
        h("div", { class: "snip" }, j.content || ""))));

      const ms = store.moments().filter((m) => m.recordDate === today);
      momentList.replaceChildren();
      if (!ms.length) momentList.append(emptyState("💭", "오늘 남긴 순간 메모가 없습니다."));
      ms.forEach((m) => momentList.append(momentItem(m, {
        onEdit: async (x) => {
          const v = await promptDialog({ title: "순간 메모 수정", value: x.content || "" });
          if (v) store.editMoment(x.id, v).catch((e) => toast("수정 실패: " + e.message, true));
        },
        onDelete: async (x) => {
          if (await confirmDialog("이 메모를 삭제하시겠습니까?", { title: "메모 삭제", okText: "삭제", danger: true }))
            store.deleteMoment(x.id).catch((e) => toast("삭제 실패: " + e.message, true));
        },
      })));
    }
    render();
    return { update: render };
  },
};

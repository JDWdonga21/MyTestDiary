import { h, toast, confirmDialog, promptDialog } from "../ui.js";
import { emptyState, momentItem } from "../components.js";
import { WEATHER, WEATHER_LABEL, MOOD, MOOD_LABEL, todayStr, formatKoDate } from "../util.js";
import * as store from "../store.js";

export default {
  id: "records", label: "기록",
  icon: "M21 5c-1.11-.35-2.33-.5-3.5-.5-1.95 0-4.05.4-5.5 1.5-1.45-1.1-3.55-1.5-5.5-1.5S2.45 4.9 1 6v14.65c0 .25.25.5.5.5.1 0 .15-.05.25-.05C3.1 20.45 5.05 20 6.5 20c1.95 0 4.05.4 5.5 1.5 1.35-.85 3.8-1.5 5.5-1.5 1.65 0 3.35.3 4.75 1.05.1.05.15.05.25.05.25 0 .5-.25.5-.5V6c-.6-.45-1.25-.75-2-1zm0 13.5c-1.1-.35-2.3-.5-3.5-.5-1.7 0-4.15.65-5.5 1.5V8c1.35-.85 3.8-1.5 5.5-1.5 1.2 0 2.4.15 3.5.5v11.5z",
  mount(root, params) {
    let tab = "journals", filter = "all", query = "";
    let openId = null, draft = null, baseline = "", openedAt = "", trashed = false, saving = false, warned = false;

    const tabSeg = h("div", { class: "seg" });
    const body = h("div");
    root.append(h("div", { class: "view-head" }, h("h2", {}, "기록"), tabSeg), body);

    [["journals", "일기"], ["moments", "순간 메모"]].forEach(([id, label]) =>
      tabSeg.append(h("button", { "data-t": id, onclick: () => { tab = id; renderTab(); } }, label)));

    // ───────── 일기 탭 ─────────
    const listEl = h("ul", { class: "list" });
    const editorEl = h("div");
    const filterSeg = h("div", { class: "seg" });
    const search = h("input", { class: "input", type: "search", placeholder: "제목·내용 검색" });
    search.addEventListener("input", () => { query = search.value.trim().toLowerCase(); renderList(); });

    const isDirty = () => draft && JSON.stringify(draft) !== baseline;

    function renderTab() {
      [...tabSeg.children].forEach((b) => b.classList.toggle("on", b.dataset.t === tab));
      body.replaceChildren();
      if (tab === "journals") {
        [["all", "전체"], ["fav", "즐겨찾기"], ["trash", "휴지통"]].forEach(([id, label]) => {
          if (!filterSeg.querySelector(`[data-f="${id}"]`))
            filterSeg.append(h("button", { "data-f": id, onclick: () => { filter = id; renderList(); } }, label));
        });
        body.append(h("div", { class: "split" },
          h("div", {}, h("div", { class: "toolbar" }, search,
            h("button", { class: "btn primary", onclick: () => openJournal(null) }, "+ 새 일기")),
            h("div", { style: "margin-bottom:12px" }, filterSeg), listEl),
          editorEl));
        renderList();
        if (!draft) renderEditor();
      } else renderMoments();
    }

    function renderList() {
      [...filterSeg.children].forEach((b) => b.classList.toggle("on", b.dataset.f === filter));
      let rows = filter === "trash" ? store.trashedJournals() : store.journals();
      if (filter === "fav") rows = rows.filter((j) => j.isFavorite === 1);
      if (query) rows = rows.filter((j) => ((j.title || "") + " " + (j.content || "")).toLowerCase().includes(query));
      listEl.replaceChildren();
      if (!rows.length) { listEl.append(emptyState(filter === "trash" ? "🗑️" : "📖", filter === "trash" ? "휴지통이 비어 있습니다." : "일기가 없습니다.")); return; }
      rows.forEach((j) => listEl.append(h("li", { class: "item" + (j.id === openId ? " sel" : ""), onclick: () => openJournal(j.id) },
        h("div", { class: "meta" }, formatKoDate(j.recordDate), j.isFavorite === 1 ? "★" : "",
          j.weatherType >= 0 ? WEATHER[j.weatherType] : "", j.moodScore > 0 ? MOOD[j.moodScore - 1] : ""),
        h("div", { class: "t" }, j.title || "(제목 없음)"),
        h("div", { class: "snip" }, j.content || ""))));
    }

    async function openJournal(id) {
      if (isDirty() && !(await confirmDialog("저장하지 않은 변경 사항이 있습니다. 버리고 이동할까요?", { title: "변경 사항 버리기", okText: "버리기", danger: true }))) return;
      const j = id ? store.journal(id) : null;
      openId = id; trashed = j?.isDeleted === 1; warned = false;
      draft = {
        date: j?.recordDate || (params[0] === "new" && params[1]) || todayStr(),
        title: j?.title || "", content: j?.content || "", gratitude: j?.gratitude || "",
        weather: Number.isInteger(j?.weatherType) ? j.weatherType : -1,
        mood: Number.isInteger(j?.moodScore) ? j.moodScore : 0,
        fav: j?.isFavorite === 1,
      };
      baseline = JSON.stringify(draft); openedAt = j?.updatedAt || "";
      renderEditor(); renderList();
      if (window.innerWidth <= 900) editorEl.scrollIntoView({ behavior: "smooth", block: "start" });
    }

    function closeEditor() { openId = null; draft = null; baseline = ""; renderEditor(); renderList(); }

    function choices(items, labels, get, set, base) {
      const wrap = h("div", { class: "choices" });
      const paint = () => [...wrap.children].forEach((b, i) => b.classList.toggle("on", get() === i + base));
      items.forEach((emoji, i) => wrap.append(h("button", {
        type: "button", title: labels[i], "aria-label": labels[i], disabled: trashed,
        onclick: () => { set(get() === i + base ? (base === 0 ? -1 : 0) : i + base); paint(); markDirty(); },
      }, emoji)));
      paint();
      return wrap;
    }

    let dirtyBadge = null;
    const markDirty = () => { if (dirtyBadge) dirtyBadge.hidden = !isDirty(); };

    function renderEditor() {
      editorEl.replaceChildren();
      if (!draft) { editorEl.append(h("div", { class: "card" }, emptyState("📝", "일기를 선택하거나 새 일기를 작성하세요."))); return; }
      const field = (key, props, tag = "input") => {
        const el = h(tag, { class: "input", disabled: trashed, ...props });
        el.value = draft[key];
        el.addEventListener("input", () => { draft[key] = el.value; markDirty(); });
        return el;
      };
      const title = field("title", { class: "input title-input", placeholder: "제목", type: "text" });
      const content = field("content", { rows: 14, placeholder: "오늘 하루는 어땠나요?" }, "textarea");
      const gratitude = field("gratitude", { rows: 3, placeholder: "한 줄에 하나씩" }, "textarea");
      const date = field("date", { type: "date" });
      const favBtn = h("button", { class: "btn ghost icon", type: "button", disabled: trashed, "aria-label": "즐겨찾기", title: "즐겨찾기" });
      const paintFav = () => { favBtn.textContent = draft.fav ? "★" : "☆"; favBtn.style.color = draft.fav ? "#f5b400" : ""; favBtn.style.fontSize = "22px"; };
      favBtn.onclick = () => { draft.fav = !draft.fav; paintFav(); markDirty(); };
      paintFav();
      dirtyBadge = h("span", { class: "badge warn", hidden: true }, "저장되지 않음");

      const saveBtn = h("button", { class: "btn primary", disabled: trashed }, "저장");
      saveBtn.onclick = save;

      editorEl.append(h("div", { class: "card" },
        trashed ? h("div", { class: "banner" }, "휴지통에 있는 일기입니다. 복원해야 수정할 수 있습니다.") : null,
        h("div", { class: "card-head" }, h("h3", {}, openId ? "일기" : "새 일기"), h("div", { class: "view-actions" }, dirtyBadge, favBtn)),
        h("div", { class: "field" }, h("label", {}, "날짜"), date),
        h("div", { class: "field" }, title),
        h("div", { class: "field" }, content),
        h("div", { class: "field" }, h("label", {}, "감사 일기"), gratitude),
        h("div", { class: "field-row" }, h("span", { class: "label" }, "날씨"), choices(WEATHER, WEATHER_LABEL, () => draft.weather, (v) => draft.weather = v, 0)),
        h("div", { class: "field-row" }, h("span", { class: "label" }, "감정"), choices(MOOD, MOOD_LABEL, () => draft.mood, (v) => draft.mood = v, 1)),
        h("div", { class: "hint", style: "margin-bottom:8px" }, "사진과 태그는 앱에서만 관리됩니다."),
        h("div", { class: "sticky-actions" },
          trashed ? [
            h("button", { class: "btn primary", onclick: restore }, "복원"),
            h("span", { class: "spacer" }),
            h("button", { class: "btn danger", onclick: purge }, "완전 삭제"),
          ] : [
            saveBtn, h("span", { class: "hint" }, "Ctrl+S"),
            h("span", { class: "spacer" }),
            openId ? h("button", { class: "btn danger", onclick: trash }, "삭제") : null,
          ])));
      editorEl.onkeydown = (e) => { if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === "s") { e.preventDefault(); if (!trashed) save(); } };
    }

    async function save() {
      if (!draft.date) return toast("날짜를 선택하세요.", true);
      if (!draft.title.trim() && !draft.content.trim()) return toast("제목이나 내용을 입력하세요.", true);
      saving = true;
      try {
        const r = await store.saveJournal(openId, { ...draft, title: draft.title.trim(), gratitude: draft.gratitude.trim() });
        openId = r.id; openedAt = r.updatedAt; baseline = JSON.stringify(draft); warned = false;
        markDirty(); renderList(); toast("저장했습니다.");
      } catch (e) { toast("저장 실패: " + e.message, true); }
      saving = false;
    }
    async function trash() {
      if (!(await confirmDialog("이 일기를 휴지통으로 이동할까요? 휴지통에서 복원할 수 있습니다.", { title: "일기 삭제", okText: "삭제", danger: true }))) return;
      try { await store.trashJournal(openId); toast("휴지통으로 이동했습니다."); closeEditor(); } catch (e) { toast("실패: " + e.message, true); }
    }
    async function restore() {
      try { await store.restoreJournal(openId); toast("복원했습니다."); closeEditor(); } catch (e) { toast("실패: " + e.message, true); }
    }
    async function purge() {
      if (!(await confirmDialog("완전 삭제하면 되돌릴 수 없습니다.", { title: "완전 삭제", okText: "완전 삭제", danger: true }))) return;
      try { await store.purgeJournal(openId); toast("완전 삭제했습니다."); closeEditor(); } catch (e) { toast("실패: " + e.message, true); }
    }

    // 다른 기기에서 열려 있는 일기가 바뀐 경우를 처리한다 (입력 중이면 덮어쓰지 않는다).
    function syncEditor() {
      if (!draft || !openId || saving) return;
      const j = store.journal(openId);
      if (!j || j.isDeleted === 2) { toast("다른 기기에서 삭제된 일기입니다."); draft = null; closeEditor(); return; }
      if (j.updatedAt === openedAt) return;
      if (!isDirty()) { const id = openId; baseline = ""; draft = null; openJournal(id); }
      else if (!warned) { warned = true; toast("다른 기기에서 이 일기가 수정되었습니다. 저장하면 덮어씁니다.", true); }
    }

    // ───────── 순간 메모 탭 ─────────
    function renderMoments() {
      const input = h("input", { class: "input", type: "text", maxlength: 300, placeholder: "순간 메모 추가 (Enter)" });
      const add = async () => {
        const v = input.value.trim(); if (!v) return;
        try { await store.addMoment(v); input.value = ""; } catch (e) { toast("추가 실패: " + e.message, true); }
      };
      input.addEventListener("keydown", (e) => { if (e.key === "Enter" && !e.isComposing) add(); });
      const list = h("ul", { class: "list" });
      body.replaceChildren(h("div", { style: "max-width:720px" },
        h("div", { class: "toolbar" }, input, h("button", { class: "btn primary", onclick: add }, "추가")), list));
      fillMoments(list);
    }
    function fillMoments(list) {
      const rows = store.moments();
      list.replaceChildren();
      if (!rows.length) { list.append(emptyState("💭", "순간 메모가 없습니다.")); return; }
      let last = "";
      rows.forEach((m) => {
        if (m.recordDate !== last) { last = m.recordDate; list.append(h("li", { class: "group-title" }, formatKoDate(m.recordDate))); }
        list.append(momentItem(m, {
          onEdit: async (x) => { const v = await promptDialog({ title: "순간 메모 수정", value: x.content || "" }); if (v) store.editMoment(x.id, v).catch((e) => toast("수정 실패: " + e.message, true)); },
          onDelete: async (x) => { if (await confirmDialog("이 메모를 삭제하시겠습니까?", { title: "메모 삭제", okText: "삭제", danger: true })) store.deleteMoment(x.id).catch((e) => toast("삭제 실패: " + e.message, true)); },
        }));
      });
    }

    renderTab();
    if (params[0] === "new") openJournal(null);
    else if (params[0] && store.journal(params[0])) openJournal(params[0]);
    window.onbeforeunload = () => (isDirty() ? "저장하지 않은 변경 사항이 있습니다." : undefined);

    return {
      update() {
        if (tab === "journals") { renderList(); syncEditor(); }
        else { const list = body.querySelector(".list"); if (list) fillMoments(list); }
      },
      destroy() { window.onbeforeunload = null; },
    };
  },
};

package com.example.services

/**
 * Self-contained, offline-ready HTML/CSS/JS companion interface served by [LanWebServer].
 * Optimized for desktop browsers and embedded WebViews: responsive layout, frosted-glass
 * category theming, keyboard shortcuts, and zero external CDN requests.
 */
object LanWebHtml {
    val PAGE_HTML: String = """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
<meta name="theme-color" content="#060B18">
<meta name="apple-mobile-web-app-capable" content="yes">
<title>CipherVault — Local LAN Access</title>
<style>
  :root {
    --bg: #060B18;
    --surface: rgba(17, 25, 45, 0.72);
    --surface-strong: rgba(20, 30, 54, 0.90);
    --border: rgba(255, 255, 255, 0.12);
    --text: #F1F5F9;
    --text-sec: #94A3B8;
    --muted: #64748B;
    --accent: #06B6D4;
    --amber: #F59E0B;
    --emerald: #10B981;
    --violet: #8B5CF6;
    --crimson: #EF4444;
    --radius: 16px;
    --safe-top: env(safe-area-inset-top, 0px);
    --safe-bottom: env(safe-area-inset-bottom, 0px);
  }
  * { box-sizing: border-box; -webkit-tap-highlight-color: transparent; }
  html, body {
    margin: 0; padding: 0; min-height: 100vh;
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Inter, sans-serif;
    color: var(--text);
    background: var(--bg);
    overflow-x: hidden;
  }
  .ambient {
    position: fixed; inset: 0; pointer-events: none; z-index: 0;
    background:
      radial-gradient(60vw 45vh at 12% 8%, color-mix(in srgb, var(--accent) 26%, transparent), transparent 65%),
      radial-gradient(50vw 40vh at 90% 92%, color-mix(in srgb, var(--accent) 18%, transparent), transparent 65%),
      linear-gradient(180deg, #060B18 0%, #0A1224 100%);
    transition: background 0.4s ease;
  }
  .app { position: relative; z-index: 1; min-height: 100vh; display: flex; flex-direction: column; }

  /* Pairing Gate */
  .gate-wrap {
    flex: 1; display: flex; align-items: center; justify-content: center;
    padding: 24px 16px calc(24px + var(--safe-bottom));
  }
  .gate-card {
    width: 100%; max-width: 400px;
    background: var(--surface);
    backdrop-filter: blur(22px); -webkit-backdrop-filter: blur(22px);
    border: 1px solid rgba(6,182,212,0.35);
    border-radius: 24px; padding: 28px 24px;
    box-shadow: 0 24px 60px rgba(0,0,0,0.55);
    text-align: center;
  }
  .shield {
    width: 56px; height: 56px; margin: 0 auto 14px;
    border-radius: 16px; display: grid; place-items: center;
    background: rgba(6,182,212,0.16); border: 1px solid rgba(6,182,212,0.45);
    font-size: 26px;
  }
  .pin-input {
    width: 100%; text-align: center; font-size: 28px; letter-spacing: 10px;
    font-weight: 700; padding: 14px 12px; margin: 16px 0 12px;
    border-radius: 14px; border: 1px solid rgba(6,182,212,0.45);
    background: rgba(6,11,24,0.72); color: var(--text); outline: none;
    font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  }
  .pin-input:focus { border-color: var(--accent); box-shadow: 0 0 0 3px rgba(6,182,212,0.22); }
  .btn {
    border: 1px solid transparent; border-radius: 12px; padding: 11px 16px;
    font-size: 14px; font-weight: 600; cursor: pointer; min-height: 44px;
    display: inline-flex; align-items: center; justify-content: center; gap: 6px;
    transition: transform .12s ease, opacity .15s ease, background .15s ease;
  }
  .btn:active { transform: scale(0.98); }
  .btn-primary { background: var(--accent); color: #060B18; width: 100%; }
  .btn-ghost {
    background: rgba(255,255,255,0.06); color: var(--text);
    border-color: var(--border);
  }
  .btn-danger { background: rgba(239,68,68,0.16); color: #FCA5A5; border-color: rgba(239,68,68,0.35); }
  .err { color: #FCA5A5; font-size: 13px; min-height: 18px; margin-top: 8px; }

  /* Main workspace */
  header {
    position: sticky; top: 0; z-index: 10;
    padding: calc(12px + var(--safe-top)) 16px 12px;
    background: rgba(6,11,24,0.72);
    backdrop-filter: blur(20px); -webkit-backdrop-filter: blur(20px);
    border-bottom: 1px solid var(--border);
    display: flex; align-items: center; justify-content: space-between; gap: 12px; flex-wrap: wrap;
  }
  .brand { display: flex; align-items: center; gap: 10px; }
  .brand h1 { margin: 0; font-size: 19px; font-weight: 700; letter-spacing: -0.02em; }
  .pill {
    font-size: 11px; font-weight: 600; padding: 4px 9px; border-radius: 999px;
    background: rgba(16,185,129,0.14); color: var(--emerald);
    border: 1px solid rgba(16,185,129,0.35); white-space: nowrap;
  }
  .header-actions { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
  .search {
    background: rgba(255,255,255,0.06); border: 1px solid var(--border);
    color: var(--text); border-radius: 12px; padding: 10px 14px; font-size: 14px;
    min-width: 190px; outline: none; min-height: 44px;
  }
  .search:focus { border-color: var(--accent); }

  .toolbar {
    padding: 12px 16px 6px;
    display: flex; align-items: center; justify-content: space-between; gap: 10px; flex-wrap: wrap;
  }
  .cats { display: flex; gap: 8px; overflow-x: auto; padding-bottom: 4px; flex: 1; }
  .cat-chip {
    border: 1px solid rgba(255,255,255,0.14);
    background: rgba(255,255,255,0.05); color: var(--text);
    border-radius: 999px; padding: 7px 13px; font-size: 13px; font-weight: 500;
    display: inline-flex; align-items: center; gap: 6px; cursor: pointer;
    white-space: nowrap; min-height: 38px;
  }
  .cat-chip.active { background: var(--chip-color, var(--accent)); color: #060B18; border-color: transparent; font-weight: 700; }
  .dot { width: 8px; height: 8px; border-radius: 50%; flex-shrink: 0; }

  .layout {
    flex: 1; display: grid; grid-template-columns: 1fr; gap: 16px;
    padding: 8px 16px calc(24px + var(--safe-bottom));
    max-width: 1440px; width: 100%; margin: 0 auto;
  }
  @media (min-width: 960px) {
    .layout.has-editor { grid-template-columns: minmax(340px, 44%) 1fr; align-items: start; }
  }
  .grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(140px, 1fr)); gap: 10px; }
  .grid.list-view { grid-template-columns: 1fr; }

  .card {
    background: var(--surface);
    backdrop-filter: blur(18px); -webkit-backdrop-filter: blur(18px);
    border: 1px solid color-mix(in srgb, var(--c, var(--accent)) 36%, rgba(255,255,255,0.10));
    border-radius: var(--radius); padding: 14px; cursor: pointer;
    display: flex; flex-direction: column; gap: 8px;
    transition: transform .12s ease, border-color .18s ease;
    position: relative;
  }
  .card:hover { transform: translateY(-1px); border-color: var(--c, var(--accent)); }
  .card.selected { box-shadow: 0 0 0 2px var(--c, var(--accent)); }
  .card-top { display: flex; justify-content: space-between; align-items: center; gap: 8px; }
  .cat-label {
    font-size: 11px; font-weight: 600; padding: 3px 8px; border-radius: 999px;
    color: var(--c, var(--accent));
    background: color-mix(in srgb, var(--c, var(--accent)) 16%, transparent);
    border: 1px solid color-mix(in srgb, var(--c, var(--accent)) 40%, transparent);
    display: inline-flex; align-items: center; gap: 5px;
  }
  .star-btn {
    background: transparent; border: none; color: var(--muted); font-size: 18px;
    cursor: pointer; padding: 6px; border-radius: 50%; min-width: 36px; min-height: 36px;
  }
  .star-btn.on { color: var(--amber); }
  .card h3 { margin: 0; font-size: 16px; line-height: 1.3; word-break: break-word; }
  .preview { margin: 0; font-size: 13px; color: var(--text-sec); line-height: 1.45; display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden; }
  .card-foot { display: flex; align-items: center; justify-content: space-between; font-size: 11px; color: var(--muted); gap: 8px; flex-wrap: wrap; }
  .grid:not(.list-view) .card {
    aspect-ratio: 1 / 1; padding: 0; overflow: hidden; gap: 4px;
    border-radius: 14px;
  }
  .grid:not(.list-view) .card-top {
    background: linear-gradient(90deg, var(--c, var(--accent)), color-mix(in srgb, var(--c, var(--accent)) 80%, #060B18));
    padding: 5px 8px;
  }
  .grid:not(.list-view) .cat-label {
    background: transparent; border: none; padding: 0;
    color: #fff; text-shadow: 0 1px 2px rgba(0,0,0,0.45);
    font-size: 10px; font-weight: 700; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
  }
  .grid:not(.list-view) .cat-label .dot { display: none; }
  .grid:not(.list-view) .star-btn {
    min-width: 24px; min-height: 24px; padding: 2px 4px; font-size: 14px;
    color: rgba(255,255,255,0.85); text-shadow: 0 1px 2px rgba(0,0,0,0.4);
  }
  .grid:not(.list-view) .star-btn.on { color: #FEF08A; }
  .grid:not(.list-view) .card h3 {
    padding: 4px 9px 0; font-size: 13px; line-height: 1.25;
    display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
  }
  .grid:not(.list-view) .preview {
    padding: 0 9px; font-size: 11px; line-height: 1.3;
    -webkit-line-clamp: 2;
  }
  .grid:not(.list-view) .card-foot {
    padding: 4px 9px 8px; margin-top: auto; font-size: 10px;
  }
  .badges { display: flex; gap: 6px; align-items: center; flex-wrap: wrap; }
  .badge { padding: 2px 7px; border-radius: 8px; font-size: 11px; font-weight: 600; }
  .badge-chk { color: var(--emerald); background: rgba(16,185,129,0.14); }
  .badge-img { color: #38BDF8; background: rgba(56,189,248,0.14); }
  .badge-rem { color: var(--amber); background: rgba(245,158,11,0.14); }
  .badge-lock { color: var(--violet); background: rgba(139,92,246,0.16); }

  /* Editor pane */
  .editor {
    background: var(--surface-strong);
    backdrop-filter: blur(22px); -webkit-backdrop-filter: blur(22px);
    border: 1px solid color-mix(in srgb, var(--accent) 42%, rgba(255,255,255,0.12));
    border-radius: 20px; padding: 16px;
    display: flex; flex-direction: column; gap: 12px;
    position: sticky; top: 76px;
  }
  @media (max-width: 959px) {
    .editor-overlay {
      position: fixed; inset: 0; z-index: 30; overflow-y: auto;
      background: rgba(6,11,24,0.88);
      padding: calc(12px + var(--safe-top)) 12px calc(24px + var(--safe-bottom));
    }
    .editor { position: static; }
  }
  .field, textarea, select {
    width: 100%; border-radius: 12px; border: 1px solid var(--border);
    background: rgba(6,11,24,0.68); color: var(--text);
    padding: 11px 12px; font-size: 14px; outline: none; font-family: inherit;
  }
  .field:focus, textarea:focus, select:focus { border-color: var(--accent); }
  textarea { min-height: 200px; resize: vertical; line-height: 1.5; font-family: ui-monospace, SFMono-Regular, Menlo, monospace; }
  .row { display: flex; gap: 8px; align-items: center; flex-wrap: wrap; }
  .checklist-box { display: flex; flex-direction: column; gap: 8px; }
  .chk-row {
    display: flex; align-items: center; gap: 8px;
    background: rgba(255,255,255,0.05); border: 1px solid var(--border);
    padding: 7px 10px; border-radius: 12px;
  }
  .chk-row.done input.chk-txt { text-decoration: line-through; color: var(--muted); }
  .chk-toggle {
    background: transparent; border: none; color: var(--emerald); font-size: 16px;
    cursor: pointer; padding: 4px; min-width: 28px;
  }
  .chk-txt {
    flex: 1; background: transparent; border: none; color: var(--text);
    font-size: 13px; outline: none; font-family: inherit;
  }
  .chk-del {
    background: transparent; border: none; color: var(--muted); font-size: 15px;
    cursor: pointer; padding: 4px 6px;
  }
  .chk-del:hover { color: #FCA5A5; }
  .modal-backdrop {
    position: fixed; inset: 0; z-index: 65; background: rgba(6,11,24,0.82);
    backdrop-filter: blur(12px); -webkit-backdrop-filter: blur(12px);
    display: flex; align-items: center; justify-content: center; padding: 16px;
  }
  .modal-card {
    width: 100%; max-width: 390px; background: var(--surface-strong);
    border: 1px solid rgba(139,92,246,0.45); border-radius: 20px; padding: 22px;
    display: flex; flex-direction: column; gap: 12px;
    box-shadow: 0 24px 60px rgba(0,0,0,0.6);
  }
  .trash-bar {
    margin: 0 16px 8px; padding: 10px 14px; border-radius: 14px;
    background: rgba(239,68,68,0.12); border: 1px solid rgba(239,68,68,0.35);
    display: flex; align-items: center; justify-content: space-between; gap: 10px; flex-wrap: wrap;
  }
  .kbd-hint { font-size: 11px; color: var(--muted); }
  .imgs { display: flex; gap: 10px; flex-wrap: wrap; }
  .img-tile { position: relative; width: 116px; }
  .img-tile img {
    width: 116px; height: 92px; object-fit: cover; border-radius: 12px;
    border: 1px solid var(--border); cursor: pointer; display: block;
  }
  .img-del {
    position: absolute; top: 4px; right: 4px; width: 24px; height: 24px;
    border-radius: 50%; border: none; background: rgba(6,11,24,0.85);
    color: #FCA5A5; font-weight: 700; cursor: pointer; font-size: 13px;
    display: grid; place-items: center;
  }
  .attach-bar {
    display: flex; align-items: center; justify-content: space-between; gap: 8px;
    padding: 8px 10px; border-radius: 12px;
    background: rgba(255,255,255,0.04); border: 1px dashed rgba(6,182,212,0.38);
    flex-wrap: wrap;
  }
  .toast {
    position: fixed; bottom: calc(18px + var(--safe-bottom)); left: 50%; transform: translateX(-50%);
    background: rgba(15,23,42,0.96); border: 1px solid var(--accent); color: var(--text);
    padding: 10px 16px; border-radius: 999px; font-size: 13px; z-index: 60;
    box-shadow: 0 12px 32px rgba(0,0,0,0.5); display: none;
  }
  .empty { text-align: center; padding: 48px 16px; color: var(--text-sec); }
  .hidden { display: none !important; }
  .lightbox {
    position: fixed; inset: 0; z-index: 70; background: rgba(0,0,0,0.9);
    display: flex; align-items: center; justify-content: center; padding: 20px;
  }
  .lightbox img { max-width: 100%; max-height: 90vh; border-radius: 14px; }
</style>
</head>
<body>
<div class="ambient"></div>
<div class="app">

  <!-- Pairing Gate -->
  <div id="gate" class="gate-wrap">
    <div class="gate-card">
      <div class="shield">🔐</div>
      <h2 style="margin:0 0 6px;">CipherVault PC Access</h2>
      <p style="margin:0;color:var(--text-sec);font-size:14px;">
        Same-network session only. Enter the 6-digit pairing PIN displayed on your phone.
      </p>
      <input id="pinInput" class="pin-input" type="tel" inputmode="numeric" maxlength="6" placeholder="••••••" autocomplete="off" />
      <button id="pairBtn" class="btn btn-primary" onclick="submitPin()">Unlock Session</button>
      <div id="pairErr" class="err"></div>
      <p id="pairHint" style="margin:12px 0 0;font-size:11px;color:var(--muted);">
        Phone approval required. Sessions auto-logout after 7 days unopened on PC or when disconnected from your phone.
      </p>
    </div>
  </div>

  <!-- Main Workspace -->
  <div id="workspace" class="hidden" style="display:flex;flex-direction:column;flex:1;">
    <header>
      <div class="brand">
        <h1>CipherVault</h1>
        <span class="pill">● Same Wi-Fi</span>
        <span class="kbd-hint">Ctrl+K Search · Ctrl+N New · Ctrl+S Save</span>
      </div>
      <div class="header-actions">
        <input id="searchBox" class="search" type="search" placeholder="Search or has:image, is:locked (Ctrl+K)…" oninput="render()" />
        <button class="btn btn-ghost" onclick="toggleView()" id="viewBtn">List</button>
        <button class="btn btn-ghost" onclick="newNote(true)">+ Checklist</button>
        <button class="btn btn-primary" style="width:auto;" onclick="newNote(false)">+ Note</button>
        <button class="btn btn-ghost" onclick="refreshNotes()" title="Refresh">↻</button>
        <button class="btn btn-danger" onclick="logout()">Disconnect</button>
      </div>
    </header>

    <div class="toolbar">
      <div id="catBar" class="cats"></div>
    </div>

    <div id="trashBar" class="trash-bar hidden">
      <span style="font-size:13px;color:var(--text-sec);">Notes in Trash auto-delete after 30 days.</span>
      <button class="btn btn-danger" style="min-height:36px;padding:6px 12px;font-size:12px;" onclick="emptyTrash()">Empty Trash</button>
    </div>

    <div id="layout" class="layout">
      <div>
        <div id="notesGrid" class="grid"></div>
        <div id="emptyState" class="empty hidden">No matching notes found.</div>
      </div>

      <div id="editorWrap" class="hidden">
        <div class="editor">
          <div class="row" style="justify-content:space-between;">
            <strong id="editorHeading">Note</strong>
            <div class="row">
              <button class="btn btn-ghost" id="editorStarBtn" onclick="toggleEditorStar()" title="Star">☆</button>
              <button class="btn btn-ghost hidden" id="editorArchiveBtn" onclick="toggleEditorArchive()">Archive</button>
              <button class="btn btn-ghost hidden" id="editorRestoreBtn" onclick="restoreEditorNote()">Restore</button>
              <button class="btn btn-danger hidden" id="editorTrashBtn" onclick="trashEditorNote()">Trash</button>
              <button class="btn btn-ghost" onclick="closeEditor()">Close</button>
            </div>
          </div>
          <input id="edTitle" class="field" placeholder="Note title…" />
          <div class="row">
            <select id="edCat" style="flex:1;"></select>
            <select id="edLockMode" style="flex:1;" onchange="onLockModeChange()">
              <option value="NONE">Lock: Standard</option>
              <option value="MASTER_KEY">Lock: Master Key</option>
              <option value="CUSTOM_PIN">Lock: Dedicated PIN</option>
            </select>
          </div>
          <input id="edCustomPin" class="field hidden" type="password" placeholder="Dedicated Note PIN (min 4 characters)…" />
          <div class="row">
            <input id="edRemAt" class="field" type="datetime-local" style="flex:1.4;" title="Reminder date & time" />
            <select id="edRec" style="flex:1;">
              <option value="NONE">No repeat</option>
              <option value="DAILY">Repeat: Daily</option>
              <option value="WEEKLY">Repeat: Weekly</option>
              <option value="MONTHLY">Repeat: Monthly</option>
              <option value="YEARLY">Repeat: Yearly</option>
            </select>
            <button type="button" class="btn btn-ghost" style="min-height:38px;padding:6px 10px;font-size:12px;" onclick="clearReminder()">Clear</button>
          </div>
          <textarea id="edBody" placeholder="Write Markdown notes or - [ ] checklist items…"></textarea>
          <div class="checklist-box">
            <div class="row">
              <input id="edChkNew" class="field" style="flex:1;" placeholder="Add checklist item…" onkeydown="if(event.key==='Enter'){event.preventDefault();addChecklistItem();}" />
              <button type="button" class="btn btn-ghost" onclick="addChecklistItem()">+ Item</button>
              <button type="button" class="btn btn-ghost" onclick="clearCompletedChecklist()" title="Remove checked">Clean</button>
            </div>
            <div id="edChecklist" class="checklist-box"></div>
          </div>
          <div class="attach-bar">
            <span id="edImgLabel" style="font-size:12px;color:var(--text-sec);">Images (0/4) · JPG, PNG, WebP, GIF, BMP, HEIC</span>
            <input id="edImgInput" type="file" accept="image/jpeg,image/png,image/webp,image/gif,image/bmp,image/heic,image/heif,image/avif,image/*" multiple class="hidden" onchange="handleImageFiles(this.files)" />
            <button type="button" class="btn btn-ghost" style="min-height:36px;padding:6px 12px;font-size:12px;" onclick="triggerImagePick()">+ Attach Image</button>
          </div>
          <div id="edImages" class="imgs"></div>
          <div class="row" style="justify-content:space-between;">
            <span id="edMeta" style="font-size:12px;color:var(--muted);">AES-256-GCM · Ctrl+S to save</span>
            <button class="btn btn-primary" style="width:auto;" onclick="saveNote()">Encrypt & Save</button>
          </div>
        </div>
      </div>
    </div>
  </div>
</div>

<!-- Unlock Locked Note Modal -->
<div id="unlockModal" class="modal-backdrop hidden">
  <div class="modal-card">
    <h3 id="unlockTitle" style="margin:0;">Unlock Protected Note</h3>
    <p id="unlockSub" style="margin:0;font-size:13px;color:var(--text-sec);">
      Enter password or PIN to decrypt this note.
    </p>
    <input id="unlockInput" class="field" type="password" placeholder="Password or Note PIN…" onkeydown="if(event.key==='Enter'){confirmUnlockNote();}" />
    <div id="unlockErr" class="err" style="margin:0;"></div>
    <div class="row" style="justify-content:flex-end;">
      <button class="btn btn-ghost" onclick="closeUnlockModal()">Cancel</button>
      <button class="btn btn-primary" style="width:auto;" onclick="confirmUnlockNote()">Decrypt</button>
    </div>
  </div>
</div>

<div id="toast" class="toast"></div>
<div id="lightbox" class="lightbox hidden" onclick="this.classList.add('hidden')">
  <img id="lightboxImg" src="" alt="Attachment preview" />
</div>

<script>
const FAVORITES = '__favorites__';
const REMINDERS = '__reminders__';
const ATTACHMENTS = '__attachments__';
const ARCHIVE = '__archive__';
const TRASH = '__trash__';
let token = localStorage.getItem('cv_token') || sessionStorage.getItem('cv_token') || '';
let categories = [];
let notes = [];
let selectedCat = null;
let listView = false;
let activeNote = null;
let edPinned = false;
let edImages = [];
let edSecret = '';
let pendingUnlockNoteId = null;

function toast(msg) {
  const t = document.getElementById('toast');
  t.textContent = msg;
  t.style.display = 'block';
  clearTimeout(window._tt);
  window._tt = setTimeout(() => t.style.display = 'none', 2600);
}

function esc(s) {
  return String(s || '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
}

async function api(path, opts = {}) {
  const headers = Object.assign({'Content-Type': 'application/json'}, opts.headers || {});
  if (token) headers['X-CV-Token'] = token;
  const res = await fetch(path, Object.assign({}, opts, { headers }));
  if (res.status === 401) {
    token = '';
    localStorage.removeItem('cv_token');
    sessionStorage.removeItem('cv_token');
    clearInterval(sessionTimer);
    showGate();
    throw new Error('Unauthorized');
  }
  if (res.status === 423) {
    toast('Phone vault locked — unlock your phone to resume.');
    throw new Error('Phone vault locked');
  }
  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(data.error || ('HTTP ' + res.status));
  return data;
}

function showGate() {
  document.getElementById('gate').classList.remove('hidden');
  document.getElementById('workspace').classList.add('hidden');
  document.getElementById('pinInput').focus();
}

function showWorkspace() {
  document.getElementById('gate').classList.add('hidden');
  document.getElementById('workspace').classList.remove('hidden');
}

let pollTimer = null;
let sessionTimer = null;

async function submitPin() {
  const pin = document.getElementById('pinInput').value.trim();
  const err = document.getElementById('pairErr');
  const btn = document.getElementById('pairBtn');
  err.textContent = '';
  if (pin.length !== 6) { err.textContent = 'Enter the 6-digit PIN from your phone.'; return; }
  btn.disabled = true;
  btn.textContent = 'Requesting approval…';
  try {
    const res = await fetch('/api/pair', {
      method: 'POST',
      headers: {'Content-Type': 'application/json'},
      body: JSON.stringify({ pin })
    });
    const data = await res.json();
    if (!res.ok) {
      btn.disabled = false;
      btn.textContent = 'Unlock Session';
      err.textContent = data.error || 'Invalid PIN';
      return;
    }
    if (data.status === 'PENDING' && data.requestId) {
      err.style.color = '#F59E0B';
      err.textContent = 'Approve this login on your Android phone…';
      pollApproval(data.requestId);
    }
  } catch (e) {
    btn.disabled = false;
    btn.textContent = 'Unlock Session';
    err.textContent = e.message || 'Connection failed';
  }
}

function pollApproval(requestId) {
  clearInterval(pollTimer);
  pollTimer = setInterval(async () => {
    try {
      const res = await fetch('/api/pair/status?id=' + encodeURIComponent(requestId));
      const data = await res.json();
      if (data.status === 'APPROVED' && data.token) {
        clearInterval(pollTimer);
        token = data.token;
        localStorage.setItem('cv_token', token);
        document.getElementById('pairBtn').disabled = false;
        document.getElementById('pairBtn').textContent = 'Unlock Session';
        document.getElementById('pairErr').textContent = '';
        showWorkspace();
        await refreshNotes();
        startSessionWatch();
      } else if (data.status !== 'PENDING') {
        clearInterval(pollTimer);
        document.getElementById('pairBtn').disabled = false;
        document.getElementById('pairBtn').textContent = 'Unlock Session';
        const err = document.getElementById('pairErr');
        err.style.color = '#FCA5A5';
        err.textContent = data.error || 'Login denied on phone';
      }
    } catch (_) {
      clearInterval(pollTimer);
      document.getElementById('pairBtn').disabled = false;
      document.getElementById('pairBtn').textContent = 'Unlock Session';
    }
  }, 1500);
}

function startSessionWatch() {
  clearInterval(sessionTimer);
  // Silent check (does NOT extend 7-day inactivity timer).
  // Only 401 (explicit logout from phone or 7-day timeout) clears the saved session.
  sessionTimer = setInterval(async () => {
    if (!token) { clearInterval(sessionTimer); return; }
    try {
      const res = await fetch('/api/status', { headers: { 'X-CV-Token': token } });
      if (res.status === 401) {
        token = '';
        localStorage.removeItem('cv_token');
        sessionStorage.removeItem('cv_token');
        clearInterval(sessionTimer);
        closeEditor();
        showGate();
        const err = document.getElementById('pairErr');
        err.style.color = '#FCA5A5';
        err.textContent = 'Logged out from phone or 7-day inactivity timeout reached.';
      }
    } catch (_) {
      // Phone app may be temporarily closed/restarting — keep token saved so session resumes automatically!
    }
  }, 10000);
}

async function logout() {
  try { await api('/api/logout', { method: 'POST' }); } catch (_) {}
  token = '';
  localStorage.removeItem('cv_token');
  sessionStorage.removeItem('cv_token');
  clearInterval(sessionTimer);
  closeEditor();
  showGate();
}

async function refreshNotes() {
  try {
    const data = await api('/api/notes');
    categories = data.categories || [];
    notes = data.notes || [];
    render();
  } catch (_) {}
}

function colorForCat(id) {
  if (id === FAVORITES || id === REMINDERS) return '#F59E0B';
  if (id === ARCHIVE) return '#8B5CF6';
  if (id === TRASH) return '#EF4444';
  if (!id || id === ATTACHMENTS) return '#06B6D4';
  const c = categories.find(x => x.id === id);
  return c ? c.colorHex : '#06B6D4';
}

function toggleView() {
  listView = !listView;
  document.getElementById('viewBtn').textContent = listView ? 'Grid' : 'List';
  render();
}

function selectCat(id) {
  selectedCat = id;
  document.documentElement.style.setProperty('--accent', colorForCat(id));
  render();
}

function render() {
  const q = document.getElementById('searchBox').value.trim().toLowerCase();
  const catMap = Object.fromEntries(categories.map(c => [c.id, c]));
  const activeNonTrashed = notes.filter(n => !n.trashedAt);
  const activeMain = activeNonTrashed.filter(n => !n.isArchived);
  const favCount = activeMain.filter(n => n.pinned).length;
  const remCount = activeNonTrashed.filter(n => n.hasReminder).length;
  const imgCount = activeNonTrashed.filter(n => n.imageCount > 0).length;
  const archCount = activeNonTrashed.filter(n => n.isArchived).length;
  const trashCount = notes.filter(n => n.trashedAt > 0).length;
  const counts = {};
  activeMain.forEach(n => counts[n.categoryId] = (counts[n.categoryId] || 0) + 1);

  document.getElementById('trashBar').classList.toggle('hidden', selectedCat !== TRASH || trashCount === 0);

  const bar = document.getElementById('catBar');
  const pills = [
    { id: null, label: 'All', color: '#06B6D4', count: activeMain.length },
    { id: FAVORITES, label: '★ Starred', color: '#F59E0B', count: favCount },
    { id: REMINDERS, label: '🔔 Reminders', color: '#F59E0B', count: remCount },
    { id: ATTACHMENTS, label: '🖼 Images', color: '#06B6D4', count: imgCount },
    ...categories.map(c => ({ id: c.id, label: c.name, color: c.colorHex, count: counts[c.id] || 0 })),
    { id: ARCHIVE, label: '📦 Archive', color: '#8B5CF6', count: archCount },
    { id: TRASH, label: '🗑 Trash', color: '#EF4444', count: trashCount }
  ];
  bar.innerHTML = pills.map(p => `
    <button class="cat-chip ${'$'}{selectedCat === p.id ? 'active' : ''}"
      style="--chip-color:${'$'}{p.color}" onclick="selectCat(${'$'}{p.id === null ? 'null' : `'${'$'}{esc(p.id)}'`})">
      <span class="dot" style="background:${'$'}{selectedCat === p.id ? '#060B18' : p.color}"></span>
      ${'$'}{esc(p.label)} <span style="opacity:.7">${'$'}{p.count}</span>
    </button>
  `).join('');

  const tokens = q ? q.split(/\s+/).filter(Boolean) : [];
  const filtered = notes.filter(n => {
    const catOk =
      selectedCat === null ? (!n.isArchived && !n.trashedAt) :
      selectedCat === FAVORITES ? (!n.isArchived && !n.trashedAt && n.pinned) :
      selectedCat === REMINDERS ? (!n.trashedAt && n.hasReminder) :
      selectedCat === ATTACHMENTS ? (!n.trashedAt && n.imageCount > 0) :
      selectedCat === ARCHIVE ? (!n.trashedAt && n.isArchived) :
      selectedCat === TRASH ? (n.trashedAt > 0) :
      (!n.isArchived && !n.trashedAt && n.categoryId === selectedCat);
    const catName = (catMap[n.categoryId]?.name || '').toLowerCase();
    const sOk = tokens.every(tok => {
      if (tok === 'has:image' || tok === 'has:images') return n.imageCount > 0 && !n.locked;
      if (tok === 'has:reminder') return !!n.hasReminder;
      if (tok === 'is:locked') return !!n.locked;
      if (tok === 'is:checklist') return n.checklistTotal > 0 && !n.locked;
      if (tok === 'is:starred') return !!n.pinned;
      if (tok === 'is:archived') return !!n.isArchived;
      if (tok === 'is:trash') return n.trashedAt > 0;
      return (n.title || '').toLowerCase().includes(tok) ||
        (!n.locked && (n.preview || '').toLowerCase().includes(tok)) ||
        catName.includes(tok);
    });
    return catOk && sOk;
  });

  const grid = document.getElementById('notesGrid');
  grid.className = 'grid' + (listView ? ' list-view' : '');
  document.getElementById('emptyState').classList.toggle('hidden', filtered.length > 0);
  grid.innerHTML = filtered.map(n => {
    const c = catMap[n.categoryId] || { name: 'General', colorHex: '#06B6D4' };
    const badges = [];
    if (n.locked) badges.push('<span class="badge badge-lock">Locked</span>');
    if (n.checklistTotal > 0 && !n.locked) badges.push(`<span class="badge badge-chk">☑ ${'$'}{n.checklistDone}/${'$'}{n.checklistTotal}</span>`);
    if (n.imageCount > 0 && !n.locked) badges.push(`<span class="badge badge-img">🖼 ${'$'}{n.imageCount}</span>`);
    if (n.reminderLabel && !n.locked) badges.push(`<span class="badge badge-rem">🔔 ${'$'}{esc(n.reminderLabel)}</span>`);
    const isSel = activeNote && activeNote.id === n.id;
    return `
      <div class="card ${'$'}{isSel ? 'selected' : ''}" style="--c:${'$'}{c.colorHex}" onclick="openNote('${'$'}{esc(n.id)}', ${'$'}{n.locked}, '${'$'}{esc(n.lockMode || 'NONE')}')">
        <div class="card-top">
          <span class="cat-label"><span class="dot" style="background:${'$'}{c.colorHex}"></span>${'$'}{esc(c.name)}</span>
          <button class="star-btn ${'$'}{n.pinned ? 'on' : ''}" onclick="event.stopPropagation();toggleStar('${'$'}{esc(n.id)}')" title="Star">
            ${'$'}{n.pinned ? '★' : '☆'}
          </button>
        </div>
        <h3>${'$'}{esc(n.title)}</h3>
        <p class="preview">${'$'}{esc(n.preview || (n.locked ? 'Protected on device' : 'Empty encrypted note'))}</p>
        <div class="card-foot">
          <span>${'$'}{esc(n.updatedLabel || '')}</span>
          <div class="badges">${'$'}{badges.join('')}</div>
        </div>
      </div>
    `;
  }).join('');
}

async function toggleStar(id) {
  try {
    await api('/api/note/star', { method: 'POST', body: JSON.stringify({ id }) });
    await refreshNotes();
  } catch (e) { toast(e.message); }
}

function toDatetimeLocalValue(ms) {
  if (!ms || ms <= 0) return '';
  const d = new Date(ms);
  const pad = n => String(n).padStart(2, '0');
  return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate()) + 'T' + pad(d.getHours()) + ':' + pad(d.getMinutes());
}

function populateEditor(n) {
  activeNote = n;
  edPinned = !!n.pinned;
  edImages = n.images || [];
  document.getElementById('editorHeading').textContent = n.trashedAt ? 'Trashed Note' : 'Edit Encrypted Note';
  document.getElementById('edTitle').value = n.title || '';
  document.getElementById('edBody').value = n.body || '';
  fillCatSelect(n.categoryId);
  document.getElementById('edLockMode').value = n.lockMode || 'NONE';
  document.getElementById('edCustomPin').value = n.lockMode === 'CUSTOM_PIN' ? edSecret : '';
  onLockModeChange();
  document.getElementById('edRec').value = n.reminderRecurrence || 'NONE';
  document.getElementById('edRemAt').value = toDatetimeLocalValue(n.reminderAt);
  document.getElementById('editorStarBtn').textContent = edPinned ? '★' : '☆';

  const archBtn = document.getElementById('editorArchiveBtn');
  const restBtn = document.getElementById('editorRestoreBtn');
  const trashBtn = document.getElementById('editorTrashBtn');
  archBtn.classList.toggle('hidden', !!n.trashedAt);
  archBtn.textContent = n.isArchived ? 'Unarchive' : 'Archive';
  restBtn.classList.toggle('hidden', !n.trashedAt);
  trashBtn.classList.remove('hidden');
  trashBtn.textContent = n.trashedAt ? 'Delete Forever' : 'Trash';

  renderChecklistFromBody();
  renderImages();
  openEditorWrap();
  render();
}

async function openNote(id, locked, lockMode) {
  if (locked) {
    pendingUnlockNoteId = id;
    document.getElementById('unlockTitle').textContent = lockMode === 'CUSTOM_PIN' ? 'Enter Dedicated Note PIN' : 'Enter Master Password';
    document.getElementById('unlockSub').textContent = lockMode === 'CUSTOM_PIN'
      ? 'This note is encrypted with its own dedicated PIN.'
      : 'Verify your vault Master Password to view & edit this note.';
    document.getElementById('unlockInput').value = '';
    document.getElementById('unlockErr').textContent = '';
    document.getElementById('unlockModal').classList.remove('hidden');
    document.getElementById('unlockInput').focus();
    return;
  }
  edSecret = '';
  try {
    const n = await api('/api/note?id=' + encodeURIComponent(id));
    populateEditor(n);
  } catch (e) { toast(e.message); }
}

function closeUnlockModal() {
  pendingUnlockNoteId = null;
  document.getElementById('unlockModal').classList.add('hidden');
}

async function confirmUnlockNote() {
  if (!pendingUnlockNoteId) return;
  const secret = document.getElementById('unlockInput').value;
  const err = document.getElementById('unlockErr');
  err.textContent = '';
  if (!secret) { err.textContent = 'Enter your password or PIN.'; return; }
  try {
    const n = await api('/api/note/unlock', {
      method: 'POST',
      body: JSON.stringify({ id: pendingUnlockNoteId, secret })
    });
    edSecret = secret;
    closeUnlockModal();
    populateEditor(n);
  } catch (e) {
    err.textContent = e.message || 'Unlock failed';
  }
}

function newNote(asChecklist) {
  activeNote = { id: null, isArchived: false, trashedAt: 0 };
  edSecret = '';
  edPinned = selectedCat === FAVORITES;
  edImages = [];
  document.getElementById('editorHeading').textContent = asChecklist ? 'New Checklist' : 'New Encrypted Note';
  document.getElementById('edTitle').value = '';
  document.getElementById('edBody').value = asChecklist ? '- [ ] ' : '';
  const isSpecial = [null, FAVORITES, REMINDERS, ATTACHMENTS, ARCHIVE, TRASH].includes(selectedCat);
  fillCatSelect(!isSpecial ? selectedCat : (categories[0]?.id || 'cat_personal'));
  document.getElementById('edLockMode').value = 'NONE';
  document.getElementById('edCustomPin').value = '';
  onLockModeChange();
  document.getElementById('edRec').value = 'NONE';
  document.getElementById('edRemAt').value = '';
  document.getElementById('editorStarBtn').textContent = edPinned ? '★' : '☆';
  document.getElementById('editorArchiveBtn').classList.add('hidden');
  document.getElementById('editorRestoreBtn').classList.add('hidden');
  document.getElementById('editorTrashBtn').classList.add('hidden');
  renderChecklistFromBody();
  renderImages();
  openEditorWrap();
  document.getElementById('edTitle').focus();
}

function onLockModeChange() {
  const mode = document.getElementById('edLockMode').value;
  document.getElementById('edCustomPin').classList.toggle('hidden', mode !== 'CUSTOM_PIN');
}

function clearReminder() {
  document.getElementById('edRemAt').value = '';
  document.getElementById('edRec').value = 'NONE';
}

function fillCatSelect(selected) {
  document.getElementById('edCat').innerHTML = categories.map(c =>
    `<option value="${'$'}{esc(c.id)}" ${'$'}{c.id === selected ? 'selected' : ''}>${'$'}{esc(c.name)}</option>`
  ).join('');
}

function openEditorWrap() {
  const wrap = document.getElementById('editorWrap');
  wrap.classList.remove('hidden');
  if (window.innerWidth < 960) wrap.classList.add('editor-overlay');
  document.getElementById('layout').classList.add('has-editor');
}

function closeEditor() {
  activeNote = null;
  edSecret = '';
  const wrap = document.getElementById('editorWrap');
  wrap.classList.add('hidden');
  wrap.classList.remove('editor-overlay');
  document.getElementById('layout').classList.remove('has-editor');
  render();
}

function toggleEditorStar() {
  edPinned = !edPinned;
  document.getElementById('editorStarBtn').textContent = edPinned ? '★' : '☆';
}

async function toggleEditorArchive() {
  if (!activeNote || !activeNote.id) return;
  try {
    const nextArchived = !activeNote.isArchived;
    await api('/api/note/archive', { method: 'POST', body: JSON.stringify({ id: activeNote.id, archived: nextArchived }) });
    toast(nextArchived ? 'Note archived' : 'Moved back to Vault');
    closeEditor();
    await refreshNotes();
  } catch (e) { toast(e.message); }
}

async function restoreEditorNote() {
  if (!activeNote || !activeNote.id) return;
  try {
    await api('/api/note/restore', { method: 'POST', body: JSON.stringify({ id: activeNote.id }) });
    toast('Note restored from Trash');
    closeEditor();
    await refreshNotes();
  } catch (e) { toast(e.message); }
}

async function trashEditorNote() {
  if (!activeNote || !activeNote.id) return;
  try {
    if (activeNote.trashedAt > 0) {
      if (!confirm('Delete this encrypted note permanently?')) return;
      await api('/api/note/purge', { method: 'POST', body: JSON.stringify({ id: activeNote.id }) });
      toast('Permanently deleted');
    } else {
      await api('/api/note/trash', { method: 'POST', body: JSON.stringify({ id: activeNote.id }) });
      toast('Moved to Trash (30-day recovery)');
    }
    closeEditor();
    await refreshNotes();
  } catch (e) { toast(e.message); }
}

async function emptyTrash() {
  if (!confirm('Permanently erase all notes in Trash?')) return;
  try {
    await api('/api/trash/empty', { method: 'POST', body: '{}' });
    toast('Trash emptied');
    await refreshNotes();
  } catch (e) { toast(e.message); }
}

function renderChecklistFromBody() {
  const box = document.getElementById('edChecklist');
  const lines = (document.getElementById('edBody').value || '').split('\n');
  const items = [];
  lines.forEach((l, idx) => {
    const m = l.match(/^\s*- \[([ xX])] (.*)$/);
    if (m) items.push({ idx, done: m[1].toLowerCase() === 'x', text: m[2] });
  });
  box.innerHTML = items.map(it => `
    <div class="chk-row ${'$'}{it.done ? 'done' : ''}">
      <button type="button" class="chk-toggle" onclick="toggleCheckLine(${'$'}{it.idx})">${'$'}{it.done ? '☑' : '☐'}</button>
      <input class="chk-txt" value="${'$'}{esc(it.text)}" onchange="updateCheckLine(${'$'}{it.idx}, this.value)" />
      <button type="button" class="chk-del" onclick="removeCheckLine(${'$'}{it.idx})" title="Remove">×</button>
    </div>
  `).join('');
}

function addChecklistItem() {
  const input = document.getElementById('edChkNew');
  const txt = input.value.trim();
  if (!txt) return;
  const ta = document.getElementById('edBody');
  const cur = ta.value;
  ta.value = cur ? (cur.endsWith('\n') ? cur + '- [ ] ' + txt : cur + '\n- [ ] ' + txt) : ('- [ ] ' + txt);
  input.value = '';
  renderChecklistFromBody();
}

function updateCheckLine(idx, val) {
  const ta = document.getElementById('edBody');
  const lines = ta.value.split('\n');
  if (lines[idx] === undefined) return;
  const prefix = /^\s*- \[[xX]] /.test(lines[idx]) ? '- [x] ' : '- [ ] ';
  lines[idx] = prefix + val;
  ta.value = lines.join('\n');
}

function removeCheckLine(idx) {
  const ta = document.getElementById('edBody');
  const lines = ta.value.split('\n');
  lines.splice(idx, 1);
  ta.value = lines.join('\n');
  renderChecklistFromBody();
}

function clearCompletedChecklist() {
  const ta = document.getElementById('edBody');
  ta.value = ta.value.split('\n').filter(l => !/^\s*- \[[xX]] /.test(l)).join('\n');
  renderChecklistFromBody();
}

function toggleCheckLine(idx) {
  const ta = document.getElementById('edBody');
  const lines = ta.value.split('\n');
  if (!lines[idx]) return;
  if (/^\s*- \[ ] /.test(lines[idx])) lines[idx] = lines[idx].replace('- [ ] ', '- [x] ');
  else if (/^\s*- \[[xX]] /.test(lines[idx])) lines[idx] = lines[idx].replace(/- \[[xX]] /, '- [ ] ');
  ta.value = lines.join('\n');
  renderChecklistFromBody();
}

const MAX_IMAGES = 4;
const MAX_IMG_BYTES = 140000;
const ALLOWED_EXT_RE = /\.(jpe?g|png|webp|gif|bmp|heic|heif|avif)$/i;

function triggerImagePick() {
  if (edImages.length >= MAX_IMAGES) {
    toast('Maximum ' + MAX_IMAGES + ' images per note.');
    return;
  }
  const input = document.getElementById('edImgInput');
  input.value = '';
  input.click();
}

function inferImageMime(file) {
  if (file.type && file.type.startsWith('image/')) return file.type;
  const name = (file.name || '').toLowerCase();
  if (name.endsWith('.png')) return 'image/png';
  if (name.endsWith('.webp')) return 'image/webp';
  if (name.endsWith('.gif')) return 'image/gif';
  if (name.endsWith('.bmp')) return 'image/bmp';
  if (name.endsWith('.heic')) return 'image/heic';
  if (name.endsWith('.heif')) return 'image/heif';
  if (name.endsWith('.avif')) return 'image/avif';
  if (name.endsWith('.jpg') || name.endsWith('.jpeg')) return 'image/jpeg';
  return '';
}

function readAsDataUrl(file) {
  return new Promise((resolve, reject) => {
    const r = new FileReader();
    r.onload = () => resolve(String(r.result || ''));
    r.onerror = () => reject(new Error('Failed to read file'));
    r.readAsDataURL(file);
  });
}

function compressImageDataUrl(dataUrl, mimeType) {
  return new Promise((resolve) => {
    const img = new Image();
    img.onload = () => {
      const maxDim = 1024;
      let w = img.naturalWidth || img.width;
      let h = img.naturalHeight || img.height;
      if (w > maxDim || h > maxDim) {
        const ratio = maxDim / Math.max(w, h);
        w = Math.max(1, Math.round(w * ratio));
        h = Math.max(1, Math.round(h * ratio));
      }
      const canvas = document.createElement('canvas');
      canvas.width = w;
      canvas.height = h;
      const ctx = canvas.getContext('2d');
      ctx.drawImage(img, 0, 0, w, h);
      const targetMime = (mimeType === 'image/png' || mimeType === 'image/webp') ? mimeType : 'image/jpeg';
      let outUrl = canvas.toDataURL(targetMime, 0.78);
      if (outUrl.length * 0.75 > MAX_IMG_BYTES) {
        outUrl = canvas.toDataURL('image/jpeg', 0.68);
      }
      if (outUrl.length * 0.75 > MAX_IMG_BYTES) {
        const s = 0.72;
        canvas.width = Math.max(1, Math.round(w * s));
        canvas.height = Math.max(1, Math.round(h * s));
        canvas.getContext('2d').drawImage(img, 0, 0, canvas.width, canvas.height);
        outUrl = canvas.toDataURL('image/jpeg', 0.60);
      }
      const m = outUrl.match(/^data:(image\/[a-zA-Z0-9.+-]+);base64,(.+)$/);
      if (m) resolve({ mimeType: m[1], base64Data: m[2] });
      else resolve(null);
    };
    img.onerror = () => resolve(null);
    img.src = dataUrl;
  });
}

async function handleImageFiles(fileList) {
  if (!fileList || !fileList.length) return;
  for (const file of Array.from(fileList)) {
    if (edImages.length >= MAX_IMAGES) {
      toast('Limit of ' + MAX_IMAGES + ' images reached.');
      break;
    }
    const mime = inferImageMime(file);
    if (!mime && !ALLOWED_EXT_RE.test(file.name || '')) {
      toast('Only image files are allowed (' + esc(file.name) + ')');
      continue;
    }
    try {
      const dataUrl = await readAsDataUrl(file);
      const rawMatch = dataUrl.match(/^data:(image\/[a-zA-Z0-9.+-]+);base64,(.+)$/);
      const rawSize = rawMatch ? Math.round(rawMatch[2].length * 0.75) : file.size;
      let finalPayload = null;
      // Preserve small GIF/PNG/WebP/HEIC directly so format stays intact; otherwise compress via canvas
      if (rawMatch && rawSize <= MAX_IMG_BYTES && (mime === 'image/gif' || mime === 'image/heic' || mime === 'image/heif' || mime === 'image/webp' || mime === 'image/png' || mime === 'image/avif')) {
        finalPayload = { mimeType: mime || rawMatch[1], base64Data: rawMatch[2] };
      } else {
        finalPayload = await compressImageDataUrl(dataUrl, mime);
        if (!finalPayload && rawMatch && rawSize <= 220000) {
          finalPayload = { mimeType: mime || rawMatch[1], base64Data: rawMatch[2] };
        }
      }
      if (!finalPayload) {
        toast('Could not process ' + file.name + ' (unsupported or too large)');
        continue;
      }
      edImages.push({
        id: 'img_' + Date.now() + '_' + Math.floor(Math.random() * 10000),
        name: (file.name || 'image').slice(0, 60),
        mimeType: finalPayload.mimeType,
        base64Data: finalPayload.base64Data
      });
      renderImages();
      toast('Image attached — click Encrypt & Save');
    } catch (e) {
      toast('Failed to attach image');
    }
  }
}

function removeImage(idx) {
  edImages.splice(idx, 1);
  renderImages();
}

function renderImages() {
  const lbl = document.getElementById('edImgLabel');
  if (lbl) lbl.textContent = 'Images (' + edImages.length + '/' + MAX_IMAGES + ') · JPG, PNG, WebP, GIF, BMP, HEIC';
  const box = document.getElementById('edImages');
  box.innerHTML = edImages.map((img, idx) =>
    `<div class="img-tile">` +
      `<img src="data:${'$'}{esc(img.mimeType)};base64,${'$'}{esc(img.base64Data)}" alt="${'$'}{esc(img.name)}" onclick="openLightbox(this.src)" />` +
      `<button type="button" class="img-del" onclick="removeImage(${'$'}{idx})" title="Remove image">×</button>` +
    `</div>`
  ).join('');
}

function openLightbox(src) {
  document.getElementById('lightboxImg').src = src;
  document.getElementById('lightbox').classList.remove('hidden');
}

async function saveNote() {
  const lockMode = document.getElementById('edLockMode').value;
  const customPin = document.getElementById('edCustomPin').value;
  if (lockMode === 'CUSTOM_PIN' && customPin.length < 4) {
    toast('Dedicated PIN must be at least 4 characters');
    return;
  }
  const remVal = document.getElementById('edRemAt').value;
  const parsedRemAt = remVal ? new Date(remVal).getTime() : 0;
  const payload = {
    id: activeNote && activeNote.id ? activeNote.id : null,
    title: document.getElementById('edTitle').value,
    body: document.getElementById('edBody').value,
    categoryId: document.getElementById('edCat').value,
    pinned: edPinned,
    lockMode,
    customPin: lockMode === 'CUSTOM_PIN' ? customPin : '',
    secret: edSecret || '',
    images: edImages.map(i => ({
      id: i.id,
      name: i.name,
      mimeType: i.mimeType,
      base64Data: i.base64Data
    })),
    reminderRecurrence: document.getElementById('edRec').value,
    reminderAt: isNaN(parsedRemAt) ? 0 : parsedRemAt
  };
  try {
    await api('/api/note', { method: 'POST', body: JSON.stringify(payload) });
    toast('Encrypted & saved to phone vault');
    closeEditor();
    await refreshNotes();
  } catch (e) { toast(e.message); }
}

document.getElementById('edBody').addEventListener('input', renderChecklistFromBody);
document.getElementById('pinInput').addEventListener('keydown', e => { if (e.key === 'Enter') submitPin(); });
window.addEventListener('keydown', e => {
  if (!token) return;
  const mod = e.ctrlKey || e.metaKey;
  if (mod && e.key.toLowerCase() === 'k') {
    e.preventDefault();
    document.getElementById('searchBox').focus();
  } else if (mod && e.key.toLowerCase() === 's') {
    if (!document.getElementById('editorWrap').classList.contains('hidden')) {
      e.preventDefault();
      saveNote();
    }
  } else if (mod && e.key.toLowerCase() === 'n') {
    e.preventDefault();
    newNote(false);
  } else if (e.key === 'Escape') {
    if (!document.getElementById('lightbox').classList.contains('hidden')) {
      document.getElementById('lightbox').classList.add('hidden');
    } else if (!document.getElementById('unlockModal').classList.contains('hidden')) {
      closeUnlockModal();
    } else if (!document.getElementById('editorWrap').classList.contains('hidden')) {
      closeEditor();
    }
  }
});

(async function boot() {
  if (!token) { showGate(); return; }
  try {
    const res = await fetch('/api/status?touch=1', { headers: { 'X-CV-Token': token } });
    if (res.status === 401) {
      token = '';
      localStorage.removeItem('cv_token');
      sessionStorage.removeItem('cv_token');
      showGate();
      return;
    }
    if (res.ok) {
      showWorkspace();
      await refreshNotes();
      startSessionWatch();
    } else {
      throw new Error('locked');
    }
  } catch (_) {
    // Keep saved session token when phone app is closed/locked; retry automatically
    showGate();
    const err = document.getElementById('pairErr');
    err.style.color = '#F59E0B';
    err.textContent = 'Waiting for phone app to reopen… session will resume automatically.';
    clearInterval(sessionTimer);
    sessionTimer = setInterval(async () => {
      try {
        const res = await fetch('/api/status?touch=1', { headers: { 'X-CV-Token': token } });
        if (res.status === 401) {
          token = '';
          localStorage.removeItem('cv_token');
          clearInterval(sessionTimer);
          err.style.color = '#FCA5A5';
          err.textContent = 'Session expired or logged out from phone.';
        } else if (res.ok) {
          clearInterval(sessionTimer);
          err.textContent = '';
          showWorkspace();
          await refreshNotes();
          startSessionWatch();
        }
      } catch (_) {}
    }, 5000);
  }
})();
</script>
</body>
</html>
""".trimIndent()
}

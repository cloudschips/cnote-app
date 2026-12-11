import './styles/editor.css';
import './styles/stickers.css';

import { Editor } from '@tiptap/core';
import StarterKit from '@tiptap/starter-kit';
import TextStyle from '@tiptap/extension-text-style';
import Color from '@tiptap/extension-color';
import Highlight from '@tiptap/extension-highlight';
import FontFamily from '@tiptap/extension-font-family';
import TextAlign from '@tiptap/extension-text-align';
import Placeholder from '@tiptap/extension-placeholder';

import { FontStyleExt } from './extensions/FontStyleExt';
import { FirstLineIndent } from './extensions/FirstLineIndent';
import {
  SupplementSticker,
  findActiveStickerAtSelection
} from './extensions/SupplementSticker';
import { ResizableImage } from './extensions/ResizableImage';
import { VoiceNote } from './extensions/VoiceNote';
import { OverlayManager } from './overlay/OverlayManager';
import {
  PAPER_STYLE_CONFIG,
  type EditorSelectionState,
  type FontRegistrationPayload,
  type PaperStyleId,
  type PaperThemePayload,
  type QuickFontApplyPayload,
  type ReadHeaderPayload,
  type StickerStyleConfig
} from './types';

const paperScaler = document.getElementById('paper-scaler') as HTMLDivElement;
const paperSheet = document.getElementById('paper-sheet') as HTMLDivElement;
const readHeaderEl = document.getElementById('read-header') as HTMLElement;
const editorMount = document.getElementById('editor-mount') as HTMLDivElement;
const overlayLayer = document.getElementById('overlay-layer') as HTMLDivElement;

let paperLogicalWidth = 420;
let currentPaperStyle: PaperStyleId = 'white';
let currentPaperInk = PAPER_STYLE_CONFIG.white.ink;
let currentAccentColor = '#006FCD';
let currentScale = 1;
let defaultIndentChars = 0;
let isReadOnlyMode = false;
let isExportMode = false;
let isReadTagsExpanded = false;
let isTitleComposing = false;
let latestReadHeader: ReadHeaderPayload | null = null;
let contentNotifyTimer: number | null = null;
let suppressContentEmit = false;

function escapeHtml(raw: string): string {
  return raw
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function hexToRgb(hex: string): { r: number; g: number; b: number } {
  const clean = /^#?[0-9a-fA-F]{6}$/.test(hex) ? hex.replace('#', '') : '3B82F6';
  return {
    r: parseInt(clean.slice(0, 2), 16),
    g: parseInt(clean.slice(2, 4), 16),
    b: parseInt(clean.slice(4, 6), 16)
  };
}

function readableTagInk(r: number, g: number, b: number): string {
  const lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255;
  if (lum > 0.56) {
    return `rgb(${Math.round(r * 0.66)}, ${Math.round(g * 0.66)}, ${Math.round(b * 0.66)})`;
  }
  return `rgb(${r}, ${g}, ${b})`;
}

function formatDateParts(rawDate: string): { dateNum: string; weekday: string } {
  const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(rawDate.trim());
  if (!m) return { dateNum: rawDate.trim(), weekday: '' };
  const year = Number(m[1]);
  const month = Number(m[2]);
  const day = Number(m[3]);
  const d = new Date(year, month - 1, day);
  const weeks = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'];
  const wk = Number.isNaN(d.getTime()) ? '' : weeks[d.getDay()];
  return { dateNum: `${m[1]}.${m[2]}.${m[3]}`, weekday: wk };
}

function autoResizeTitleInput(el: HTMLTextAreaElement): void {
  el.style.height = 'auto';
  el.style.height = `${Math.max(28, el.scrollHeight)}px`;
}

function buildTagBoxInnerHtml(
  tagsArr: string[],
  styleId: string,
  rawHex: string,
  expanded: boolean,
  editTrigger: boolean
): string {
  const { r, g, b } = hexToRgb(rawHex);
  const ink = readableTagInk(r, g, b);
  const bg = `rgba(${r}, ${g}, ${b}, 0.13)`;
  const border = `rgba(${r}, ${g}, ${b}, 0.46)`;
  const solid = `rgb(${r}, ${g}, ${b})`;

  const wordsHtml = tagsArr
    .map((name) => `<span class="read-tag-word" data-tag-word="true">${escapeHtml(name)}</span>`)
    .join('');
  const boxVars = `--tag-ink:${ink};--tag-bg:${bg};--tag-border:${border};--tag-solid:${solid};`;
  const expandedCls = expanded ? ' is-expanded' : ' is-single-line';
  const editAttr = editTrigger ? ' data-edit-action="tags"' : '';
  const editCls = editTrigger ? ' is-editable' : '';
  const tagTipSvg =
    styleId === 'tag' && !expanded
      ? `<svg class="read-tag-box-tip" viewBox="0 0 12 24" width="12" height="24" aria-hidden="true"><path d="M12,0.75 L7.0,0.75 Q5.4,0.75 4.2,2.0 L1.1,10.4 Q0.5,12 1.1,13.6 L4.2,22.0 Q5.4,23.25 7.0,23.25 L12,23.25 Z" fill="${bg}"/><path d="M12,0.75 L7.0,0.75 Q5.4,0.75 4.2,2.0 L1.1,10.4 Q0.5,12 1.1,13.6 L4.2,22.0 Q5.4,23.25 7.0,23.25 L12,23.25" fill="none" stroke="${border}" stroke-width="1"/><circle cx="7.0" cy="12" r="1.9" fill="var(--paper-bg)" stroke="${border}" stroke-width="0.9"/></svg>`
      : '';
  const ribbonTailSvg =
    styleId === 'ribbon' && !expanded
      ? `<svg class="read-tag-box-tail" viewBox="0 0 10 24" width="10" height="24" aria-hidden="true"><path d="M0,0.75 L9.25,0.75 L3.8,12 L9.25,23.25 L0,23.25 Z" fill="${bg}"/><path d="M0,0.75 L9.25,0.75 L3.8,12 L9.25,23.25 L0,23.25" fill="none" stroke="${border}" stroke-width="1"/></svg>`
      : '';

  return `<div id="read-header-tag-box" class="read-tag-box read-tag-box--${escapeHtml(styleId)}${expandedCls}${editCls}" style="${boxVars}"${editAttr}>${tagTipSvg}<span class="read-tag-box-body"><span id="read-tag-words" class="read-tag-words">${wordsHtml}</span></span>${ribbonTailSvg}</div>`;
}

function clampSingleLineTagBox(isEditMode: boolean): void {
  const metaRow = document.getElementById('read-header-meta');
  const tagBox = document.getElementById('read-header-tag-box');
  const wordsEl = document.getElementById('read-tag-words');
  if (!tagBox || !wordsEl) return;

  const wordEls = Array.from(wordsEl.querySelectorAll<HTMLElement>('[data-tag-word="true"]'));
  if (wordEls.length === 0) return;

  const firstTop = wordEls[0].offsetTop;
  const wrapped = wordEls.length > 1 && wordEls.some((el) => el.offsetTop > firstTop + 2);
  const firstTruncated = wordEls[0].scrollWidth > wordEls[0].clientWidth + 1;
  if (!wrapped && !firstTruncated) return;

  if (isExportMode) {
    metaRow?.classList.add('is-tags-expanded');
    tagBox.classList.remove('is-single-line');
    tagBox.classList.add('is-expanded');
    tagBox.querySelector('.read-tag-box-tip')?.remove();
    tagBox.querySelector('.read-tag-box-tail')?.remove();
    return;
  }

  if (wrapped) {
    const ellipsisEl = document.createElement('span');
    ellipsisEl.className = 'read-tag-ellipsis';
    ellipsisEl.textContent = '...';
    wordsEl.appendChild(ellipsisEl);

    for (let i = wordEls.length - 1; i >= 1; i--) {
      if (ellipsisEl.offsetTop <= firstTop + 2) break;
      wordEls[i].style.display = 'none';
    }
  }
  if (!isEditMode) {
    tagBox.setAttribute('data-expand-tags', 'true');
    tagBox.classList.add('is-expandable');
  }
}

function renderReadHeader(): void {
  if (!latestReadHeader) {
    readHeaderEl.style.display = 'none';
    readHeaderEl.innerHTML = '';
    delete readHeaderEl.dataset.renderMode;
    updatePaperScale();
    return;
  }

  const h = latestReadHeader;
  const isInteractiveEdit = !isReadOnlyMode && !isExportMode;
  const fontCss = h.titleFontFamily
    ? `'${h.titleFontFamily.replace(/'/g, '')}', 'CnoteSong', serif`
    : `'CnoteSong', serif`;

  const hasDate = Boolean(h.date && h.date.trim());
  const dateParts = hasDate ? formatDateParts(h.date) : { dateNum: '', weekday: '' };
  const cityStr = (h.locationCity || '').trim();
  const weatherStr = (h.weatherIcon || '').trim();
  const hasCity = cityStr.length > 0;
  const hasWeather = weatherStr.length > 0;
  const hasEnv = hasCity || hasWeather;

  const tagsArr = Array.isArray(h.tags)
    ? h.tags.map((t) => String(t || '').trim()).filter((t) => t.length > 0)
    : [];
  const hasTags = tagsArr.length > 0;
  const styleId = h.tagBoxStyle || 'tag';
  const rawHex = (h.tagBoxColorHex && h.tagBoxColorHex.trim()) ? h.tagBoxColorHex.trim() : currentAccentColor;

  // Interactive Edit Mode: show all 4 dedicated stationery zones directly on the paper!
  // Preserve #paper-title-input across metadata refreshes so typing & IME composition never reset.
  if (isInteractiveEdit) {
    readHeaderEl.classList.add('is-edit-mode');
    readHeaderEl.style.display = 'block';

    if (readHeaderEl.dataset.renderMode !== 'edit') {
      readHeaderEl.dataset.renderMode = 'edit';
      readHeaderEl.innerHTML = `
        <div class="paper-zone-top">
          <div class="paper-zone paper-zone--title">
            <textarea id="paper-title-input" class="paper-title-input" rows="1" placeholder="标题" autocomplete="off" spellcheck="false"></textarea>
          </div>
          <div id="paper-zone-env-slot" class="paper-zone paper-zone--env paper-zone--env-edit"></div>
        </div>
        <div id="read-header-meta" class="paper-zone-bottom">
          <div id="paper-zone-date-slot" class="paper-zone paper-zone--date"></div>
          <span class="paper-zone-vsep"></span>
          <div id="read-header-tags-slot" class="paper-zone paper-zone--tags"></div>
        </div>
      `;

      const titleInput = document.getElementById('paper-title-input') as HTMLTextAreaElement | null;
      if (titleInput) {
        titleInput.addEventListener('compositionstart', () => {
          isTitleComposing = true;
        });
        titleInput.addEventListener('compositionend', () => {
          isTitleComposing = false;
          autoResizeTitleInput(titleInput);
          window.AndroidBridge?.onHeaderTitleChanged(titleInput.value);
          updatePaperScale();
        });
        titleInput.addEventListener('input', () => {
          // Collapse pasted newlines so title stays a clean flowing heading
          if (titleInput.value.includes('\n')) {
            const pos = titleInput.selectionStart ?? titleInput.value.length;
            titleInput.value = titleInput.value.replace(/\r?\n/g, ' ');
            titleInput.setSelectionRange(pos, pos);
          }
          autoResizeTitleInput(titleInput);
          if (!isTitleComposing) {
            window.AndroidBridge?.onHeaderTitleChanged(titleInput.value);
          }
          updatePaperScale();
        });
        titleInput.addEventListener('blur', () => {
          isTitleComposing = false;
          window.AndroidBridge?.onHeaderTitleChanged(titleInput.value);
        });
        titleInput.addEventListener('keydown', (e) => {
          if (e.key === 'Enter' && !isTitleComposing) {
            e.preventDefault();
            titleInput.blur();
            editor.commands.focus('start');
          }
        });
      }
    }

    const titleInput = document.getElementById('paper-title-input') as HTMLTextAreaElement | null;
    if (titleInput) {
      titleInput.style.fontFamily = fontCss;
      if (document.activeElement !== titleInput && titleInput.value !== h.title) {
        titleInput.value = h.title;
      }
      autoResizeTitleInput(titleInput);
    }

    const envSlot = document.getElementById('paper-zone-env-slot');
    if (envSlot) {
      envSlot.innerHTML = `<button type="button" class="paper-env-btn${hasCity ? '' : ' is-empty'}" data-edit-action="location">📍${hasCity ? escapeHtml(cityStr) : ''}</button><span class="paper-env-dot">·</span><button type="button" class="paper-env-btn paper-env-btn--weather${hasWeather ? '' : ' is-empty'}" data-edit-action="weather">${hasWeather ? escapeHtml(weatherStr) : '🌤️'}</button>`;
    }

    const dateSlot = document.getElementById('paper-zone-date-slot');
    if (dateSlot) {
      dateSlot.innerHTML = hasDate
        ? `<button type="button" class="paper-date-btn" data-edit-action="date"><span class="paper-date-num">${escapeHtml(dateParts.dateNum)}</span>${dateParts.weekday ? `<span class="paper-date-week">${escapeHtml(dateParts.weekday)}</span>` : ''}<span class="paper-date-caret">▾</span></button>`
        : `<button type="button" class="paper-date-btn" data-edit-action="date"><span class="paper-date-week">选择日期</span><span class="paper-date-caret">▾</span></button>`;
    }

    const tagsSlot = document.getElementById('read-header-tags-slot');
    if (tagsSlot) {
      if (hasTags) {
        tagsSlot.innerHTML = buildTagBoxInnerHtml(tagsArr, styleId, rawHex, false, true);
        clampSingleLineTagBox(true);
      } else {
        tagsSlot.innerHTML = `<button type="button" class="paper-tag-add-btn" data-edit-action="tags">#</button>`;
      }
    }

    updatePaperScale();
    return;
  }

  // Reading Mode & PDF Export Mode
  readHeaderEl.classList.remove('is-edit-mode');
  readHeaderEl.dataset.renderMode = 'read';
  const titleText = h.title.trim();

  if (!titleText && !hasDate && !hasEnv && !hasTags) {
    readHeaderEl.style.display = 'none';
    readHeaderEl.innerHTML = '';
    updatePaperScale();
    return;
  }

  const envZoneHtml = hasEnv
    ? `<div class="paper-zone paper-zone--env">${hasCity ? `<span class="paper-env-city">📍${escapeHtml(cityStr)}</span>` : ''}${hasCity && hasWeather ? `<span class="paper-env-dot">·</span>` : ''}${hasWeather ? `<span class="paper-env-weather">${escapeHtml(weatherStr)}</span>` : ''}</div>`
    : '';

  const dateZoneHtml = hasDate
    ? `<div class="paper-zone paper-zone--date"><span class="paper-date-num">${escapeHtml(dateParts.dateNum)}</span>${dateParts.weekday ? `<span class="paper-date-week">${escapeHtml(dateParts.weekday)}</span>` : ''}</div>`
    : '';

  const tagsZoneHtml = hasTags
    ? `<div id="read-header-tags-slot" class="paper-zone paper-zone--tags">${buildTagBoxInnerHtml(tagsArr, styleId, rawHex, isReadTagsExpanded, false)}</div>`
    : '';

  const metaExpandedCls = isReadTagsExpanded ? ' is-tags-expanded' : '';
  let headerBodyHtml = '';
  if (titleText) {
    const topBand = `<div class="paper-zone-top"><div class="paper-zone paper-zone--title"><h1 class="read-header-title" style="font-family: ${fontCss};">${escapeHtml(titleText)}</h1></div>${envZoneHtml}</div>`;
    const hasBottom = hasDate || hasTags;
    const bottomBand = hasBottom
      ? `<div id="read-header-meta" class="paper-zone-bottom${metaExpandedCls}">${dateZoneHtml}${hasDate && hasTags ? `<span class="paper-zone-vsep"></span>` : ''}${tagsZoneHtml}</div>`
      : '';
    headerBodyHtml = topBand + bottomBand;
  } else if (hasEnv && hasTags) {
    headerBodyHtml = `<div class="paper-zone-top paper-zone-top--meta-only">${dateZoneHtml}${envZoneHtml}</div><div id="read-header-meta" class="paper-zone-bottom${metaExpandedCls}">${tagsZoneHtml}</div>`;
  } else {
    headerBodyHtml = `<div id="read-header-meta" class="paper-zone-bottom paper-zone-bottom--solo${metaExpandedCls}">${dateZoneHtml}${hasDate && hasTags ? `<span class="paper-zone-vsep"></span>` : ''}${tagsZoneHtml}${envZoneHtml}</div>`;
  }

  readHeaderEl.innerHTML = headerBodyHtml;
  readHeaderEl.style.display = 'block';

  if (hasTags && !isReadTagsExpanded) {
    clampSingleLineTagBox(false);
  }

  updatePaperScale();
}

readHeaderEl.addEventListener('click', (e) => {
  const target = e.target as HTMLElement | null;
  const editTrigger = target?.closest<HTMLElement>('[data-edit-action]');
  if (editTrigger && !isReadOnlyMode && !isExportMode) {
    e.stopPropagation();
    const action = editTrigger.getAttribute('data-edit-action');
    if (action === 'date') {
      window.AndroidBridge?.onRequestEditDate();
    } else if (action === 'tags') {
      window.AndroidBridge?.onRequestEditTags();
    } else if (action === 'location') {
      window.AndroidBridge?.onRequestEditLocation();
    } else if (action === 'weather') {
      window.AndroidBridge?.onRequestEditWeather();
    }
    return;
  }

  const expandBox = target?.closest('[data-expand-tags="true"]');
  if (expandBox) {
    e.stopPropagation();
    isReadTagsExpanded = true;
    renderReadHeader();
  }
});

// Tapping anywhere outside the expanded Tag Box automatically collapses it
document.addEventListener('click', (e) => {
  if (!isReadTagsExpanded) return;
  const target = e.target as HTMLElement | null;
  if (target?.closest('#read-header-tag-box')) return;
  isReadTagsExpanded = false;
  renderReadHeader();
});

function updatePaperScale(): void {
  paperSheet.style.width = `${paperLogicalWidth}px`;
  if (isExportMode) {
    currentScale = 1;
    paperScaler.style.transform = 'none';
    paperScaler.style.width = `${paperLogicalWidth}px`;
    paperScaler.style.height = `${paperSheet.scrollHeight}px`;
    return;
  }

  const vw = Math.max(300, document.documentElement.clientWidth || window.innerWidth);
  const targetWidth = vw - 16;
  currentScale = Math.min(targetWidth / paperLogicalWidth, 1.35);
  paperScaler.style.transform = `scale(${currentScale})`;
  paperScaler.style.width = `${paperLogicalWidth * currentScale}px`;
  paperScaler.style.height = `${paperSheet.scrollHeight * currentScale}px`;
  window.AndroidBridge?.onPageHeightChanged(paperSheet.scrollHeight);
}

function extractFirstImageSrc(doc: Editor['state']['doc']): string {
  let first = '';
  doc.descendants((node) => {
    if (!first && node.type.name === 'resizableImage' && node.attrs.src) {
      first = String(node.attrs.src);
      return false;
    }
    return true;
  });
  return first;
}

function computeSnapshot(editor: Editor) {
  const contentJson = JSON.stringify(editor.getJSON());
  const plainText = editor
    .getText({ blockSeparator: '\n' })
    .replace(/\u200B/g, '')
    .trim();
  const wordCount = plainText.replace(/\s+/g, '').length;
  const firstImageSrc = extractFirstImageSrc(editor.state.doc);
  return { contentJson, plainText, wordCount, firstImageSrc };
}

function emitSelectionState(editor: Editor): void {
  const textStyle = editor.getAttributes('textStyle');
  const highlight = editor.getAttributes('highlight');
  const paragraph = editor.getAttributes('paragraph');

  const activeSticker = findActiveStickerAtSelection(editor.view);

  let textAlign: 'left' | 'center' | 'right' = 'left';
  if (editor.isActive({ textAlign: 'center' })) textAlign = 'center';
  else if (editor.isActive({ textAlign: 'right' })) textAlign = 'right';

  const state: EditorSelectionState = {
    bold: editor.isActive('bold') || Number(textStyle.fontWeight) >= 600,
    italic: editor.isActive('italic'),
    fontFamily: (textStyle.fontFamily as string) || '',
    fontWeight: (textStyle.fontWeight as string) || (editor.isActive('bold') ? '700' : '400'),
    fontSize: Number(textStyle.fontSize) || 16,
    textColor: (textStyle.color as string) || '',
    highlightColor: (highlight.color as string) || '',
    indentChars: Number(paragraph.indentChars) || 0,
    textAlign,
    bulletList: editor.isActive('bulletList'),
    orderedList: editor.isActive('orderedList'),
    canUndo: editor.can().undo(),
    canRedo: editor.can().redo(),
    activeStickerId: activeSticker?.attrs.stickerId || null,
    activeStickerPreset: activeSticker?.attrs.preset || null
  };

  window.AndroidBridge?.onSelectionStateChanged(JSON.stringify(state));
}

const editor = new Editor({
  element: editorMount,
  extensions: [
    StarterKit.configure({
      heading: false,
      codeBlock: false,
      blockquote: false
    }),
    TextStyle,
    Color,
    Highlight.configure({ multicolor: true }),
    FontFamily,
    FontStyleExt,
    FirstLineIndent,
    TextAlign.configure({ types: ['paragraph'] }),
    Placeholder.configure({
      placeholder: '写下此刻…'
    }),
    SupplementSticker,
    ResizableImage,
    VoiceNote
  ],
  content: { type: 'doc', content: [{ type: 'paragraph' }] },
  onUpdate: ({ editor: ed }) => {
    overlayManager.refresh();
    updatePaperScale();
    emitSelectionState(ed);

    if (suppressContentEmit) return;
    if (contentNotifyTimer !== null) {
      window.clearTimeout(contentNotifyTimer);
    }
    contentNotifyTimer = window.setTimeout(() => {
      const snap = computeSnapshot(ed);
      window.AndroidBridge?.onContentChanged(
        snap.contentJson,
        snap.plainText,
        snap.wordCount,
        snap.firstImageSrc
      );
    }, 280);
  },
  onSelectionUpdate: ({ editor: ed }) => {
    overlayManager.refresh();
    emitSelectionState(ed);
  },
  onTransaction: () => {
    requestAnimationFrame(() => {
      overlayManager.refresh();
      updatePaperScale();
    });
  }
});

const overlayManager = new OverlayManager(
  editor,
  paperSheet,
  overlayLayer,
  () => currentScale,
  () => paperLogicalWidth
);

const resizeObserver = new ResizeObserver(() => {
  updatePaperScale();
  overlayManager.refresh();
});
resizeObserver.observe(paperSheet);
window.addEventListener('resize', () => {
  updatePaperScale();
  overlayManager.refresh();
});

function registerDynamicFonts(fonts: FontRegistrationPayload[]): void {
  let styleEl = document.getElementById('cnote-user-fonts') as HTMLStyleElement | null;
  if (!styleEl) {
    styleEl = document.createElement('style');
    styleEl.id = 'cnote-user-fonts';
    document.head.appendChild(styleEl);
  }
  const rules = fonts
    .filter((f) => f.cssFamilyName && f.url)
    .map(
      (f) => `@font-face {
  font-family: '${f.cssFamilyName.replace(/'/g, '')}';
  src: url('${f.url}');
  font-display: swap;
}`
    )
    .join('\n');
  styleEl.textContent = rules;
}

function applyCanvasTheme(theme: PaperThemePayload): void {
  const root = document.documentElement.style;
  root.setProperty('--canvas-bg', theme.canvasBackground);
  root.setProperty('--accent-color', theme.accentColor);
  if (theme.accentColor) {
    currentAccentColor = theme.accentColor;
    renderReadHeader();
  }
}

function applyPaperConfig(
  styleIdRaw: string,
  widthPx: number,
  preserveExistingInk: boolean
): void {
  const nextStyle: PaperStyleId =
    styleIdRaw in PAPER_STYLE_CONFIG ? (styleIdRaw as PaperStyleId) : 'white';
  const prevInk = currentPaperInk;
  const nextCfg = PAPER_STYLE_CONFIG[nextStyle];

  if (preserveExistingInk && nextStyle !== currentPaperStyle) {
    const { state, view } = editor;
    const textStyleType = state.schema.marks.textStyle;
    const tr = state.tr;
    let changed = false;

    state.doc.descendants((node, pos) => {
      if (!node.isText) return true;
      const inSticker = node.marks.some((m) => m.type.name === 'supplementSticker');
      if (inSticker) return true;
      const existingStyle = node.marks.find((m) => m.type.name === 'textStyle');
      if (existingStyle?.attrs.color) return true;

      const mergedAttrs = { ...(existingStyle?.attrs || {}), color: prevInk };
      tr.addMark(pos, pos + node.nodeSize, textStyleType.create(mergedAttrs));
      changed = true;
      return true;
    });

    if (changed) {
      view.dispatch(tr);
    }
  }

  currentPaperStyle = nextStyle;
  currentPaperInk = nextCfg.ink;
  paperLogicalWidth = Math.max(360, Math.min(540, Math.round(widthPx || 420)));
  paperSheet.style.width = `${paperLogicalWidth}px`;

  paperSheet.classList.remove(
    'paper-sheet--white',
    'paper-sheet--yellow',
    'paper-sheet--green',
    'paper-sheet--leaves',
    'paper-sheet--clouds'
  );
  paperSheet.classList.add(`paper-sheet--${nextStyle}`);

  const root = document.documentElement.style;
  root.setProperty('--paper-bg', nextCfg.background);
  root.setProperty('--paper-ink', nextCfg.ink);
  root.setProperty('--paper-secondary-ink', nextCfg.secondaryInk);

  renderReadHeader();
  updatePaperScale();
  overlayManager.refresh();
}

window.CnoteEditor = {
  setDocument(contentJson: string) {
    suppressContentEmit = true;
    isReadTagsExpanded = false;
    try {
      const parsed = contentJson ? JSON.parse(contentJson) : null;
      if (parsed && parsed.type === 'doc') {
        editor.commands.setContent(parsed, false);
      } else {
        editor.commands.setContent(
          {
            type: 'doc',
            content: [
              {
                type: 'paragraph',
                attrs: defaultIndentChars > 0 ? { indentChars: defaultIndentChars } : {}
              }
            ]
          },
          false
        );
      }
    } catch {
      editor.commands.setContent({ type: 'doc', content: [{ type: 'paragraph' }] }, false);
    } finally {
      suppressContentEmit = false;
      requestAnimationFrame(() => {
        updatePaperScale();
        overlayManager.refresh();
        emitSelectionState(editor);
      });
    }
  },

  setTheme(themeJson: string) {
    try {
      applyCanvasTheme(JSON.parse(themeJson) as PaperThemePayload);
    } catch {
      // ignore
    }
  },

  setPaperConfig(paperStyle: string, paperWidth: number, preserveExistingInk: boolean) {
    applyPaperConfig(paperStyle, paperWidth, preserveExistingInk);
  },

  setDefaultBodyFont(cssFamilyName: string) {
    if (cssFamilyName) {
      document.documentElement.style.setProperty(
        '--default-body-font',
        `'${cssFamilyName.replace(/'/g, '')}'`
      );
    }
  },

  setDefaultIndent(chars: number) {
    defaultIndentChars = chars === 4 ? 4 : chars === 2 ? 2 : 0;
  },

  setReadHeader(headerJson: string) {
    try {
      latestReadHeader = JSON.parse(headerJson) as ReadHeaderPayload;
    } catch {
      latestReadHeader = null;
    }
    renderReadHeader();
  },

  registerFonts(fontsJson: string) {
    try {
      registerDynamicFonts(JSON.parse(fontsJson) as FontRegistrationPayload[]);
    } catch {
      // ignore
    }
  },

  setReadOnly(readOnly: boolean) {
    isReadOnlyMode = readOnly;
    isReadTagsExpanded = false;
    paperSheet.classList.toggle('is-readonly', readOnly);
    editor.setEditable(!readOnly);
    overlayManager.setReadOnly(readOnly);
    renderReadHeader();
    if (readOnly) {
      (document.activeElement as HTMLElement | null)?.blur();
    }
  },

  setPlayingAudio(audioId: string) {
    paperSheet.querySelectorAll<HTMLElement>('span[data-cnote-voice="true"]').forEach((el) => {
      el.classList.toggle('is-playing', Boolean(audioId) && el.getAttribute('data-audio-id') === audioId);
    });
  },

  execCommand(command: string, payloadJson?: string) {
    let payload: any = {};
    if (payloadJson) {
      try {
        payload = JSON.parse(payloadJson);
      } catch {
        payload = {};
      }
    }

    switch (command) {
      case 'toggleBold':
        editor.chain().focus().toggleBold().run();
        break;
      case 'toggleItalic':
        editor.chain().focus().toggleItalic().run();
        break;
      case 'setFontFamily':
        if (payload.fontFamily) {
          editor.chain().focus().setFontFamily(String(payload.fontFamily)).run();
        }
        break;
      case 'setFontSize':
        if (payload.fontSize) {
          editor.chain().focus().setFontSize(Number(payload.fontSize)).run();
        }
        break;
      case 'setTextColor':
        if (payload.color) {
          editor.chain().focus().setColor(String(payload.color)).run();
        } else {
          editor.chain().focus().unsetColor().run();
        }
        break;
      case 'setHighlightColor':
        if (payload.color) {
          editor.chain().focus().setHighlight({ color: String(payload.color) }).run();
        } else {
          editor.chain().focus().unsetHighlight().run();
        }
        break;
      case 'applyQuickFont': {
        const qf = payload as QuickFontApplyPayload;
        let chain = editor.chain().focus();
        if (typeof qf.bold === 'boolean') {
          if (qf.bold) {
            chain = chain.setBold();
          } else {
            chain = chain.unsetBold();
            if (editor.getAttributes('textStyle').fontWeight) {
              chain = chain.setMark('textStyle', { fontWeight: null });
            }
          }
        }
        if (typeof qf.italic === 'boolean') {
          chain = qf.italic ? chain.setItalic() : chain.unsetItalic();
        }
        if (qf.fontFamily) chain = chain.setFontFamily(qf.fontFamily);
        if (qf.fontSize) chain = chain.setFontSize(Number(qf.fontSize));
        if (qf.textColor) chain = chain.setColor(qf.textColor);
        else chain = chain.unsetColor();
        if (qf.highlightColor) chain = chain.setHighlight({ color: qf.highlightColor });
        else chain = chain.unsetHighlight();
        chain.run();
        break;
      }
      case 'setIndentChars':
        editor.chain().focus().setIndentChars(Number(payload.chars) || 0).run();
        break;
      case 'setTextAlign':
        if (payload.align) {
          editor.chain().focus().setTextAlign(payload.align).run();
        }
        break;
      case 'toggleBulletList':
        editor.chain().focus().toggleBulletList().run();
        break;
      case 'toggleOrderedList':
        editor.chain().focus().toggleOrderedList().run();
        break;
      case 'insertSticker':
        editor.commands.insertSupplementSticker(payload as Partial<StickerStyleConfig>);
        break;
      case 'updateStickerStyle':
        if (payload.stickerId) {
          editor.commands.updateSupplementStickerStyle(
            String(payload.stickerId),
            payload.style as Partial<StickerStyleConfig>
          );
        }
        break;
      case 'insertImage':
        if (payload.src) {
          editor
            .chain()
            .focus()
            .insertResizableImage({
              src: String(payload.src),
              width: Number(payload.width) || 200,
              wrapMode: payload.wrapMode === 'wrap' ? 'wrap' : 'block',
              floatSide: 'left'
            })
            .run();
        }
        break;
      case 'insertVoiceNote':
        if (payload.audioId && payload.fileName) {
          editor
            .chain()
            .focus()
            .insertVoiceNote({
              audioId: String(payload.audioId),
              fileName: String(payload.fileName),
              durationSec: Number(payload.durationSec) || 1
            })
            .run();
        }
        break;
      case 'undo':
        editor.chain().focus().undo().run();
        break;
      case 'redo':
        editor.chain().focus().redo().run();
        break;
      default:
        break;
    }

    requestAnimationFrame(() => {
      overlayManager.refresh();
      emitSelectionState(editor);
    });
  },

  prepareForExport(staticMode: boolean): number {
    isExportMode = staticMode;
    document.body.classList.toggle('export-mode', staticMode);
    overlayManager.setExportMode(staticMode);
    if (staticMode) {
      (document.activeElement as HTMLElement | null)?.blur();
    }
    renderReadHeader();
    updatePaperScale();
    return paperSheet.scrollHeight;
  },

  getSnapshot(): string {
    const snap = computeSnapshot(editor);
    const titleInput = document.getElementById('paper-title-input') as HTMLTextAreaElement | null;
    return JSON.stringify({
      ...snap,
      headerTitle: titleInput ? titleInput.value : null
    });
  }
};

applyPaperConfig('white', 420, false);
requestAnimationFrame(() => {
  window.AndroidBridge?.onEditorReady();
});

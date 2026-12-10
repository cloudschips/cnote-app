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
  type StickerStyleConfig
} from './types';

const paperScaler = document.getElementById('paper-scaler') as HTMLDivElement;
const paperSheet = document.getElementById('paper-sheet') as HTMLDivElement;
const editorMount = document.getElementById('editor-mount') as HTMLDivElement;
const overlayLayer = document.getElementById('overlay-layer') as HTMLDivElement;

let paperLogicalWidth = 420;
let currentPaperStyle: PaperStyleId = 'white';
let currentPaperInk = PAPER_STYLE_CONFIG.white.ink;
let currentScale = 1;
let isExportMode = false;
let contentNotifyTimer: number | null = null;
let suppressContentEmit = false;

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
}

/**
 * Switches paper style & width. When preserveExistingInk=true, existing text
 * that had no explicit color mark keeps its previous ink color so edited content
 * is unaffected, while subsequent text uses the new paper's harmonious ink color.
 */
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

  updatePaperScale();
  overlayManager.refresh();
}

window.CnoteEditor = {
  setDocument(contentJson: string) {
    suppressContentEmit = true;
    try {
      const parsed = contentJson ? JSON.parse(contentJson) : null;
      if (parsed && parsed.type === 'doc') {
        editor.commands.setContent(parsed, false);
      } else {
        editor.commands.setContent({ type: 'doc', content: [{ type: 'paragraph' }] }, false);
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
      const theme = JSON.parse(themeJson) as PaperThemePayload;
      applyCanvasTheme(theme);
    } catch {
      // ignore invalid theme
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

  registerFonts(fontsJson: string) {
    try {
      const fonts = JSON.parse(fontsJson) as FontRegistrationPayload[];
      registerDynamicFonts(fonts);
    } catch {
      // ignore invalid fonts
    }
  },

  setReadOnly(readOnly: boolean) {
    editor.setEditable(!readOnly);
    overlayManager.setReadOnly(readOnly);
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
      case 'exitSticker':
        editor.commands.exitSupplementSticker();
        break;
      case 'insertImage':
        if (payload.src) {
          editor.chain().focus().insertResizableImage({
            src: String(payload.src),
            width: Number(payload.width) || 220,
            wrapMode: payload.wrapMode || 'block'
          }).run();
        }
        break;
      case 'insertVoiceNote':
        if (payload.audioId && payload.fileName) {
          editor.chain().focus().insertVoiceNote({
            audioId: String(payload.audioId),
            fileName: String(payload.fileName),
            durationSec: Number(payload.durationSec) || 1
          }).run();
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
    updatePaperScale();
    return paperSheet.scrollHeight;
  },

  getSnapshot(): string {
    return JSON.stringify(computeSnapshot(editor));
  }
};

applyPaperConfig('white', 420, false);
requestAnimationFrame(() => {
  window.AndroidBridge?.onEditorReady();
});

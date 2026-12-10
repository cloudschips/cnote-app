import { Mark, mergeAttributes } from '@tiptap/core';
import { Plugin, PluginKey, TextSelection } from '@tiptap/pm/state';
import type { Mark as PMMark, Node as PMNode } from '@tiptap/pm/model';
import type { EditorView } from '@tiptap/pm/view';
import {
  STICKER_DEFAULTS,
  type StickerAttrs,
  type StickerPresetId,
  type StickerStyleConfig
} from '../types';

const ZWS = '\u200B';

declare module '@tiptap/core' {
  interface Commands<ReturnType> {
    supplementSticker: {
      insertSupplementSticker: (config?: Partial<StickerStyleConfig>) => ReturnType;
      updateSupplementStickerStyle: (
        stickerId: string,
        style: Partial<StickerStyleConfig>
      ) => ReturnType;
      deleteSupplementSticker: (stickerId: string) => ReturnType;
      exitSupplementSticker: () => ReturnType;
    };
  }
}

export interface StickerRange {
  from: number;
  to: number;
  mark: PMMark;
  attrs: StickerAttrs;
}

function generateStickerId(): string {
  return `stk_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 7)}`;
}

function buildStickerInlineStyle(attrs: StickerAttrs): string {
  const parts: string[] = [];
  if (attrs.fontFamily) {
    parts.push(`font-family: '${attrs.fontFamily}', 'CnoteHei', sans-serif`);
  }
  if (attrs.fontWeight) {
    parts.push(`font-weight: ${attrs.fontWeight}`);
  }
  parts.push(`font-style: ${attrs.italic ? 'italic' : 'normal'}`);
  if (attrs.fontSize) {
    parts.push(`font-size: ${attrs.fontSize}px`);
  }
  if (attrs.textColor) {
    parts.push(`color: ${attrs.textColor}`);
  }
  return parts.join('; ');
}

export function findStickerRangeById(doc: PMNode, stickerId: string): StickerRange | null {
  let from = -1;
  let to = -1;
  let foundMark: PMMark | null = null;

  doc.descendants((node, pos) => {
    if (!node.isText) return true;
    const mark = node.marks.find(
      (m) => m.type.name === 'supplementSticker' && m.attrs.stickerId === stickerId
    );
    if (mark) {
      if (from < 0) from = pos;
      to = pos + node.nodeSize;
      foundMark = mark;
    }
    return true;
  });

  if (from < 0 || !foundMark) return null;
  return {
    from,
    to,
    mark: foundMark,
    attrs: (foundMark as PMMark).attrs as StickerAttrs
  };
}

/**
 * Finds the supplementSticker mark at the current selection (strictly active for editing).
 */
export function findActiveStickerAtSelection(view: EditorView): StickerRange | null {
  const { state } = view;
  const { selection, storedMarks, doc } = state;
  const { $from } = selection;

  // 1. Check storedMarks first (explicitly set when entering/typing inside sticker)
  const storedSticker = storedMarks?.find((m) => m.type.name === 'supplementSticker');
  if (storedSticker?.attrs.stickerId) {
    return findStickerRangeById(doc, String(storedSticker.attrs.stickerId));
  }

  // 2. Check marks on character before or after caret
  const marksAtCaret = $from.marks();
  const caretSticker = marksAtCaret.find((m) => m.type.name === 'supplementSticker');
  if (caretSticker?.attrs.stickerId) {
    // If storedMarks was explicitly cleared (e.g. user exited sticker or cursor came from outside), respect it
    if (storedMarks && storedMarks.length === 0) {
      return null;
    }
    return findStickerRangeById(doc, String(caretSticker.attrs.stickerId));
  }

  // 3. Check character immediately after caret (e.g. tapped at start of sticker)
  const afterNode = $from.nodeAfter;
  if (afterNode?.isText) {
    const afterMark = afterNode.marks.find((m) => m.type.name === 'supplementSticker');
    if (afterMark?.attrs.stickerId && storedMarks === null) {
      return findStickerRangeById(doc, String(afterMark.attrs.stickerId));
    }
  }

  return null;
}

/**
 * Finds a sticker mark immediately before the caret even when storedMarks is cleared
 * (used when user backspaces from outside right into a sticker).
 */
function findStickerImmediatelyBeforeCaret(view: EditorView): StickerRange | null {
  const { $from } = view.state.selection;
  const before = $from.nodeBefore;
  if (!before?.isText) return null;
  const mark = before.marks.find((m) => m.type.name === 'supplementSticker');
  if (!mark?.attrs.stickerId) return null;
  return findStickerRangeById(view.state.doc, String(mark.attrs.stickerId));
}

function exitSticker(view: EditorView): boolean {
  const active = findActiveStickerAtSelection(view);
  if (!active) return false;

  const { state } = view;
  const tr = state.tr;
  const textInside = state.doc.textBetween(active.from, active.to).replace(/\u200B/g, '');

  // If user didn't type anything inside the sticker and pressed Enter, cleanly clean up empty ZWS
  if (textInside.length === 0) {
    tr.delete(active.from, active.to);
    const pos = Math.min(active.from, tr.doc.content.size);
    tr.setSelection(TextSelection.create(tr.doc, pos));
    tr.setStoredMarks([]);
    view.dispatch(tr.scrollIntoView());
    return true;
  }

  let afterPos = active.to;
  if (afterPos < tr.doc.content.size) {
    const nextChar = tr.doc.textBetween(afterPos, Math.min(afterPos + 1, tr.doc.content.size));
    if (nextChar === ' ') {
      afterPos += 1;
    } else {
      tr.insert(afterPos, state.schema.text(' ', []));
      afterPos += 1;
    }
  } else {
    tr.insert(afterPos, state.schema.text(' ', []));
    afterPos += 1;
  }

  tr.setSelection(TextSelection.create(tr.doc, Math.min(afterPos, tr.doc.content.size)));
  tr.setStoredMarks([]);
  view.dispatch(tr.scrollIntoView());
  return true;
}

function unwrapStickerRange(view: EditorView, range: StickerRange, cursorAtEnd: boolean): boolean {
  const { state } = view;
  const tr = state.tr;
  const rawText = state.doc.textBetween(range.from, range.to);
  const cleanText = rawText.replace(/\u200B/g, '');

  if (cleanText.length > 0) {
    tr.replaceWith(range.from, range.to, state.schema.text(cleanText, []));
    const targetPos = cursorAtEnd ? range.from + cleanText.length : range.from;
    tr.setSelection(TextSelection.create(tr.doc, Math.min(targetPos, tr.doc.content.size)));
  } else {
    tr.delete(range.from, range.to);
    tr.setSelection(TextSelection.create(tr.doc, Math.min(range.from, tr.doc.content.size)));
  }
  tr.setStoredMarks([]);
  view.dispatch(tr.scrollIntoView());
  return true;
}

// Tracks whether the user was actively editing inside a sticker on the previous selection,
// so backspacing from OUTSIDE into a sticker unwraps it while backspacing INSIDE deletes chars normally.
let lastFocusedStickerId: string | null = null;

function handleStickerBackspace(view: EditorView): boolean {
  const { state } = view;
  const { selection } = state;
  if (!selection.empty) return false;

  const pos = selection.from;

  // Case 1: Caret is at the very START of a sticker -> unwrap keeping text
  const active = findActiveStickerAtSelection(view);
  if (active && pos === active.from) {
    return unwrapStickerRange(view, active, false);
  }

  // Case 2: Caret is immediately AFTER a sticker (pos === range.to)
  const beforeRange = findStickerImmediatelyBeforeCaret(view);
  if (beforeRange && pos === beforeRange.to) {
    const isActivelyEditingThisSticker = lastFocusedStickerId === beforeRange.attrs.stickerId;
    if (!isActivelyEditingThisSticker) {
      // User backspaced from outside text right into the sticker -> strip sticker style, keep plain text!
      return unwrapStickerRange(view, beforeRange, true);
    }

    // User is actively typing inside the sticker and backspaced the last visible char:
    // if only 1 char (or ZWS) remains, cleanly remove the empty sticker
    const textInside = state.doc.textBetween(beforeRange.from, beforeRange.to).replace(/\u200B/g, '');
    if (textInside.length <= 1) {
      const tr = state.tr.delete(beforeRange.from, beforeRange.to);
      tr.setSelection(TextSelection.create(tr.doc, Math.min(beforeRange.from, tr.doc.content.size)));
      tr.setStoredMarks([]);
      view.dispatch(tr.scrollIntoView());
      return true;
    }
  }

  return false;
}

/**
 * Implemented as a TipTap Mark (not an inline Node) so Android Chromium IME
 * (Gboard / Sogou / Baidu / MIUI / HarmonyOS Pinyin) composes text smoothly
 * inside animated bordered stickers without cursor ejection or dropped keystrokes!
 */
export const SupplementSticker = Mark.create({
  name: 'supplementSticker',
  inclusive: true,
  spanning: true,

  addAttributes() {
    return {
      stickerId: {
        default: null,
        parseHTML: (el) => el.getAttribute('data-sticker-id') || generateStickerId(),
        renderHTML: (attrs) => ({ 'data-sticker-id': attrs.stickerId || generateStickerId() })
      },
      preset: {
        default: 'river',
        parseHTML: (el) => (el.getAttribute('data-preset') as StickerPresetId) || 'river',
        renderHTML: (attrs) => ({ 'data-preset': attrs.preset || 'river' })
      },
      fontFamily: {
        default: 'CnoteKai',
        parseHTML: (el) => el.getAttribute('data-font-family') || 'CnoteKai',
        renderHTML: (attrs) => ({ 'data-font-family': attrs.fontFamily || 'CnoteKai' })
      },
      fontWeight: {
        default: '400',
        parseHTML: (el) => el.getAttribute('data-font-weight') || '400',
        renderHTML: (attrs) => ({ 'data-font-weight': attrs.fontWeight || '400' })
      },
      italic: {
        default: false,
        parseHTML: (el) => el.getAttribute('data-italic') === 'true',
        renderHTML: (attrs) => ({ 'data-italic': attrs.italic ? 'true' : 'false' })
      },
      fontSize: {
        default: 14,
        parseHTML: (el) => {
          const val = parseFloat(el.getAttribute('data-font-size') || '14');
          return Number.isFinite(val) ? val : 14;
        },
        renderHTML: (attrs) => ({ 'data-font-size': String(attrs.fontSize || 14) })
      },
      textColor: {
        default: '#0C4A6E',
        parseHTML: (el) => el.getAttribute('data-text-color') || '#0C4A6E',
        renderHTML: (attrs) => ({ 'data-text-color': attrs.textColor || '#0C4A6E' })
      }
    };
  },

  parseHTML() {
    return [{ tag: 'span[data-cnote-sticker="true"]' }];
  },

  renderHTML({ HTMLAttributes, mark }) {
    const attrs = mark.attrs as StickerAttrs;
    const preset = attrs.preset || 'river';
    return [
      'span',
      mergeAttributes(HTMLAttributes, {
        'data-cnote-sticker': 'true',
        class: `cnote-sticker cnote-sticker--${preset}`,
        style: buildStickerInlineStyle(attrs)
      }),
      0
    ];
  },

  addCommands() {
    return {
      insertSupplementSticker:
        (config) =>
        ({ state, dispatch, view }) => {
          const preset: StickerPresetId = config?.preset || 'river';
          const defaults = STICKER_DEFAULTS[preset];
          const stickerId = generateStickerId();
          const attrs: StickerAttrs = {
            stickerId,
            preset,
            fontFamily: config?.fontFamily ?? defaults.fontFamily,
            fontWeight: config?.fontWeight ?? defaults.fontWeight,
            italic: config?.italic ?? defaults.italic,
            fontSize: config?.fontSize ?? defaults.fontSize,
            textColor: config?.textColor ?? defaults.textColor
          };

          const markType = state.schema.marks.supplementSticker;
          const stickerMark = markType.create(attrs);

          // If currently inside an existing sticker, jump after it first so stickers never nest
          let insertPos = state.selection.from;
          let deleteTo = state.selection.to;
          const currentActive = findActiveStickerAtSelection(view);
          if (currentActive) {
            insertPos = currentActive.to;
            deleteTo = currentActive.to;
          }

          if (!dispatch) return true;

          const tr = state.tr;
          if (deleteTo > insertPos) {
            tr.delete(insertPos, deleteTo);
          }

          const pos = tr.mapping.map(insertPos);
          const prevChar = pos > 1 ? tr.doc.textBetween(pos - 1, pos) : '';
          const nextChar = pos < tr.doc.content.size ? tr.doc.textBetween(pos, pos + 1) : '';

          const needLead = prevChar !== ' ';
          const needTrail = nextChar !== ' ';

          let cursorPos = pos;
          if (needLead) {
            tr.insert(cursorPos, state.schema.text(' ', []));
            cursorPos += 1;
          }

          // Insert a ZWS anchor with the sticker mark so Android IME renders & focuses immediately inside
          tr.insert(cursorPos, state.schema.text(ZWS, [stickerMark]));
          const insidePos = cursorPos + 1;

          if (needTrail) {
            tr.insert(insidePos, state.schema.text(' ', []));
          }

          tr.setSelection(TextSelection.create(tr.doc, insidePos));
          tr.setStoredMarks([stickerMark]);
          lastFocusedStickerId = stickerId;

          dispatch(tr.scrollIntoView());
          view.focus();
          return true;
        },

      updateSupplementStickerStyle:
        (stickerId, style) =>
        ({ state, dispatch }) => {
          const range = findStickerRangeById(state.doc, stickerId);
          if (!range) return false;
          if (!dispatch) return true;

          const updated: StickerAttrs = {
            ...range.attrs,
            ...style,
            stickerId
          };

          const markType = state.schema.marks.supplementSticker;
          const newMark = markType.create(updated);
          const tr = state.tr;

          // Clear any conflicting inline text marks inside this sticker so all text adopts the sticker style
          tr.removeMark(range.from, range.to);
          tr.addMark(range.from, range.to, newMark);
          dispatch(tr);
          return true;
        },

      deleteSupplementSticker:
        (stickerId) =>
        ({ state, dispatch, view }) => {
          const range = findStickerRangeById(state.doc, stickerId);
          if (!range) return false;
          if (!dispatch) return true;

          let delFrom = range.from;
          let delTo = range.to;
          const beforeChar = delFrom > 1 ? state.doc.textBetween(delFrom - 1, delFrom) : '';
          const afterChar =
            delTo < state.doc.content.size ? state.doc.textBetween(delTo, delTo + 1) : '';
          if (beforeChar === ' ' && afterChar === ' ') {
            delTo += 1;
          }

          const tr = state.tr.delete(delFrom, delTo);
          tr.setSelection(TextSelection.create(tr.doc, Math.min(delFrom, tr.doc.content.size)));
          tr.setStoredMarks([]);
          lastFocusedStickerId = null;
          dispatch(tr.scrollIntoView());
          view.focus();
          return true;
        },

      exitSupplementSticker:
        () =>
        ({ view }) => {
          lastFocusedStickerId = null;
          return exitSticker(view);
        }
    };
  },

  addKeyboardShortcuts() {
    return {
      Enter: () => exitSticker(this.editor.view),
      'Shift-Enter': () => exitSticker(this.editor.view),
      Backspace: () => handleStickerBackspace(this.editor.view),
      ArrowRight: () => {
        const active = findActiveStickerAtSelection(this.editor.view);
        if (active && this.editor.state.selection.from === active.to) {
          return exitSticker(this.editor.view);
        }
        return false;
      }
    };
  },

  addProseMirrorPlugins() {
    return [
      new Plugin({
        key: new PluginKey('supplementStickerLifecycle'),

        appendTransaction(transactions, _oldState, newState) {
          // Strip helper ZWS once real characters exist inside a sticker
          const docChanged = transactions.some((t) => t.docChanged);
          if (!docChanged) return null;

          const tr = newState.tr;
          let modified = false;

          newState.doc.descendants((node, pos) => {
            if (!node.isText || !node.text) return true;
            const stickerMark = node.marks.find((m) => m.type.name === 'supplementSticker');
            if (!stickerMark) return true;
            if (node.text.includes(ZWS) && node.text.length > 1) {
              const cleaned = node.text.replace(/\u200B/g, '');
              const mappedFrom = tr.mapping.map(pos);
              const mappedTo = tr.mapping.map(pos + node.nodeSize);
              tr.replaceWith(mappedFrom, mappedTo, newState.schema.text(cleaned, node.marks));
              modified = true;
            }
            return true;
          });

          return modified ? tr : null;
        },

        view() {
          return {
            update(view) {
              const active = findActiveStickerAtSelection(view);
              if (active) {
                // Only consider actively editing if cursor is strictly inside or storedMarks has it
                const pos = view.state.selection.from;
                const hasStored = Boolean(
                  view.state.storedMarks?.some((m) => m.type.name === 'supplementSticker')
                );
                if (pos < active.to || hasStored) {
                  lastFocusedStickerId = active.attrs.stickerId;
                }
              } else {
                lastFocusedStickerId = null;
              }
            }
          };
        },

        props: {
          handleDOMEvents: {
            beforeinput(view, event) {
              const inputEvent = event as InputEvent;
              if (
                inputEvent.inputType === 'insertParagraph' ||
                inputEvent.inputType === 'insertLineBreak'
              ) {
                if (findActiveStickerAtSelection(view)) {
                  event.preventDefault();
                  return exitSticker(view);
                }
              }
              if (inputEvent.inputType === 'deleteContentBackward') {
                const { selection } = view.state;
                if (selection.empty) {
                  const active = findActiveStickerAtSelection(view);
                  const before = findStickerImmediatelyBeforeCaret(view);
                  const atStart = active && selection.from === active.from;
                  const hitsFromOutside =
                    before &&
                    selection.from === before.to &&
                    lastFocusedStickerId !== before.attrs.stickerId;
                  if (atStart || hitsFromOutside) {
                    event.preventDefault();
                    return handleStickerBackspace(view);
                  }
                }
              }
              return false;
            }
          }
        }
      })
    ];
  }
});

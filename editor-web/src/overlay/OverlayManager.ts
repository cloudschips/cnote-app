import type { Editor } from '@tiptap/core';
import type { ImageWrapMode, StickerAttrs } from '../types';
import type { ResizableImageAttrs } from '../extensions/ResizableImage';
import {
  findActiveStickerAtSelection,
  findStickerRangeById
} from '../extensions/SupplementSticker';

interface WrapOption {
  mode: ImageWrapMode;
  label: string;
}

const WRAP_OPTIONS: WrapOption[] = [
  { mode: 'inline', label: '嵌入' },
  { mode: 'block', label: '上下' },
  { mode: 'float-left', label: '左环绕' },
  { mode: 'float-right', label: '右环绕' },
  { mode: 'overlay', label: '悬浮' }
];

export class OverlayManager {
  private editor: Editor;
  private paperSheet: HTMLElement;
  private overlayLayer: HTMLElement;
  private getScale: () => number;
  private getPaperWidth: () => number;

  private activeStickerId: string | null = null;
  private activeImageId: string | null = null;

  private stickerGearBtn: HTMLButtonElement;
  private stickerDeleteBtn: HTMLButtonElement;

  private imageBox: HTMLDivElement;
  private imageToolbar: HTMLDivElement;
  private dropIndicator: HTMLDivElement;

  private isReadOnly = false;
  private isExportMode = false;

  constructor(
    editor: Editor,
    paperSheet: HTMLElement,
    overlayLayer: HTMLElement,
    getScale: () => number,
    getPaperWidth: () => number
  ) {
    this.editor = editor;
    this.paperSheet = paperSheet;
    this.overlayLayer = overlayLayer;
    this.getScale = getScale;
    this.getPaperWidth = getPaperWidth;

    this.stickerGearBtn = document.createElement('button');
    this.stickerGearBtn.type = 'button';
    this.stickerGearBtn.className = 'cnote-overlay-btn cnote-sticker-gear-btn';
    this.stickerGearBtn.innerHTML =
      '<svg viewBox="0 0 24 24" width="12" height="12" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09a1.65 1.65 0 0 0-1-1.51 1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09a1.65 1.65 0 0 0 1.51-1 1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33h.08a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82v.08a1.65 1.65 0 0 0 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/></svg>';

    this.stickerDeleteBtn = document.createElement('button');
    this.stickerDeleteBtn.type = 'button';
    this.stickerDeleteBtn.className = 'cnote-overlay-btn cnote-sticker-del-btn';
    this.stickerDeleteBtn.innerHTML =
      '<svg viewBox="0 0 24 24" width="12" height="12" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>';

    this.stickerGearBtn.addEventListener('pointerdown', (e) => {
      e.preventDefault();
      e.stopPropagation();
      if (!this.activeStickerId) return;
      const attrs = this.findStickerAttrs(this.activeStickerId);
      if (attrs) {
        window.AndroidBridge?.onRequestStickerSettings(
          this.activeStickerId,
          JSON.stringify(attrs)
        );
      }
    });

    this.stickerDeleteBtn.addEventListener('pointerdown', (e) => {
      e.preventDefault();
      e.stopPropagation();
      if (!this.activeStickerId) return;
      const id = this.activeStickerId;
      this.activeStickerId = null;
      this.editor.commands.deleteSupplementSticker(id);
      this.refresh();
    });

    this.imageBox = document.createElement('div');
    this.imageBox.className = 'cnote-img-selection-box';

    const dragSurface = document.createElement('div');
    dragSurface.className = 'cnote-img-drag-surface';
    this.imageBox.appendChild(dragSurface);
    this.bindImageDrag(dragSurface);

    (['nw', 'ne', 'sw', 'se'] as const).forEach((corner) => {
      const handle = document.createElement('div');
      handle.className = `cnote-img-handle cnote-img-handle--${corner}`;
      this.bindImageResize(handle, corner);
      this.imageBox.appendChild(handle);
    });

    this.imageToolbar = document.createElement('div');
    this.imageToolbar.className = 'cnote-img-toolbar';
    this.buildImageToolbar();

    this.dropIndicator = document.createElement('div');
    this.dropIndicator.className = 'cnote-drop-indicator';

    this.overlayLayer.append(
      this.stickerGearBtn,
      this.stickerDeleteBtn,
      this.imageBox,
      this.imageToolbar,
      this.dropIndicator
    );

    this.bindGlobalClicks();
    this.hideAll();
  }

  public setReadOnly(readOnly: boolean): void {
    this.isReadOnly = readOnly;
    if (readOnly) {
      this.activeStickerId = null;
      this.activeImageId = null;
      this.hideAll();
    }
  }

  public setExportMode(exportMode: boolean): void {
    this.isExportMode = exportMode;
    if (exportMode) {
      this.hideAll();
    } else {
      this.refresh();
    }
  }

  public refresh(): void {
    if (this.isReadOnly || this.isExportMode) {
      this.hideAll();
      return;
    }
    this.syncActiveStickerFromSelection();
    this.positionStickerOverlay();
    this.positionImageOverlay();
  }

  private hideAll(): void {
    this.stickerGearBtn.style.display = 'none';
    this.stickerDeleteBtn.style.display = 'none';
    this.imageBox.style.display = 'none';
    this.imageToolbar.style.display = 'none';
    this.dropIndicator.style.display = 'none';
  }

  private bindGlobalClicks(): void {
    this.paperSheet.addEventListener('pointerdown', (e) => {
      const target = e.target as HTMLElement | null;
      if (!target) return;

      // Tap inline voice speaker to play/pause
      const voiceEl = target.closest('span[data-cnote-voice="true"]') as HTMLElement | null;
      if (voiceEl) {
        e.preventDefault();
        e.stopPropagation();
        const audioId = voiceEl.getAttribute('data-audio-id') || '';
        const fileName = voiceEl.getAttribute('data-file-name') || '';
        if (audioId && fileName) {
          window.AndroidBridge?.onTogglePlayAudio(audioId, fileName);
        }
        return;
      }

      if (this.isReadOnly) return;

      if (target.closest('.cnote-overlay-btn, .cnote-img-selection-box, .cnote-img-toolbar')) {
        return;
      }

      const imgEl = target.closest('img[data-cnote-image="true"]') as HTMLElement | null;
      if (imgEl) {
        e.preventDefault();
        const imgId = imgEl.getAttribute('data-image-id');
        this.activeImageId = imgId;
        this.activeStickerId = null;
        this.refresh();
        return;
      }

      if (this.activeImageId) {
        this.activeImageId = null;
        this.refresh();
      }
    });
  }

  private syncActiveStickerFromSelection(): void {
    const active = findActiveStickerAtSelection(this.editor.view);
    this.activeStickerId = active?.attrs.stickerId || null;
  }

  private findStickerAttrs(stickerId: string): StickerAttrs | null {
    return findStickerRangeById(this.editor.state.doc, stickerId)?.attrs || null;
  }

  private findImageAttrs(imageId: string): ResizableImageAttrs | null {
    let result: ResizableImageAttrs | null = null;
    this.editor.state.doc.descendants((node) => {
      if (node.type.name === 'resizableImage' && node.attrs.imageId === imageId) {
        result = node.attrs as ResizableImageAttrs;
        return false;
      }
      return true;
    });
    return result;
  }

  private positionStickerOverlay(): void {
    if (!this.activeStickerId) {
      this.stickerGearBtn.style.display = 'none';
      this.stickerDeleteBtn.style.display = 'none';
      return;
    }

    const els = Array.from(
      this.paperSheet.querySelectorAll<HTMLElement>(
        `span[data-sticker-id="${CSS.escape(this.activeStickerId)}"]`
      )
    );

    if (els.length === 0) {
      this.stickerGearBtn.style.display = 'none';
      this.stickerDeleteBtn.style.display = 'none';
      return;
    }

    const scale = this.getScale();
    const paperWidth = this.getPaperWidth();
    const sheetRect = this.paperSheet.getBoundingClientRect();

    let minLeft = Infinity;
    let minTop = Infinity;
    let maxRight = -Infinity;

    els.forEach((el) => {
      const rects = el.getClientRects();
      const list = rects.length > 0 ? Array.from(rects) : [el.getBoundingClientRect()];
      list.forEach((r) => {
        if (r.width === 0 && r.height === 0) return;
        minLeft = Math.min(minLeft, r.left);
        minTop = Math.min(minTop, r.top);
        maxRight = Math.max(maxRight, r.right);
      });
    });

    if (!Number.isFinite(minLeft)) {
      const r = els[0].getBoundingClientRect();
      minLeft = r.left;
      minTop = r.top;
      maxRight = r.right;
    }

    const gearLeft = (minLeft - sheetRect.left) / scale - 9;
    const gearTop = (minTop - sheetRect.top) / scale - 11;

    const delLeft = (maxRight - sheetRect.left) / scale - 10;
    const delTop = (minTop - sheetRect.top) / scale - 11;

    this.stickerGearBtn.style.display = 'flex';
    this.stickerGearBtn.style.left = `${Math.max(2, gearLeft)}px`;
    this.stickerGearBtn.style.top = `${Math.max(2, gearTop)}px`;

    this.stickerDeleteBtn.style.display = 'flex';
    this.stickerDeleteBtn.style.left = `${Math.min(paperWidth - 24, delLeft)}px`;
    this.stickerDeleteBtn.style.top = `${Math.max(2, delTop)}px`;
  }

  private positionImageOverlay(): void {
    if (!this.activeImageId) {
      this.imageBox.style.display = 'none';
      this.imageToolbar.style.display = 'none';
      return;
    }

    const imgEl = this.paperSheet.querySelector(
      `img[data-image-id="${CSS.escape(this.activeImageId)}"]`
    ) as HTMLElement | null;
    const attrs = this.findImageAttrs(this.activeImageId);

    if (!imgEl || !attrs) {
      this.imageBox.style.display = 'none';
      this.imageToolbar.style.display = 'none';
      return;
    }

    const scale = this.getScale();
    const paperWidth = this.getPaperWidth();
    const sheetRect = this.paperSheet.getBoundingClientRect();
    const imgRect = imgEl.getBoundingClientRect();

    const left = (imgRect.left - sheetRect.left) / scale;
    const top = (imgRect.top - sheetRect.top) / scale;
    const width = imgRect.width / scale;
    const height = imgRect.height / scale;

    this.imageBox.style.display = 'block';
    this.imageBox.style.left = `${left}px`;
    this.imageBox.style.top = `${top}px`;
    this.imageBox.style.width = `${width}px`;
    this.imageBox.style.height = `${height}px`;

    this.imageToolbar.style.display = 'flex';
    const tbTop = top > 44 ? top - 38 : top + height + 8;
    this.imageToolbar.style.top = `${Math.max(4, tbTop)}px`;
    this.imageToolbar.style.left = `${Math.max(8, Math.min(paperWidth - 296, left + width / 2 - 144))}px`;

    const buttons = this.imageToolbar.querySelectorAll<HTMLButtonElement>('button[data-mode]');
    buttons.forEach((btn) => {
      btn.classList.toggle('is-active', btn.dataset.mode === attrs.wrapMode);
    });
  }

  private buildImageToolbar(): void {
    WRAP_OPTIONS.forEach((opt) => {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'cnote-img-tb-btn';
      btn.dataset.mode = opt.mode;
      btn.textContent = opt.label;
      btn.addEventListener('pointerdown', (e) => {
        e.preventDefault();
        e.stopPropagation();
        if (!this.activeImageId) return;
        const patch: Partial<ResizableImageAttrs> = { wrapMode: opt.mode };
        if (opt.mode === 'overlay') {
          const imgEl = this.paperSheet.querySelector(
            `img[data-image-id="${CSS.escape(this.activeImageId)}"]`
          ) as HTMLElement | null;
          if (imgEl) {
            const scale = this.getScale();
            const sheetRect = this.paperSheet.getBoundingClientRect();
            const imgRect = imgEl.getBoundingClientRect();
            patch.posX = Math.max(8, Math.round((imgRect.left - sheetRect.left) / scale));
            patch.posY = Math.max(8, Math.round((imgRect.top - sheetRect.top) / scale));
          }
        }
        this.editor.commands.updateResizableImage(this.activeImageId, patch);
        requestAnimationFrame(() => this.refresh());
      });
      this.imageToolbar.appendChild(btn);
    });

    const delBtn = document.createElement('button');
    delBtn.type = 'button';
    delBtn.className = 'cnote-img-tb-btn cnote-img-tb-btn--danger';
    delBtn.textContent = '删除';
    delBtn.addEventListener('pointerdown', (e) => {
      e.preventDefault();
      e.stopPropagation();
      if (!this.activeImageId) return;
      const id = this.activeImageId;
      this.activeImageId = null;
      this.editor.commands.deleteResizableImage(id);
      this.refresh();
    });
    this.imageToolbar.appendChild(delBtn);
  }

  private bindImageResize(handle: HTMLElement, corner: 'nw' | 'ne' | 'sw' | 'se'): void {
    handle.addEventListener('pointerdown', (startEvent) => {
      startEvent.preventDefault();
      startEvent.stopPropagation();
      if (!this.activeImageId) return;
      const attrs = this.findImageAttrs(this.activeImageId);
      if (!attrs) return;

      const imageId = this.activeImageId;
      const startX = startEvent.clientX;
      const initialWidth = attrs.width || 220;
      const dir = corner === 'nw' || corner === 'sw' ? -1 : 1;
      const scale = this.getScale();
      const maxWidth = this.getPaperWidth() - 56;

      handle.setPointerCapture(startEvent.pointerId);

      const onMove = (moveEvent: PointerEvent) => {
        const dx = ((moveEvent.clientX - startX) / scale) * dir;
        const nextWidth = Math.max(56, Math.min(maxWidth, Math.round(initialWidth + dx)));
        const imgEl = this.paperSheet.querySelector(
          `img[data-image-id="${CSS.escape(imageId)}"]`
        ) as HTMLElement | null;
        if (imgEl) {
          imgEl.style.width = `${nextWidth}px`;
          this.positionImageOverlay();
        }
      };

      const onUp = (upEvent: PointerEvent) => {
        handle.removeEventListener('pointermove', onMove);
        handle.removeEventListener('pointerup', onUp);
        handle.removeEventListener('pointercancel', onUp);
        const dx = ((upEvent.clientX - startX) / scale) * dir;
        const nextWidth = Math.max(56, Math.min(maxWidth, Math.round(initialWidth + dx)));
        this.editor.commands.updateResizableImage(imageId, { width: nextWidth });
        requestAnimationFrame(() => this.refresh());
      };

      handle.addEventListener('pointermove', onMove);
      handle.addEventListener('pointerup', onUp);
      handle.addEventListener('pointercancel', onUp);
    });
  }

  private bindImageDrag(surface: HTMLElement): void {
    surface.addEventListener('pointerdown', (startEvent) => {
      startEvent.preventDefault();
      startEvent.stopPropagation();
      if (!this.activeImageId) return;
      const attrs = this.findImageAttrs(this.activeImageId);
      if (!attrs) return;

      const imageId = this.activeImageId;
      const scale = this.getScale();
      const paperWidth = this.getPaperWidth();
      const startX = startEvent.clientX;
      const startY = startEvent.clientY;
      const initPosX = attrs.posX || 40;
      const initPosY = attrs.posY || 40;
      let latestTargetPos: number | null = null;
      let moved = false;

      surface.setPointerCapture(startEvent.pointerId);

      const onMove = (moveEvent: PointerEvent) => {
        const dxPx = (moveEvent.clientX - startX) / scale;
        const dyPx = (moveEvent.clientY - startY) / scale;
        if (Math.abs(dxPx) > 4 || Math.abs(dyPx) > 4) moved = true;
        if (!moved) return;

        if (attrs.wrapMode === 'overlay') {
          const nextX = Math.max(8, Math.min(paperWidth - attrs.width - 8, Math.round(initPosX + dxPx)));
          const nextY = Math.max(8, Math.round(initPosY + dyPx));
          const imgEl = this.paperSheet.querySelector(
            `img[data-image-id="${CSS.escape(imageId)}"]`
          ) as HTMLElement | null;
          if (imgEl) {
            imgEl.style.left = `${nextX}px`;
            imgEl.style.top = `${nextY}px`;
            this.positionImageOverlay();
          }
        } else {
          const posInfo = this.editor.view.posAtCoords({
            left: moveEvent.clientX,
            top: moveEvent.clientY
          });
          if (posInfo) {
            latestTargetPos = posInfo.pos;
            const coords = this.editor.view.coordsAtPos(posInfo.pos);
            const sheetRect = this.paperSheet.getBoundingClientRect();
            this.dropIndicator.style.display = 'block';
            this.dropIndicator.style.left = `${(coords.left - sheetRect.left) / scale}px`;
            this.dropIndicator.style.top = `${(coords.top - sheetRect.top) / scale}px`;
            this.dropIndicator.style.height = `${Math.max(18, (coords.bottom - coords.top) / scale)}px`;
          }
        }
      };

      const onUp = (upEvent: PointerEvent) => {
        surface.removeEventListener('pointermove', onMove);
        surface.removeEventListener('pointerup', onUp);
        surface.removeEventListener('pointercancel', onUp);
        this.dropIndicator.style.display = 'none';
        if (!moved) return;

        if (attrs.wrapMode === 'overlay') {
          const dxPx = (upEvent.clientX - startX) / scale;
          const dyPx = (upEvent.clientY - startY) / scale;
          const nextX = Math.max(8, Math.min(paperWidth - attrs.width - 8, Math.round(initPosX + dxPx)));
          const nextY = Math.max(8, Math.round(initPosY + dyPx));
          this.editor.commands.updateResizableImage(imageId, { posX: nextX, posY: nextY });
        } else if (latestTargetPos !== null) {
          this.editor.commands.moveResizableImageToPos(imageId, latestTargetPos);
        }
        requestAnimationFrame(() => this.refresh());
      };

      surface.addEventListener('pointermove', onMove);
      surface.addEventListener('pointerup', onUp);
      surface.addEventListener('pointercancel', onUp);
    });
  }
}

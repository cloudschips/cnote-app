import { Node, mergeAttributes } from '@tiptap/core';
import type { ImageFloatSide, ImageWrapMode } from '../types';

export interface ResizableImageAttrs {
  imageId: string;
  src: string;
  width: number;
  wrapMode: ImageWrapMode;
  floatSide: ImageFloatSide;
}

declare module '@tiptap/core' {
  interface Commands<ReturnType> {
    resizableImage: {
      insertResizableImage: (attrs: Partial<ResizableImageAttrs> & { src: string }) => ReturnType;
      updateResizableImage: (
        imageId: string,
        patch: Partial<ResizableImageAttrs>
      ) => ReturnType;
      deleteResizableImage: (imageId: string) => ReturnType;
      moveResizableImageToPos: (
        imageId: string,
        targetPos: number,
        floatSide?: ImageFloatSide
      ) => ReturnType;
    };
  }
}

function generateImageId(): string {
  return `img_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 7)}`;
}

function normalizeWrapMode(raw: string | null | undefined): {
  wrapMode: ImageWrapMode;
  floatSide: ImageFloatSide;
} {
  if (raw === 'float-right') return { wrapMode: 'wrap', floatSide: 'right' };
  if (raw === 'float-left' || raw === 'wrap' || raw === 'inline') {
    return { wrapMode: 'wrap', floatSide: 'left' };
  }
  return { wrapMode: 'block', floatSide: 'left' };
}

export const ResizableImage = Node.create({
  name: 'resizableImage',
  group: 'inline',
  inline: true,
  atom: true,
  selectable: true,
  draggable: false,

  addAttributes() {
    return {
      imageId: {
        default: null,
        parseHTML: (el) => el.getAttribute('data-image-id') || generateImageId(),
        renderHTML: (attrs) => ({ 'data-image-id': attrs.imageId || generateImageId() })
      },
      src: {
        default: '',
        parseHTML: (el) => el.getAttribute('src') || '',
        renderHTML: (attrs) => ({ src: attrs.src })
      },
      width: {
        default: 200,
        parseHTML: (el) => {
          const val = parseFloat(el.getAttribute('data-width') || '200');
          return Number.isFinite(val) ? val : 200;
        },
        renderHTML: (attrs) => ({ 'data-width': String(attrs.width || 200) })
      },
      wrapMode: {
        default: 'block',
        parseHTML: (el) => normalizeWrapMode(el.getAttribute('data-wrap-mode')).wrapMode,
        renderHTML: (attrs) => ({ 'data-wrap-mode': attrs.wrapMode || 'block' })
      },
      floatSide: {
        default: 'left',
        parseHTML: (el) => {
          const side = el.getAttribute('data-float-side');
          if (side === 'right' || side === 'left') return side;
          return normalizeWrapMode(el.getAttribute('data-wrap-mode')).floatSide;
        },
        renderHTML: (attrs) => ({ 'data-float-side': attrs.floatSide || 'left' })
      }
    };
  },

  parseHTML() {
    return [{ tag: 'img[data-cnote-image="true"]' }, { tag: 'img[src]' }];
  },

  renderHTML({ HTMLAttributes, node }) {
    const attrs = node.attrs as ResizableImageAttrs;
    const width = Math.max(56, Math.min(420, Math.round(attrs.width || 200)));
    const mode = attrs.wrapMode === 'wrap' ? 'wrap' : 'block';
    const side = attrs.floatSide === 'right' ? 'right' : 'left';
    const cssClass =
      mode === 'wrap'
        ? side === 'right'
          ? 'cnote-img cnote-img--float-right'
          : 'cnote-img cnote-img--float-left'
        : 'cnote-img cnote-img--block';

    return [
      'img',
      mergeAttributes(HTMLAttributes, {
        'data-cnote-image': 'true',
        class: cssClass,
        style: `width: ${width}px;`,
        draggable: 'false'
      })
    ];
  },

  addCommands() {
    return {
      insertResizableImage:
        (attrs) =>
        ({ commands }) => {
          const payload: ResizableImageAttrs = {
            imageId: attrs.imageId || generateImageId(),
            src: attrs.src,
            width: attrs.width ?? 200,
            wrapMode: attrs.wrapMode ?? 'block',
            floatSide: attrs.floatSide ?? 'left'
          };
          return commands.insertContent({
            type: this.name,
            attrs: payload
          });
        },

      updateResizableImage:
        (imageId, patch) =>
        ({ state, dispatch }) => {
          let foundPos = -1;
          let currentAttrs: ResizableImageAttrs | null = null;
          state.doc.descendants((node, pos) => {
            if (node.type.name === 'resizableImage' && node.attrs.imageId === imageId) {
              foundPos = pos;
              currentAttrs = node.attrs as ResizableImageAttrs;
              return false;
            }
            return true;
          });
          if (foundPos < 0 || !currentAttrs) return false;
          if (!dispatch) return true;

          const next: ResizableImageAttrs = {
            ...(currentAttrs as ResizableImageAttrs),
            ...patch,
            imageId
          };
          dispatch(state.tr.setNodeMarkup(foundPos, undefined, next));
          return true;
        },

      deleteResizableImage:
        (imageId) =>
        ({ state, dispatch }) => {
          let foundPos = -1;
          let foundSize = 0;
          state.doc.descendants((node, pos) => {
            if (node.type.name === 'resizableImage' && node.attrs.imageId === imageId) {
              foundPos = pos;
              foundSize = node.nodeSize;
              return false;
            }
            return true;
          });
          if (foundPos < 0) return false;
          if (!dispatch) return true;

          dispatch(state.tr.delete(foundPos, foundPos + foundSize));
          return true;
        },

      moveResizableImageToPos:
        (imageId, targetPos, floatSide) =>
        ({ state, dispatch }) => {
          let foundPos = -1;
          let foundNode: any = null;
          state.doc.descendants((node, pos) => {
            if (node.type.name === 'resizableImage' && node.attrs.imageId === imageId) {
              foundPos = pos;
              foundNode = node;
              return false;
            }
            return true;
          });
          if (foundPos < 0 || !foundNode) return false;

          const currentAttrs = foundNode.attrs as ResizableImageAttrs;
          const nextSide = floatSide ?? currentAttrs.floatSide;
          const samePos = targetPos >= foundPos && targetPos <= foundPos + foundNode.nodeSize;
          if (samePos && nextSide === currentAttrs.floatSide) return false;
          if (!dispatch) return true;

          const nextAttrs: ResizableImageAttrs = { ...currentAttrs, floatSide: nextSide };
          const updatedNode = foundNode.type.create(nextAttrs);

          const tr = state.tr;
          if (samePos) {
            tr.setNodeMarkup(foundPos, undefined, nextAttrs);
          } else {
            tr.delete(foundPos, foundPos + foundNode.nodeSize);
            const mappedTarget = tr.mapping.map(targetPos);
            tr.insert(mappedTarget, updatedNode);
          }
          dispatch(tr);
          return true;
        }
    };
  }
});

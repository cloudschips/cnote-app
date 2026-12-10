import { Node, mergeAttributes } from '@tiptap/core';
import type { ImageWrapMode } from '../types';

export interface ResizableImageAttrs {
  imageId: string;
  src: string;
  width: number;
  wrapMode: ImageWrapMode;
  posX: number;
  posY: number;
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
      moveResizableImageToPos: (imageId: string, targetPos: number) => ReturnType;
    };
  }
}

function generateImageId(): string {
  return `img_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 7)}`;
}

function buildImageStyle(attrs: ResizableImageAttrs): string {
  const width = Math.max(56, Math.min(364, Math.round(attrs.width || 220)));
  if (attrs.wrapMode === 'overlay') {
    const x = Math.max(8, Math.min(420 - width - 8, Math.round(attrs.posX || 40)));
    const y = Math.max(8, Math.round(attrs.posY || 40));
    return `width: ${width}px; left: ${x}px; top: ${y}px;`;
  }
  return `width: ${width}px;`;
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
        default: 220,
        parseHTML: (el) => {
          const val = parseFloat(el.getAttribute('data-width') || '220');
          return Number.isFinite(val) ? val : 220;
        },
        renderHTML: (attrs) => ({ 'data-width': String(attrs.width || 220) })
      },
      wrapMode: {
        default: 'block',
        parseHTML: (el) => (el.getAttribute('data-wrap-mode') as ImageWrapMode) || 'block',
        renderHTML: (attrs) => ({ 'data-wrap-mode': attrs.wrapMode || 'block' })
      },
      posX: {
        default: 40,
        parseHTML: (el) => parseFloat(el.getAttribute('data-pos-x') || '40') || 40,
        renderHTML: (attrs) => ({ 'data-pos-x': String(attrs.posX ?? 40) })
      },
      posY: {
        default: 40,
        parseHTML: (el) => parseFloat(el.getAttribute('data-pos-y') || '40') || 40,
        renderHTML: (attrs) => ({ 'data-pos-y': String(attrs.posY ?? 40) })
      }
    };
  },

  parseHTML() {
    return [{ tag: 'img[data-cnote-image="true"]' }, { tag: 'img[src]' }];
  },

  renderHTML({ HTMLAttributes, node }) {
    const attrs = node.attrs as ResizableImageAttrs;
    const mode = attrs.wrapMode || 'block';
    return [
      'img',
      mergeAttributes(HTMLAttributes, {
        'data-cnote-image': 'true',
        class: `cnote-img cnote-img--${mode}`,
        style: buildImageStyle(attrs),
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
            width: attrs.width ?? 220,
            wrapMode: attrs.wrapMode ?? 'block',
            posX: attrs.posX ?? 48,
            posY: attrs.posY ?? 60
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
        (imageId, targetPos) =>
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
          if (targetPos >= foundPos && targetPos <= foundPos + foundNode.nodeSize) {
            return false;
          }
          if (!dispatch) return true;

          const tr = state.tr;
          tr.delete(foundPos, foundPos + foundNode.nodeSize);
          const mappedTarget = tr.mapping.map(targetPos);
          tr.insert(mappedTarget, foundNode);
          dispatch(tr.scrollIntoView());
          return true;
        }
    };
  }
});

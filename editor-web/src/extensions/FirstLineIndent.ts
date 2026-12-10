import { Extension } from '@tiptap/core';

declare module '@tiptap/core' {
  interface Commands<ReturnType> {
    firstLineIndent: {
      setIndentChars: (chars: number) => ReturnType;
      toggleFirstLineIndent: () => ReturnType;
    };
  }
}

export const FirstLineIndent = Extension.create({
  name: 'firstLineIndent',

  addGlobalAttributes() {
    return [
      {
        types: ['paragraph'],
        attributes: {
          indentChars: {
            default: 0,
            parseHTML: (element) => {
              const attr = element.getAttribute('data-indent-chars');
              if (attr !== null) {
                const n = parseInt(attr, 10);
                if (n === 2 || n === 4) return n;
                return 0;
              }
              if (element.classList.contains('cnote-indent') || element.style.textIndent === '2em') {
                return 4;
              }
              if (element.style.textIndent === '1em') {
                return 2;
              }
              return 0;
            },
            renderHTML: (attributes) => {
              const chars = Number(attributes.indentChars) || 0;
              if (chars === 4) {
                return {
                  'data-indent-chars': '4',
                  class: 'cnote-indent-4',
                  style: 'text-indent: 2em;'
                };
              }
              if (chars === 2) {
                return {
                  'data-indent-chars': '2',
                  class: 'cnote-indent-2',
                  style: 'text-indent: 1em;'
                };
              }
              return {};
            }
          }
        }
      }
    ];
  },

  addCommands() {
    return {
      setIndentChars:
        (chars: number) =>
        ({ commands }) => {
          const normalized = chars === 4 ? 4 : chars === 2 ? 2 : 0;
          return commands.updateAttributes('paragraph', { indentChars: normalized });
        },

      toggleFirstLineIndent:
        () =>
        ({ editor, commands }) => {
          const current = Number(editor.getAttributes('paragraph').indentChars) || 0;
          return commands.updateAttributes('paragraph', {
            indentChars: current === 0 ? 4 : 0
          });
        }
    };
  }
});

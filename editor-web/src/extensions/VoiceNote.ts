import { Node, mergeAttributes } from '@tiptap/core';

export interface VoiceNoteAttrs {
  audioId: string;
  fileName: string;
  durationSec: number;
}

declare module '@tiptap/core' {
  interface Commands<ReturnType> {
    voiceNote: {
      insertVoiceNote: (attrs: VoiceNoteAttrs) => ReturnType;
    };
  }
}

function formatDuration(seconds: number): string {
  const s = Math.max(1, Math.round(seconds || 1));
  const m = Math.floor(s / 60);
  const rem = s % 60;
  return `${m}:${rem < 10 ? '0' : ''}${rem}`;
}

export const VoiceNote = Node.create({
  name: 'voiceNote',
  group: 'inline',
  inline: true,
  atom: true,
  selectable: true,

  addAttributes() {
    return {
      audioId: {
        default: '',
        parseHTML: (el) => el.getAttribute('data-audio-id') || '',
        renderHTML: (attrs) => ({ 'data-audio-id': attrs.audioId })
      },
      fileName: {
        default: '',
        parseHTML: (el) => el.getAttribute('data-file-name') || '',
        renderHTML: (attrs) => ({ 'data-file-name': attrs.fileName })
      },
      durationSec: {
        default: 1,
        parseHTML: (el) => parseInt(el.getAttribute('data-duration-sec') || '1', 10) || 1,
        renderHTML: (attrs) => ({ 'data-duration-sec': String(attrs.durationSec || 1) })
      }
    };
  },

  parseHTML() {
    return [{ tag: 'span[data-cnote-voice="true"]' }];
  },

  renderHTML({ HTMLAttributes, node }) {
    const attrs = node.attrs as VoiceNoteAttrs;
    return [
      'span',
      mergeAttributes(HTMLAttributes, {
        'data-cnote-voice': 'true',
        class: 'cnote-voice',
        contenteditable: 'false'
      }),
      ['span', { class: 'cnote-voice-icon' }, '🔊'],
      ['span', { class: 'cnote-voice-dur' }, formatDuration(attrs.durationSec)]
    ];
  },

  addCommands() {
    return {
      insertVoiceNote:
        (attrs) =>
        ({ commands }) =>
          commands.insertContent([
            { type: 'text', text: ' ' },
            { type: this.name, attrs },
            { type: 'text', text: ' ' }
          ])
    };
  }
});

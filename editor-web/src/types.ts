export type StickerPresetId =
  | 'river'
  | 'meadow'
  | 'forest'
  | 'sky'
  | 'fabric'
  | 'gray_code';

export type ImageWrapMode =
  | 'inline'
  | 'block'
  | 'float-left'
  | 'float-right'
  | 'overlay';

export type PaperStyleId = 'white' | 'yellow' | 'green' | 'leaves' | 'clouds';

export interface StickerStyleConfig {
  preset: StickerPresetId;
  fontFamily: string;
  fontWeight: string;
  italic: boolean;
  fontSize: number;
  textColor: string;
}

export interface StickerAttrs extends StickerStyleConfig {
  stickerId: string;
}

export interface PaperThemePayload {
  paperBackground: string;
  paperInk: string;
  paperSecondaryInk: string;
  canvasBackground: string;
  accentColor: string;
  isDark: boolean;
}

export interface FontRegistrationPayload {
  id: string;
  displayName: string;
  cssFamilyName: string;
  url: string;
}

export interface EditorSelectionState {
  bold: boolean;
  italic: boolean;
  fontFamily: string;
  fontWeight: string;
  fontSize: number;
  textColor: string;
  highlightColor: string;
  indentChars: number; // 0, 2, or 4
  textAlign: 'left' | 'center' | 'right';
  bulletList: boolean;
  orderedList: boolean;
  canUndo: boolean;
  canRedo: boolean;
  activeStickerId: string | null;
  activeStickerPreset: StickerPresetId | null;
}

export const PAPER_STYLE_CONFIG: Record<
  PaperStyleId,
  { background: string; ink: string; secondaryInk: string }
> = {
  white: { background: '#FDFDFB', ink: '#1F2328', secondaryInk: '#8A9099' },
  yellow: { background: '#FBF4DF', ink: '#3B2F1E', secondaryInk: '#8C7A60' },
  green: { background: '#EDF6EC', ink: '#1E3324', secondaryInk: '#68826E' },
  leaves: { background: '#FAF4EA', ink: '#3A2B1F', secondaryInk: '#8C7563' },
  clouds: { background: '#F3F8FE', ink: '#1E2D42', secondaryInk: '#6E829B' }
};

export const STICKER_DEFAULTS: Record<StickerPresetId, StickerStyleConfig> = {
  river: {
    preset: 'river',
    fontFamily: 'CnoteKai',
    fontWeight: '400',
    italic: false,
    fontSize: 14,
    textColor: '#0C4A6E'
  },
  meadow: {
    preset: 'meadow',
    fontFamily: 'CnoteKai',
    fontWeight: '400',
    italic: false,
    fontSize: 14,
    textColor: '#1B4D27'
  },
  forest: {
    preset: 'forest',
    fontFamily: 'CnoteSong',
    fontWeight: '500',
    italic: false,
    fontSize: 14,
    textColor: '#0E3422'
  },
  sky: {
    preset: 'sky',
    fontFamily: 'CnoteHei',
    fontWeight: '400',
    italic: false,
    fontSize: 14,
    textColor: '#1E40AF'
  },
  fabric: {
    preset: 'fabric',
    fontFamily: 'CnoteKai',
    fontWeight: '400',
    italic: false,
    fontSize: 14,
    textColor: '#5B3E2B'
  },
  gray_code: {
    preset: 'gray_code',
    fontFamily: 'CnoteHei',
    fontWeight: '400',
    italic: false,
    fontSize: 13.5,
    textColor: '#374151'
  }
};

export interface AndroidBridgeApi {
  onEditorReady(): void;
  onContentChanged(
    contentJson: string,
    plainText: string,
    wordCount: number,
    firstImageSrc: string
  ): void;
  onSelectionStateChanged(stateJson: string): void;
  onRequestStickerSettings(stickerId: string, styleJson: string): void;
  onTogglePlayAudio(audioId: string, fileName: string): void;
  onPageHeightChanged(heightPx: number): void;
}

declare global {
  interface Window {
    AndroidBridge?: AndroidBridgeApi;
    CnoteEditor?: {
      setDocument(contentJson: string): void;
      setTheme(themeJson: string): void;
      setPaperConfig(paperStyle: string, paperWidth: number, preserveExistingInk: boolean): void;
      setDefaultBodyFont(cssFamilyName: string): void;
      registerFonts(fontsJson: string): void;
      setReadOnly(readOnly: boolean): void;
      setPlayingAudio(audioId: string): void;
      execCommand(command: string, payloadJson?: string): void;
      prepareForExport(staticMode: boolean): number;
      getSnapshot(): string;
    };
  }
}

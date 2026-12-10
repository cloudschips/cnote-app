# Cnote

个人定制离线 Android 原生日记应用（Kotlin + Jetpack Compose + 本地离线 TipTap 固定纸张画布）。

## 目录结构

- `android/` — 原生 Android 应用工程（Kotlin 2.2 / Jetpack Compose / Material 3 / Room / Keystore 安全锁 / PDF & AES-256 ZIP 导出）
- `editor-web/` — 本地离线固定宽度长纸富文本画布（TypeScript / Vite / TipTap / 6 款 SVG 动效补充贴 / 图文环绕拖拽缩放 / 文内语音播放），编译产物输出至 `android/app/src/main/assets/editor/`

## 本地构建

### 环境要求
- JDK 21+
- Android SDK（API 35+，配置 `ANDROID_HOME`）
- Node.js 20+ 与 `pnpm`（仅修改 `editor-web/` 时需要）

### 编译离线编辑器画布
```bash
cd editor-web
pnpm install
pnpm build
```

### 编译 Android APK 与单元测试
```bash
cd android
./gradlew testDebugUnitTest assembleDebug
```

Debug APK 输出路径：`android/app/build/outputs/apk/debug/app-debug.apk`

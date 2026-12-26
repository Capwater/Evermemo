# EverMemo

极简、纯本地、无联网权限的 Android 便签应用。

## 特性

- **零权限**：`AndroidManifest.xml` 不声明任何权限（无 `INTERNET`，`allowBackup="false"`）
- **纯文字**：无 Markdown、无 Evernote 关联、无搜索
- **仅保留核心**：新建、编辑、删除 + 右上角 `•` 圆点列表开关 + 首页右上角「启动时直接新建便签」开关
  - 不按右上角 `•` 图标时，就是纯粹的文字卡片，回车正常换行
  - 按下右上角 `•` 图标后，当前行（或选中的多行）加上/取消 `• `
  - 在 `• ` 行按回车自动续 `• `；在空 `• ` 行按回车自动退出圆点列表
- **轻量快速**：Kotlin + 原生 View + 原生 `SQLiteOpenHelper`，仅依赖 `androidx.recyclerview` 用于双列瀑布流卡片列表

## 构建

- 本机安装 JDK 17 + Android SDK (API 35) + Gradle 8.9 后运行 `gradle assembleRelease`
- 或推送到 GitHub，使用 [.github/workflows/build.yml](.github/workflows/build.yml) 自动构建 `EverMemo.apk`

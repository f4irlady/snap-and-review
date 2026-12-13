# Snap & Review

EE5415 个人项目 · 杨正旭 · 72660212

Android 错题本。拍照或从相册选图，在本地识别图中文字，存成一条错题记录，按 1/3/7 天提醒复习，可以导出 A4 PDF。应用内另有一个助手，用自然语言调用 6 个工具完成收录、搜索、改期、统计和导出。

## 功能

**收录**：拍照或从相册选图，ML Kit 在本地识别印刷体英文，识别结果可以手动修改。原图保存在应用内部目录。

**错题信息**：题目文字、课程、错因（粗心 / 概念不清 / 方法没见过）、备注。

**复习**：保存后 1 天到期。复习一次推到 3 天，再一次推到 7 天，第三次完成后归档。到期时发送通知。"今日"页按数据库时间计算到期列表，右上角可切到"全部"。

**统计**：按错因和课程统计数量，显示今日到期条数和本周已复习条数。

**导出**：把选中的错题排成 A4 PDF，通过系统分享发送或打印。

**助手**：可选功能，需要先在设置里填入自己的 API Key（兼容 OpenAI 接口，默认 DeepSeek）。单次请求最多 4 步，写操作执行前弹出确认，每一步的工具名、参数和返回都显示在对话里。不填 Key 或断网时，其余功能不受影响。

## 构建

需要 JDK 11 以上。

```bash
./gradlew assembleDebug
./gradlew assembleRelease
./gradlew testDebugUnitTest
```

APK 输出在 `app/build/outputs/apk/` 下。release 签名配置从 `keystore.properties` 读取，该文件和密钥不在仓库里。

## 技术栈

Kotlin、XML 布局、MVVM、Room、Retrofit、WorkManager、ViewBinding、Coroutines、ML Kit。

## 已知限制

- OCR 只识别印刷体拉丁字符，手写和公式识别不了，因此每条记录都保留原图。
- 复习提醒由 WorkManager 触发，系统省电策略可能让它延迟。到期判断以数据库中的时间为准，不受通知是否送达影响。
- 助手的 API Key 用 EncryptedSharedPreferences 保存在本机。

安装包见 `apk/` 目录或 Releases。

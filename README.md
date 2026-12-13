# Snap & Review

一个"拍一张照片即可收录错题"的 Android 错题本，内嵌一个只用 6 个工具的 LLM Agent。
EE5415 Mobile Applications Design and Development · Individual Project · 72660212

> 设计底线：**Agent 是加速器，不是依赖**。核心链路（收录 / 复习 / 统计 / 导出）完全离线，不需要任何模型。

仓库：<https://github.com/f4irlady/snap-and-review> · 安装包见 Releases / `apk/`

---

## 1. 构建与运行

### 方式 A：Android Studio（推荐）
用 Android Studio 打开本目录，等待 Gradle Sync 完成，直接 Run。

> 路径提示：请把工程放在**纯英文路径**下（例如 `D:\SnapAndReview`）。Gradle 的 test worker 在含中文的路径下会报 `ClassNotFoundException`（Windows 路径编码的已知问题），编译与打包不受影响。

### 方式 B：命令行
```bash
# 需要 JDK 11+（AGP 7.4.2 不支持 JDK 8）
./gradlew assembleDebug          # 产物：app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest      # 调度规则 / 工具参数单测
```
若首次运行卡在下载 Gradle，wrapper 已指向腾讯镜像；依赖仓库已指向阿里云镜像。

### 环境
| 项 | 值 | 说明 |
|---|---|---|
| Gradle | 7.6.4 | wrapper 已配置 |
| AGP | 7.4.2 | 对应 Android Studio Arctic Fox+ |
| Kotlin | 1.7.20 | 与 AGP/编译缓存匹配 |
| compileSdk / targetSdk / minSdk | 33 / 33 / 26 | 本机 SDK 只装了 33 |
| JDK | 11 | Studio 自带 JBR |

> 若你的 Android Studio 是 2024+ 版本，可把 AGP 升到 8.x、compileSdk 升到 35；代码不需要改动。

---

## 2. 技术栈（与课程讲义对齐）

| 层 | 选型 | 讲义依据 |
|---|---|---|
| 语言 | Kotlin | L03「Java or Kotlin」双版本 |
| UI | XML + ConstraintLayout + RecyclerView + **ViewBinding** | L03 / L08 |
| 导航 | Fragment + FragmentManager + BottomNavigationView | L07（未用 Navigation Component） |
| 架构 | **MVVM**：ViewModel + LiveData + Repository | L04 / L06 |
| 数据库 | **Room**（@Entity/@Dao/@Database）+ 手写 Singleton | L06 |
| 异步 | Coroutines + viewModelScope | L05 |
| 网络 | **Retrofit + Gson** | L05「Retrofit - recommended」 |
| 设置页 | PreferenceFragmentCompat | L06 SettingDemoApp |
| 密钥 | **EncryptedSharedPreferences**（接口后可切 Keystore AES/GCM） | L06「敏感数据用 EncryptedSharedPreferences」 |
| 图片 | filesDir 内部存储 + BitmapFactory 采样 | L06 / L08 |
| 提醒 | WorkManager + NotificationCompat + 通知渠道 | L05/L06 后台任务 |

**课外组件只有 3 个**，且全部封在接口后面：ML Kit OCR（`TextExtractor`）、PdfDocument（`SheetExporter`）、WorkManager 的精确性（`ReminderScheduler`）。任一失效，主流程降级而不中断。

未使用：Compose、Hilt、Navigation Component、Glide、StateFlow、AsyncTask（均为讲义未覆盖或已废弃）。

---

## 3. 目录结构

```
app/src/main/java/com/zhengxu/snapreview/
├── agent/            模型循环、6 个工具、LLM DTO
├── data/
│   ├── db/           Room 实体 / DAO / Database
│   ├── model/        ErrorType、EntryStatus
│   ├── prefs/        SecretStore（加密）、SettingsRepository
│   ├── repo/         EntryRepository（UI 与 Agent 共用的唯一入口）
│   └── storage/      ImageStore（内部存储 + 采样解码）
├── di/               AppContainer（手写单例）
├── domain/           ReviewScheduler（纯函数）、OCR、PDF、提醒调度
├── notify/           通知渠道与提醒
├── ui/               MainActivity + capture / today / stats / agent / detail / settings
└── work/             ReviewReminderWorker
```

---

## 4. 功能与对应周次

| 周 | 交付 | 验证方式 |
|---|---|---|
| 1 | Room 三表、手动录入、列表、详情编辑/删除 | 手打 3 条 → 改 → 删 |
| 2 | 相册/拍照 + **本地 OCR** + 图片落地 | 拍一张打印体题目 → 自动出文字 |
| 3 | **1/3/7 天调度** + 通知 + 统计图表 + 今日/全部切换 | 造一条到期数据 → 今日 → 已复习 → 变 3 天后 |
| 4 | **Agent 层**：6 工具、≤4 步、写操作确认、trace | 说"把这道题记成概念不清" → 确认卡 → 入库 |
| 5 | **PDF A4 导出** + 分享 + 深色/空态 | 导出 → 打印预览 |
| 6 | 单测、真机测试、release APK | `./gradlew testDebugUnitTest` |

---

## 5. Agent 使用

1. 设置页填 API Key（默认 DeepSeek：`https://api.deepseek.com/v1/`，`deepseek-chat`）。Key 存在 EncryptedSharedPreferences。
2. "助手"页输入自然语言，例如：
   - "把这道题记成概念不清，三天后提醒我"
   - "这周我错得最多的是哪一类？"
   - "把 EE5415 的错题导出一张 A4"
3. 任何**写操作**都会弹出确认卡；确认前后的每一步都出现在对话里的执行记录（工具名 + 参数 + 返回），这就是 trace 屏。
4. 断网 / 无 Key：助手不可用，其余功能照常。

**单次请求最多 4 步**，工具全部只操作本地数据库，不联网。

---

## 6. 已知限制（写进报告，主动交代）

1. **OCR 只认印刷体拉丁字符**。手写体必失败——所以每条记录都保留原图，文字只作为搜索索引。
2. **提醒不精确**。WorkManager 受 Doze 与国产 ROM 省电策略影响，可能延迟。"今日"页的到期判定**直接读数据库 `dueAt`**，不依赖通知是否送达。
3. **PDF 中文字体**依赖系统 fallback；若某些机型导出的中文异常，可在 `PdfSheetExporter` 里指定内置字体。
4. **API Key 存储在设备上**。已加密，但 root 设备仍可提取——这是 BYO-Key 方案的固有取舍。
5. 列表缩略图按需解码，未做磁盘缓存（笔记规模小，不值得引入图片库）。

---

## 7. 与提案的偏差

| 提案 | 实现 | 原因 |
|---|---|---|
| 提醒即真相 | DB 为真相，通知仅提醒 | WorkManager 不精确 |
| 加密保存 Key | EncryptedSharedPreferences + Keystore 兜底 | L06 推荐，但该库 2025-04 已废弃 |
| printed Latin | 捆绑版 Latin 模型 | 捆绑版不依赖 GMS，国产手机可用 |

## 8. Release 签名

| 文件 | 作用 | 是否进仓库 |
|---|---|---|
| `keystore/snapreview-release.jks` | 发布密钥（RSA 2048，有效期 10000 天） | ❌ 已 gitignore |
| `keystore.properties` | 密钥路径与口令 | ❌ 已 gitignore |
| `app/build/outputs/apk/release/app-release.apk` | 已签名产物 | ❌ 已 gitignore |

`app/build.gradle` 在 `keystore.properties` 存在时自动启用 `signingConfigs.release`；文件缺失时只是产出未签名包，不会让构建失败。

```bash
./gradlew assembleRelease
# 校验签名
$ANDROID_HOME/build-tools/<ver>/apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

当前证书指纹（SHA-256）：
`9e4c723af38f746ab4998b6d0f3eb8ee8f4c3b05e8f8b50be571bbfc5caa26bb`

**换密码**（改成你自己的）：
```bash
keytool -storepasswd -keystore keystore/snapreview-release.jks
keytool -keypasswd  -keystore keystore/snapreview-release.jks -alias snapreview
# 然后把新口令写回 keystore.properties
```

**务必备份** `keystore/snapreview-release.jks` 与 `keystore.properties`：密钥一旦丢失，同一个 App 的后续版本就再也无法升级，只能换包名重新发布。

## 9. 测试

```bash
./gradlew testDebugUnitTest
```
- `ReviewSchedulerTest`：1/3/7 天推进、归档、due 判定（7 个用例）
- `ToolSchemaTest`：工具参数的类型容错

## 9. 演示脚本（3 分钟）

1. 拍照一张英文题目 → OCR 出文字 → 选"概念不清" → 保存（15s）
2. "今日"页点右上"全部"看到刚存的条目（它明天才到期）；再切回"今日"演示到期列表与"稍后"归档（15s）
3. "统计"页看错因分布（10s）
4. "助手"页："帮我找 EE5415 的错题" → 工具记录（20s）
5. "把这道题改成三天后复习" → **确认卡** → 执行记录（30s）
6. 统计页导出 A4 → 系统打印预览（30s）
7. 收尾：断网重跑第 1–3 步，强调核心不依赖模型（20s）

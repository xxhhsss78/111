# 龙娘专注屋 Android 项目（第二版）

目标设备：iQOO Neo10 / OriginOS 7 / Android 17（用户提供的信息，尚未真机验证）

## 当前实现
- 选择已安装且可启动的应用作为拦截目标
- 设置跨午夜专注时段（例如 22:00 至 07:00）
- 保存/暂停专注计划
- 使用 Android AccessibilityService 监听前台窗口包名
- 命中目标应用时显示温柔的全屏专注提示
- 不读取屏幕文字、不采集输入内容

## 构建
- Android Studio 建议使用支持 Android SDK 36 的版本
- JDK 17
- Gradle 8.11.1
- Android Gradle Plugin 8.9.2
- Kotlin 2.0.21

在项目根目录执行：
`gradle wrapper --gradle-version 8.11.1`
然后用 Android Studio 打开项目并 Sync / Build APK。

## Android 17 兼容策略
当前 compileSdk=36、targetSdk=35，目的是先用成熟工具链构建并在 Android 17 设备上进行兼容测试，而不是未经验证就直接 target 37。Android 17 对所有运行中的应用仍有平台行为变化，必须实机测试后再决定升级 targetSdk。

## 首次安装
1. 安装 APK 并打开应用。
2. 选择要拦截的应用。
3. 设置专注开始和结束时间，保存并开启。
4. 点击“打开无障碍设置”，手动启用“龙娘专注拦截服务”。
5. 在 iQOO 系统设置中按系统实际菜单允许后台运行/自启动；菜单名称可能随固件版本不同。
6. 回到应用，先用短时间段测试。

## 重要限制
- 这是个人专注辅助工具，不是不可绕过的家长控制或设备管理器。
- 用户仍可关闭无障碍服务、强行停止或卸载应用；本项目不尝试阻止用户撤销权限。
- 开机恢复取决于系统是否重新绑定无障碍服务；需要在 Neo10 / OriginOS 7 实机验证。
- 当前版本的时间段由无障碍事件触发时检查，不保证在没有窗口事件时精确刷新界面状态。
- 未进行真机编译、安装、耗电、重启及拦截测试；不可视为已验证可用。
- Android 17 的行为变更请参考 Android Developers 官方文档。
## 仅用手机生成 APK（GitHub 云端编译）

本项目附带 `.github/workflows/build-apk.yml`，可由 GitHub Actions 在云端编译 APK。

1. 在手机浏览器打开 https://github.com/ 并登录/注册账号。
2. 创建一个新的 **Private** 仓库，例如 `DragonFocus`.
3. 使用 GitHub 网页端的“Add file / Upload files”上传本项目内的全部文件和文件夹，注意也要上传隐藏目录 `.github`。
   - 如果手机网页端不方便上传整个目录，可先在 GitHub 创建仓库，再使用 GitHub 网页端逐个上传；确保 `.github/workflows/build-apk.yml` 路径存在。
4. 上传完成后，打开仓库的 **Actions** 页面，选择 **Build DragonFocus APK**。
5. 点击 **Run workflow**。等待任务完成。
6. 打开成功的构建任务，在 **Artifacts** 区域下载 `DragonFocus-debug-apk`。
7. 在手机文件管理器中解压下载的 artifact ZIP，找到 `app-debug.apk`，点击安装。
8. 若 Android 提示禁止安装未知应用，只对你使用的浏览器/文件管理器临时允许“安装未知应用”，安装后可关闭该权限。

提示：
- GitHub Actions 对公开仓库通常可免费运行；私有仓库受账号套餐的 Actions 分钟额度限制。
- APK 是 debug 签名版本，适合个人测试，不是 Play 商店发布包。
- 这是云端构建流程，不代表 APK 已在 iQOO Neo10 / OriginOS 7 / Android 17 真机验证。
- 本仓库不要上传密码、密钥、个人文件或任何敏感资料。

---

## 2.2 AI 龙娘文字陪伴（新增）

本版本新增「和龙娘聊天」入口、聊天界面、最近 60 条本地聊天记录，以及 HTTPS 中转接口设置。当前只实现文字聊天；语音功能留待后续版本。

### 安全架构

Android APK **不保存模型 API Key**，只向你自己部署的 HTTPS `/chat` 服务发送消息。项目中的 `server/worker.js` 是 Cloudflare Workers 示例中转服务。请先在 Cloudflare Workers 部署它，并在 Worker 设置中配置：

- `API_KEY`：模型服务商签发的 API Key（作为 Secret 保存，不要写进代码）
- `API_BASE_URL`：兼容 OpenAI Chat Completions 的服务基础地址，例如 DeepSeek `https://api.deepseek.com`；OpenAI 兼容端点通常使用 `https://api.openai.com/v1`
- `MODEL`：模型名，例如 DeepSeek 当前文档列出的 `deepseek-flash`（请以服务商控制台和最新文档为准）

部署后，在 App「和龙娘聊天」→「接口设置」中填写 Worker 的 HTTPS 地址并以 `/chat` 结尾。App 请求格式：

```json
{
  "messages": [
    {"role": "user", "content": "你好呀"}
  ],
  "persona": "龙娘角色设定文本"
}
```

服务端返回：

```json
{"reply":"主人，今天想聊些什么呢？"}
```

### 重要说明

- 本 ZIP 仅包含 Android 项目源码和 Worker 示例代码，不是已编译 APK，也不代表 API 已经部署或连通。
- Worker 示例使用 OpenAI 兼容的 `/chat/completions` 路径；接入不同厂商前需核对其兼容性、模型名、计费与可用地区。
- API 调用通常会产生费用；请在服务商后台设置预算/用量提醒，并勿公开 Worker 地址之外的凭据。
- 当前聊天记录保存在本机应用私有偏好设置中；卸载应用可能清除记录。不要把高度敏感的个人信息发送给第三方模型服务。
- 语音聊天、流式输出、云端账户同步和完善的内容安全/滥用防护尚未实现。

### GitHub Actions 构建

把解压后的项目目录内容（包括 `.github/workflows` 隐藏目录）上传到仓库根目录。推送到 `main` 或在 Actions 中手动运行 `Build DragonFocus APK`。构建产物为 `app-debug.apk`。当前执行环境没有 Android SDK/Gradle，尚未在这里实际编译或真机验证；请以 GitHub Actions 构建结果为准。

## 2.2 companion growth update
- Added a companion-growth dashboard to the main screen.
- Added locally persisted bond XP, levels/titles, daily focus-reward claims, streak days, and lifetime claim count.
- Reward is intentionally user-claimed after completing a focus session; this build does not claim to automatically verify focus quality.
- Existing accessibility interception service and focus scheduling code are retained unchanged.

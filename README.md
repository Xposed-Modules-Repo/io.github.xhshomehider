# 小红书首页屏蔽（XHS Home Hider）

**简体中文** | [English](README_EN.md)

一个 LSPosed / Xposed 自律模块：屏蔽小红书首页的被动推送信息流，避免无止境刷笔记；主动搜索、私信消息、个人主页与笔记详情均不受影响。

<p align="center">
  <img src="docs/screenshots/shield.png" width="240" alt="日间极简纸白遮罩" />
  &nbsp;&nbsp;
  <img src="docs/screenshots/cooldown.png" width="240" alt="2 小时冷静期锁定" />
</p>

## 功能

- **深浅自适应屏蔽**：屏蔽发现、分类频道、关注（可选放行）、直播广场与视频流，自动跟随小红书日间纸白 / 夜间纯黑主题并防止后台漏音。
- **限时放风 / 永久屏蔽**：默认单次放风 15 分钟、结束后锁定 2 小时，支持提前结束；亦可开启「永久屏蔽模式」彻底移除放风入口。
- **可选约束**：支持每日总配额、夜间/专注宵禁，以及底栏精简（隐藏市集 / 发布 `+` / 消息，均默认关闭）。
- **原生体验**：Material 3 界面、中英双语切换，全部配置零重启热同步生效。

## 使用

1. 前往 [Releases](../../releases) 下载安装 APK。
2. 在 LSPosed 启用模块，作用域仅勾选 **小红书**。
3. 彻底退出并重启小红书即可生效。

## 编译

需要 JDK 17+ 与 Android SDK（API 35）：

```bash
./gradlew testDebugUnitTest assembleDebug
```

## 说明与协议

- 支持 Android 8.1 至 17、LSPosed v1.9 至 v2.x，已在小红书 `9.56.0` 实测通过。
- 第三方个人开源工具，与小红书官方无任何关联；零联网、零数据收集，仅供个人数字健康使用。
- 开源协议：[GPL-3.0](LICENSE)

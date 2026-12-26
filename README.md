# LyricStage TV

一款专为 **小米电视（PatchWall / 澎湃 OS TV）及 Android TV** 打造的沉浸式网易云音乐播放器，搭载基于 **AGSL `RuntimeShader` 的真液态玻璃（Liquid Glass）视觉系统** 与 **Apple TV 风格弹性焦点交互**。

## 核心特性

- **完全独立运行，零外部后端**：纯 Kotlin 原生实现网易云 `eapi` 加密与接口请求，支持手机网易云扫码登录、每日推荐、私人漫游、热门新歌、语种新歌速递与实时搜索，无需部署任何服务器。
- **真实 AGSL Liquid Glass 渲染**：基于 [`Kyant0/AndroidLiquidGlass`](https://github.com/Kyant0/AndroidLiquidGlass)（`io.github.kyant0:backdrop`）实现实时 `GraphicsLayer` 背景捕获、高斯模糊、边缘透镜折射（Lens Refraction）、轻微色散与非均匀环境光高光，滚动封面时色彩与光线真实透过顶栏、底部控制坞与 Spotlight 聚焦搜索面板。
- **Apple TV 风格液态弹性焦点动画**：监听真实遥控器 D-Pad 方向（左 / 右 / 上 / 下），产生非对称各向异性拉扯形变、动态圆角轮廓与高光流动，并与 AGSL 折射采样实时联动。
- **Spotlight 居中聚焦搜索**：复刻 macOS Spotlight 风格的液态玻璃搜索浮层，支持最近搜索、猜你想搜与实时联想。
- **客厅沉浸歌词舞台**：自动提取专辑封面主色生成呼吸氛围光背景，支持 YRC 逐字卡拉 OK 扫光、双语翻译以及「逐字歌词 / 封面纯享」双模式切换。
- **内置 GitHub Release 在线更新**：自动读取本仓库最新 GitHub Release，支持在电视端查看更新日志、下载最新 APK 并一键调起系统安装器升级。

## 安装到小米电视

1. 前往 [Releases](https://github.com/zhengchangr/LyricStage-TV/releases/latest) 下载最新的 `LyricStage-XiaomiTV-v*.apk`。
2. **U 盘安装**：将 APK 拷贝至 U 盘插入电视，在「媒体中心 / 高清播放器」中直接安装（需在「设置 → 账号与安全 → 安装未知来源应用」中设为允许）。
3. **ADB 无线安装**：
   ```bash
   adb connect <电视局域网IP>:5555
   adb install -r LyricStage-XiaomiTV-v1.0.0.apk
   ```

## 本地编译

- JDK 17+
- Android SDK Platform 36（`minSdk = 23`，兼容 Android 6.0+ 电视设备）

```bash
./gradlew assembleRelease
```

生成的 APK 位于 `app/build/outputs/apk/release/app-release.apk`。

## 开源许可

本项目基于 [Apache License 2.0](LICENSE) 开源。

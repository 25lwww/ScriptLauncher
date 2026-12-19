# SH Launcher

一键启动 root 脚本 / ELF 二进制的 Android 小工具。Kotlin + Jetpack Compose + Material 3 Expressive。

## 功能

- 主页卡片：点击运行、长按编辑、搜索、拖拽排序
- 条目：备注、文件名、目录（粘完整路径自动拆分）、root 开关、相册图标
- 高级：运行参数、工作目录、环境变量、超时
- 调试模式：实时输出面板，底部输入后回车发给进程 stdin
- JSON 备份/恢复、自动备份（保留 10 份）、桌面快捷方式、运行历史

## 构建

Android Studio 直接打开即可，或：

```bash
./gradlew assembleDebug
```

AGP 9.4.1 · Gradle 9.9.3 · Kotlin 2.5.0（AGP 内置）· Compose BOM 2026.12.00 · material3 1.5.0 · compileSdk 37.1 · minSdk 30

AIDE+ 编不了 AGP 9，需要降级，见 [README-AIDE.md](README-AIDE.md)。

## 使用

1. 右上角 **+** 新建；把 `/data/local/tmp/test.sh` 粘进目录框会自动拆出目录和文件名
2. 点卡片运行，长按编辑；调试模式运行时弹出输出面板，可输入并回车发送
3. 右上角菜单：备份 / 恢复、调整顺序、关于

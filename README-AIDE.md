# AIDE+ 说明

本工程用 AGP 9.4.1 + material3 1.5.0（Expressive），**AIDE+ 基于 AGP 8.x，编不了**。请用 Android Studio 打开构建。

如果一定要在 AIDE+ 编，按下面降级（会失去 Expressive 组件，界面仍是 M3 大圆角 + 弹性动画）：

1. 根 `build.gradle.kts`：AGP 改 `8.13.2`，加回 `id("org.jetbrains.kotlin.android") version "2.3.21"`，compose 插件改 `2.3.21`
2. `app/build.gradle.kts`：插件加回 `org.jetbrains.kotlin.android`；`compileSdk = 36` 并删 `compileSdkMinor`；BOM 改 `2026.09.00`；加 `implementation("androidx.compose.material3:material3:1.4.0")`
3. `gradle-wrapper.properties`：`gradle-8.13-bin.zip`
4. `Theme.kt`：`MaterialExpressiveTheme(...)` 换成 `MaterialTheme(colorScheme = colors, content = content)`，删掉 `MotionScheme` 的 import

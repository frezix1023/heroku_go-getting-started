# Y700 显示参数控制

这是一个独立 Android 应用，仅包含本机显示参数控制功能。

- 分辨率：输入宽、高后执行 `wm size WIDTHxHEIGHT`
- 重置分辨率：执行 `wm size reset`
- 密度：输入 DPI 后执行 `wm density DPI`
- 重置密度：执行 `wm density reset`
- 状态：读取 `wm size` 与 `wm density` 的当前输出

初始输入值：1904 × 3040、516 DPI。它们可修改，不是固定值。重置使用 Android 的 reset 子命令。

## Root

应用通过 `su -c` 调用系统的 `wm` 命令。首次启动时请在 KernelSU 中授予本应用 Root 权限。应用不需要 Magisk，不需要网络权限，也不常驻后台。

## 编译

GitHub Actions 会在 push 到 `chatgpt/y700-display-control` 分支时自动编译 Debug APK，并将 APK 保存为 workflow artifact。

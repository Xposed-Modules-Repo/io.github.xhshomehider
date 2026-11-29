# 保留 Xposed 入口类与模块包下所有类，防止被混淆导致 LSPosed 加载失败
-keep class io.github.xhshomehider.HookEntry { *; }
-keep class io.github.xhshomehider.** { *; }

# 保留 Xposed API 引用（compileOnly，运行时由框架提供）
-dontwarn de.robv.android.xposed.**
-keep class de.robv.android.xposed.** { *; }

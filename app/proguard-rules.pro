# Keep Xposed entry points & self-hook status methods
-keep class io.github.zetahemis.xposed.** { *; }
-keepclassmembers class io.github.zetahemis.util.HookStatus {
    public static boolean isModuleActive();
}
-dontwarn de.robv.android.xposed.**

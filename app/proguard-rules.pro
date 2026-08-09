# Keep libxposed module entry classes
-keep,allowoptimization,allowobfuscation public class * extends io.github.libxposed.api.XposedModule {
    public <init>();
}

# libxposed annotation classes are compile-time only
-dontwarn io.github.lingqiqi5211.ezhooktool.annotation.**

# Rewrite java_init.list when entry classes are obfuscated
-adaptresourcefilecontents META-INF/xposed/java_init.list

# Keep EzHookTool entry points referenced by reflection
-keep class io.github.lingqiqi5211.ezhooktool.** { *; }

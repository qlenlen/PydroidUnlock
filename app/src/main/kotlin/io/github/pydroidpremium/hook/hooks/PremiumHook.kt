package io.github.pydroidpremium.hook.hooks

import android.util.Log
import io.github.lingqiqi5211.ezhooktool.core.findMethod
import io.github.lingqiqi5211.ezhooktool.core.loadClassOrNull
import io.github.lingqiqi5211.ezhooktool.xposed.EzXposed
import io.github.lingqiqi5211.ezhooktool.xposed.dsl.createReplaceHook
import io.github.pydroidpremium.hook.MainHook.Companion.TAG

/**
 * 解锁 Premium。
 *
 * 8.4 / 8.22 里付费状态的总 getter 是 MainActivity 基类 `s4.G.X0()Z`（返回 `this.R` 布尔字段）。
 * 所有付费功能（侧栏菜单 A2、菜单点击 e、t2、samples、onboarding 等）都经过它判断。
 * 直接 replace 为 `true`，等价于全局解锁。
 *
 * 兼容性说明：旧版（模块原适配的版本）里 X0 也可能是基类自己的字段返回。
 * hook 用 `X0()` 无参返回 boolean 即可，不依赖具体实现。
 */
object PremiumHook {

  private const val MAIN_BASE = "s4.G"

  fun init() {
    try {
      val clazz = loadClassOrNull(MAIN_BASE, EzXposed.classLoader)
        ?: run {
          Log.w(TAG, "Premium: class $MAIN_BASE not found, skip")
          return
        }

      val x0 = findMethod(clazz) {
        name("X0")
        returnType(Boolean::class.java)
        notStatic()
      }
      x0.createReplaceHook(key = "premium-X0") { true }
      Log.i(TAG, "Premium: hooked $MAIN_BASE.X0()Z -> true")
    } catch (t: Throwable) {
      Log.w(TAG, "Premium hook failed", t)
    }
  }
}

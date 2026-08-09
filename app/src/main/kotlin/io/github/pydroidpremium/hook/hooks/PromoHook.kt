package io.github.pydroidpremium.hook.hooks

import android.util.Log
import io.github.lingqiqi5211.ezhooktool.core.findMethodOrNull
import io.github.lingqiqi5211.ezhooktool.core.loadClassOrNull
import io.github.lingqiqi5211.ezhooktool.xposed.EzXposed
import io.github.lingqiqi5211.ezhooktool.xposed.dsl.createBeforeHook
import io.github.lingqiqi5211.ezhooktool.xposed.dsl.createReplaceHook
import io.github.lingqiqi5211.ezhooktool.xposed.dsl.createInterceptHook
import io.github.pydroidpremium.hook.MainHook.Companion.TAG

/**
 * 屏蔽推广跳转（对应原模块的 Nojump）。
 *
 * 8.4 里"更多 IDE"推广弹窗 / 跳转 Play Store 的逻辑集中在 `u4.d`：
 * - `u4.d.f(Ls4/G;)V`  静态，显示 more_ide_promo 弹窗（含 Play 商店开发者页跳转）
 * - `u4.d.i(Ls4/G;)Z`  静态，json_remote_promo 弹窗，返回是否展示
 * - `u4.d.h(...)V`     静态，设置推广菜单标题
 * - `u4.d.e(...)V`     静态，处理 iiec_promo_open_url 跳转
 *
 * 全部短路，避免弹窗与外部跳转打扰。
 *
 * 另外把侧栏的 "Get more IDEs"（nav_more_ides，id 0x7f0901d9）菜单项隐藏：
 * - `s4.G.U1(NavigationView)` 每次抽屉打开时执行 → 将该项 setVisible(false)
 * - `s4.G.e(MenuItem)` 菜单点击分发器 → 点击该项直接短路返回 true（双保险）
 */
object PromoHook {

  private const val PROMO_CLASS = "u4.d"
  private const val MAIN_BASE = "s4.G"
  private const val NAV_MORE_IDES = 0x7f0901d9

  fun init() {
    blockPromoClass()
    hideMoreIdesMenuItem()
  }

  private fun blockPromoClass() {
    try {
      val clazz = loadClassOrNull(PROMO_CLASS, EzXposed.classLoader)
        ?: run {
          Log.w(TAG, "Promo: class $PROMO_CLASS not found, skip")
          return
        }

      // u4.d.f(Ls4/G;)V — 显示"更多 IDE"推广弹窗
      blockVoid(clazz, "f", 1)
      // u4.d.i(Ls4/G;)Z — 远程推广弹窗，短路返回 false（不展示）
      blockBoolean(clazz, "i", 1)
      // u4.d.h(Ls4/G;Landroid/view/MenuItem;)V — 推广菜单标题
      blockVoid(clazz, "h", 2)
      // u4.d.e(Ls4/G;Landroid/os/Bundle;)V — 推广 URL 跳转
      blockVoid(clazz, "e", 2)

      Log.i(TAG, "Promo: blocked $PROMO_CLASS promo entry points")
    } catch (t: Throwable) {
      Log.w(TAG, "Promo hook failed", t)
    }
  }

  /**
   * 隐藏侧栏 "Get more IDEs" 菜单项。
   */
  private fun hideMoreIdesMenuItem() {
    try {
      val clazz = loadClassOrNull(MAIN_BASE, EzXposed.classLoader)
        ?: run {
          Log.w(TAG, "Promo: class $MAIN_BASE not found, skip")
          return
        }

      // s4.G.U1(Lcom/google/android/material/navigation/NavigationView;)V —
      // 抽屉每次打开时调用，把 nav_more_ides 项隐藏
      findMethodOrNull(clazz) {
        name("U1")
        paramCount(1)
        notStatic()
      }?.createBeforeHook(key = "promo-hide-more-ides") { param ->
        val navView = param.argAs<Any>(0)
        try {
          val menu = navView.javaClass.methods
            .first { it.name == "getMenu" && it.parameterCount == 0 }
            .invoke(navView) as android.view.Menu
          val item = menu.findItem(NAV_MORE_IDES)
          item?.isVisible = false
        } catch (t: Throwable) {
          Log.w(TAG, "Promo: failed to hide more ides item", t)
        }
      }?.let { Log.i(TAG, "Promo: hooked U1 to hide nav_more_ides") }

      // s4.G.e(Landroid/view/MenuItem;)Z — 菜单点击分发器，
      // 点击 nav_more_ides 直接短路返回 true（视为已处理，不再弹窗）
      findMethodOrNull(clazz) {
        name("e")
        paramCount(1)
        returnType(Boolean::class.java)
        notStatic()
      }?.createInterceptHook(key = "promo-eat-more-ides-click") { chain ->
        val item = chain.getArg(0) as android.view.MenuItem
        if (item.itemId == NAV_MORE_IDES) true else chain.proceed()
      }?.let { Log.i(TAG, "Promo: hooked e() to eat nav_more_ides clicks") }
    } catch (t: Throwable) {
      Log.w(TAG, "Promo: hideMoreIdesMenuItem failed", t)
    }
  }

  private fun blockVoid(clazz: Class<*>, methodName: String, argCount: Int) {
    try {
      val method = findMethodOrNull(clazz) {
        name(methodName)
        paramCount(argCount)
        isStatic()
      } ?: return
      method.createBeforeHook(key = "promo-$methodName") { param ->
        param.result = null
      }
      Log.i(TAG, "Promo: blocked $methodName")
    } catch (t: Throwable) {
      Log.w(TAG, "Promo: failed to block $methodName", t)
    }
  }

  private fun blockBoolean(clazz: Class<*>, methodName: String, argCount: Int) {
    try {
      val method = findMethodOrNull(clazz) {
        name(methodName)
        paramCount(argCount)
        isStatic()
        returnType(Boolean::class.java)
      } ?: return
      method.createReplaceHook(key = "promo-$methodName") { false }
      Log.i(TAG, "Promo: blocked $methodName -> false")
    } catch (t: Throwable) {
      Log.w(TAG, "Promo: failed to block $methodName", t)
    }
  }
}

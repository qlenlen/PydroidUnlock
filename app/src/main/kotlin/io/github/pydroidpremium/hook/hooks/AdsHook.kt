package io.github.pydroidpremium.hook.hooks

import android.util.Log
import io.github.lingqiqi5211.ezhooktool.core.findMethodOrNull
import io.github.lingqiqi5211.ezhooktool.core.loadClassOrNull
import io.github.lingqiqi5211.ezhooktool.xposed.EzXposed
import io.github.lingqiqi5211.ezhooktool.xposed.dsl.createBeforeHook
import io.github.pydroidpremium.hook.MainHook.Companion.TAG

/**
 * 屏蔽广告。
 *
 * Pydroid 8.4 的广告通过 Google Mobile Ads SDK 展示。`com.google.android.gms.ads.*`
 * 公共 API 不参与混淆，跨版本稳定。这里把各广告类型的加载入口在 before 阶段短路
 * （跳过原始加载），广告便不会加载展示。
 *
 * 覆盖：Banner / 插屏 / 激励 / 激励插屏 / App Open。
 * 每个目标单独 try，任一缺失不影响其它。
 */
object AdsHook {

  fun init() {
    blockVoidInstance("com.google.android.gms.ads.AdView", "loadAd", 1)
    blockVoidInstance("com.google.android.gms.ads.admanager.AdManagerAdView", "loadAd", 1)
    blockStaticVoid("com.google.android.gms.ads.interstitial.InterstitialAd", "load", 4)
    blockStaticVoid("com.google.android.gms.ads.rewarded.RewardedAd", "load", 4)
    blockStaticVoid(
      "com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd",
      "load",
      4
    )
    blockStaticVoid("com.google.android.gms.ads.appopen.AppOpenAd", "load", 4)
  }

  /** 实例 void 方法，在 before 阶段短路：Banner 等。 */
  private fun blockVoidInstance(className: String, methodName: String, argCount: Int) {
    try {
      val clazz = loadClassOrNull(className, EzXposed.classLoader)
        ?: run {
          Log.d(TAG, "Ads: class $className not found, skip")
          return
        }
      val method = findMethodOrNull(clazz) {
        name(methodName)
        paramCount(argCount)
        notStatic()
      } ?: run {
        Log.d(TAG, "Ads: $className.$methodName not found, skip")
        return
      }
      method.createBeforeHook(key = "ads-$className-$methodName") { param ->
        // before 阶段设置 result 即短路原始调用
        param.result = null
      }
      Log.i(TAG, "Ads: blocked $className.$methodName")
    } catch (t: Throwable) {
      Log.w(TAG, "Ads: failed to block $className.$methodName", t)
    }
  }

  /** 静态 void 方法，在 before 阶段短路：插屏 / 激励 / App Open 的 load。 */
  private fun blockStaticVoid(className: String, methodName: String, argCount: Int) {
    try {
      val clazz = loadClassOrNull(className, EzXposed.classLoader)
        ?: run {
          Log.d(TAG, "Ads: class $className not found, skip")
          return
        }
      val method = findMethodOrNull(clazz) {
        name(methodName)
        paramCount(argCount)
        isStatic()
      } ?: run {
        Log.d(TAG, "Ads: $className.$methodName not found, skip")
        return
      }
      method.createBeforeHook(key = "ads-$className-$methodName") { param ->
        param.result = null
      }
      Log.i(TAG, "Ads: blocked $className.$methodName")
    } catch (t: Throwable) {
      Log.w(TAG, "Ads: failed to block $className.$methodName", t)
    }
  }
}

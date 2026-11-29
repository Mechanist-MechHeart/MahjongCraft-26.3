package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.client.render

import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.loader.ClientEvents
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.resources.Identifier

/**
 * 讓原版生物繪製器以指定不透明度畫出一個不在世界中的生物，例如牌譜回放場景中擋住視線的人物。
 *
 * - 只在 [render] 的工作期間生效：生物與披風改用 [renderType] 的半透明圖層，不透明度換成指定值。
 * - 世界中的實體不受影響。
 * - 26.3 的自訂 render type 必須走 `RenderPipelines`／`RenderSetup`，建立帶自訂著色器的管線需要另外
 *   註冊 shader program 與 pipeline，這個版本先沿用原版實體半透明圖層（[RenderTypes.entityTranslucent]）。
 *   差異只在於原版半透明著色器會丟掉最終不透明度低於 10% 的像素，淡出尾段的人物可能提前整片消失。
 */
object SceneEntityTranslucency {
    /** 目前生效的不透明度。沒有生效時為 null。 */
    private var activeAlpha: Float? = null

    /**
     * 保留給呼叫端的著色器註冊入口；26.3 走原版管線，不需要額外著色器。
     *
     * @param events 登記用戶端事件用的事件來源。
     */
    @Suppress("UNUSED_PARAMETER")
    fun registerShader(events: ClientEvents) = Unit

    /** 半透明圖層是否可用。26.3 一律使用原版圖層，因此恆為 true。 */
    val isShaderLoaded: Boolean get() = true

    /**
     * 以指定不透明度執行一次生物繪製。
     *
     * @param alpha 0 到 1 之間的不透明度。
     * @param draw 繪製工作。
     */
    fun render(alpha: Float, draw: () -> Unit) {
        val previous = activeAlpha
        activeAlpha = alpha.coerceIn(0f, 1f)
        try {
            draw()
        } finally {
            activeAlpha = previous
        }
    }

    /**
     * 是否正以半透明方式繪製。
     *
     * @return 生效中時為 true。
     */
    @JvmStatic
    fun isActive(): Boolean = activeAlpha != null

    /**
     * 套用到生物模型的不透明度。
     *
     * @param original 原版計算的不透明度。
     * @return 生效中時為指定值，否則為原版的值。
     */
    @JvmStatic
    fun alpha(original: Float): Float = activeAlpha ?: original

    /**
     * 指定貼圖的半透明圖層。
     *
     * @param texture 生物或披風的貼圖。
     * @return 半透明圖層。
     */
    @JvmStatic
    fun renderType(texture: Identifier): RenderType = RenderTypes.entityTranslucent(texture)
}

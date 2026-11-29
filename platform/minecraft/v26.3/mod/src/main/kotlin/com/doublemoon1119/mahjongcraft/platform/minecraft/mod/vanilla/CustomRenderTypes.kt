package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla

import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.renderpearl.api.pipeline.BlendFunction
import com.mojang.renderpearl.api.pipeline.ColorTargetState
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology
import com.mojang.renderpearl.api.pipeline.RenderPipeline
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.client.renderer.rendertype.RenderSetup
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.resources.Identifier

/**
 * 這個版本的自訂 render type 輔助工具。
 *
 * 26.3 把舊版的 `RenderType.CompositeState`（shader／transparency／depth／cull／lightmap 的組合）
 * 換成 `RenderPipelines` + `RenderSetup`：管線固定混色、深度與剔除設定，render type 只再挑貼圖與
 * 光照／覆蓋層開關。
 */
internal object MahjongRenderPipelines {
    /**
     * 半透明、只做深度測試而不寫入深度的 position-color 四邊形。
     *
     * 直接沿用原版除錯填色管線：它已經是「position-color、半透明混合、深度測試開、深度寫入關、不剔除」。
     */
    val POSITION_COLOR_TRANSLUCENT_NO_DEPTH_WRITE: RenderPipeline = RenderPipelines.DEBUG_QUADS

    /**
     * 帶貼圖、頂點色彩與光照貼圖的半透明四邊形。
     *
     * 以原版世界文字管線為底（同一支 `core/text` 著色器、同樣讀 Position／UV0／Color／Lightmap 屬性），
     * 只把頂點佈局換成本模組使用的 `POSITION_COLOR_TEX_LIGHTMAP`。
     */
    val POSITION_COLOR_TEX_LIGHTMAP_TRANSLUCENT: RenderPipeline =
        RenderPipeline.builder(RenderPipelines.WORLD_TEXT_SNIPPET)
            .withLocation("pipeline/mahjongcraft_position_color_tex_lightmap")
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(false)
            .build()
}

/**
 * 建立「單一貼圖、頂點帶色彩與光照貼圖」的半透明 render type。
 *
 * @param name 除錯用的名稱。
 * @param texture 這個圖層使用的貼圖。
 * @return 對應的 render type。
 */
internal fun texturedQuadRenderType(name: String, texture: Identifier): RenderType = RenderType.create(
    name,
    RenderSetup.builder(MahjongRenderPipelines.POSITION_COLOR_TEX_LIGHTMAP_TRANSLUCENT)
        .withTexture("Sampler0", texture)
        .createRenderSetup(),
)

package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.client.render

import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.MahjongRenderPipelines
import net.minecraft.client.renderer.rendertype.RenderSetup
import net.minecraft.client.renderer.rendertype.RenderType

/**
 * 世界面板的半透明純色底色。
 *
 * 只做深度測試、不寫入深度：面板由 [WorldPanelDeferral] 等整個世界畫完才畫，後方的實體、半透明方塊與雲都已經畫好，
 * 能透過底色看到。前方的東西照常擋住面板。
 */
internal object WorldPanelRenderType {
    /** 面板底色的四邊形使用的繪製圖層。 */
    val layer: RenderType = RenderType.create(
        "mahjongcraft_world_panel",
        RenderSetup.builder(MahjongRenderPipelines.POSITION_COLOR_TRANSLUCENT_NO_DEPTH_WRITE).createRenderSetup(),
    )
}

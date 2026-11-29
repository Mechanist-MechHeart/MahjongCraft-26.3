package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.client.render

import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.texturedQuadRenderType
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.resources.Identifier
import java.util.concurrent.ConcurrentHashMap

/** 中央結算面板的牌面材質層。正常測試深度，與排行榜背景採相同的世界空間規則。 */
internal object ExhaustiveDrawSettlementTileFaceRenderType {
    private val layers = ConcurrentHashMap<Identifier, RenderType>()

    /**
     * 取得指定牌面材質的 full-bright 半透明層。同一材質只建立一次。
     *
     * @param texture 牌面貼圖識別碼。
     * @return 對應貼圖的 render layer。
     */
    fun get(texture: Identifier): RenderType = layers.computeIfAbsent(texture, ::create)

    /**
     * 建立單一貼圖的 render layer。
     *
     * @param texture 此層使用的牌面貼圖。
     * @return 使用此貼圖設定的 render layer。
     */
    private fun create(texture: Identifier): RenderType = texturedQuadRenderType("mahjongcraft_exhaustive_draw_settlement_tile_face", texture)
}

package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.client.render

import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.texturedQuadRenderType
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.resources.Identifier
import java.util.concurrent.ConcurrentHashMap

/**
 * 供 showcase 標題圖片使用的無方向光透明層。
 *
 * 26.3 以固定管線取代舊版的 render state 組合，這裡沿用以原版世界文字管線為底的著色器（不讀法線，
 * 由 full-bright 頂點資料保持圖片原色），並保留透明混合。
 */
internal object WinCelebrationTitleRenderType {
    /** 以貼圖識別碼為鍵的 render layer 快取。 */
    private val layers = ConcurrentHashMap<Identifier, RenderType>()

    /**
     * 取得或建立指定貼圖共用的標題 render layer。
     *
     * @param texture 標題圖片的資源識別碼。
     * @return 對應的快取 render layer。
     */
    fun get(texture: Identifier): RenderType = layers.computeIfAbsent(texture, ::create)

    /**
     * 建立供該標題貼圖使用的透明、無方向光 render layer。
     *
     * @param texture 標題圖片的資源識別碼。
     * @return 啟用透明混合的 render layer。
     */
    private fun create(texture: Identifier): RenderType = texturedQuadRenderType("mahjongcraft_win_celebration_title", texture)
}

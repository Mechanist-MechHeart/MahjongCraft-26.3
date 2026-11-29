package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.client.render

import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.MultiBufferSource
import com.mojang.blaze3d.vertex.PoseStack
import org.joml.Matrix3f
import org.joml.Matrix4f

/**
 * 世界中的面板繪製入口。
 *
 * 舊版會把面板延到「整個世界畫完」再依離鏡頭距離由遠到近畫，避免後方較晚繪製的實體蓋住面板。
 * 26.3 的世界幾何改成先收集提交節點、再由原版依圖層排序繪製，這個時間點與排序都由原版決定，
 * 因此這裡改成直接畫，並由 [StagedMultiBufferSource] 把頂點交給提交收集器。
 *
 * 已知差異：同一批提交內較晚送出的實體仍可能蓋住面板，與舊版「一律最後畫」不同。
 */
internal object WorldPanelDeferral {
    /**
     * 畫一個面板。
     *
     * @param matrices 面板位置的座標轉換。
     * @param consumers 繪製緩衝來源。
     * @param panel 以指定的座標轉換與繪製緩衝畫出整個面板。
     */
    fun draw(matrices: PoseStack, consumers: MultiBufferSource, panel: (PoseStack, MultiBufferSource) -> Unit) {
        panel(matrices, consumers)
    }

    /**
     * 以鏡頭為原點、鏡頭轉向為座標軸的座標轉換。
     *
     * - 鏡頭的轉向依 Minecraft 版本，放在實體的座標轉換，或繪製狀態的模型檢視矩陣。
     * - 兩者相乘後，不論哪一種都得到完整的轉換。
     *
     * @param modelView 繪製狀態目前的模型檢視矩陣。
     * @param pose 面板位置的座標轉換。
     * @param normal 面板位置的法向量轉換。
     * @return 新的座標轉換與法向量轉換。不改動傳入的矩陣。
     */
    internal fun cameraSpaceTransform(modelView: Matrix4f, pose: Matrix4f, normal: Matrix3f): Pair<Matrix4f, Matrix3f> = Matrix4f(modelView).mul(pose) to Matrix3f().set(modelView).mul(normal)
}

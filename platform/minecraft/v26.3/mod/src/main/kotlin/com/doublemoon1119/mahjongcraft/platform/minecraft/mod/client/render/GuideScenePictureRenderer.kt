package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.client.render

import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.client.guide.scene.GuideScenePainter
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.client.guide.scene.GuideSceneRenderState
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer
import net.minecraft.client.renderer.SubmitNodeCollector

/**
 * 把手冊 3D 場景畫進離屏貼圖的繪製器。
 *
 * 26.3 的 GUI 只剩 2D 姿態堆疊，3D 場景只能先畫進貼圖再貼回畫面。Fabric 的
 * `PictureInPictureRendererRegistry` 在用戶端初始化時登記這個繪製器，GUI 端只要把
 * [GuideSceneRenderState] 加進畫面狀態就會被畫出來。
 */
internal class GuideScenePictureRenderer : PictureInPictureRenderer<GuideSceneRenderState>() {
    override fun getRenderStateClass(): Class<GuideSceneRenderState> = GuideSceneRenderState::class.java

    override fun getTextureLabel(): String = "guide_scene"

    /** 貼圖原點放在左下角，場景座標因此直接沿用畫面座標。 */
    override fun getTranslateY(height: Int, guiScale: Int): Float = height.toFloat()

    override fun renderToTexture(state: GuideSceneRenderState, poseStack: PoseStack, submitNodeCollector: SubmitNodeCollector) {
        // 基礎類別把原點放在貼圖底部的中央；先移回左上角，場景座標才能直接用畫面座標。
        poseStack.translate(-(state.x1() - state.x0()) / 2.0f, -(state.y1() - state.y0()).toFloat(), 0f)
        GuideScenePainter.paint(state, poseStack, submitNodeCollector)
    }
}

package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.client.guide.scene

import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.client.render.MahjongTileItemRenderer
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.StagedMultiBufferSource
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.addVertex
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.setColor
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.setNormal
import com.doublemoon1119.mahjongcraft.platform.minecraft.tile.BuiltInMinecraftTileAppearances
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.client.renderer.state.level.CameraRenderState
import net.minecraft.util.LightCoordsUtil
import net.minecraft.world.entity.Entity
import net.minecraft.world.item.ItemDisplayContext
import org.joml.Matrix4f
import org.joml.Vector3f

/**
 * 手冊 3D 場景的實際繪製。
 *
 * 26.3 的 GUI 沒有 3D 姿態堆疊，場景改由 `GuideScenePictureRenderer` 畫進離屏貼圖；
 * 這裡把方塊、角色與牌交給遊戲自己的繪製器，全部經提交節點送出。
 *
 * 已知差異：牌桌方塊以純色立方體代替各自的方塊模型，胡牌特效與牌的外框尚未接上。
 */
internal object GuideScenePainter {
    /** 牌桌方塊的顏色。 */
    private val TABLE_BLOCK_COLOR: Int = 0xFF8B6B43.toInt()

    /** 方塊側面的亮度倍率，讓立方體看得出立體感。 */
    private const val TABLE_BLOCK_SHADE = 0.75f

    /**
     * 把整個場景畫進目前的提交收集器。
     *
     * @param state 這一幀的場景狀態。
     * @param poseStack 目前的座標轉換。
     * @param collector 提交收集器。
     */
    fun paint(state: GuideSceneRenderState, poseStack: PoseStack, collector: SubmitNodeCollector) {
        val scene = state.scene
        val consumers = StagedMultiBufferSource(collector, poseStack)
        val dispatcher = Minecraft.getInstance().entityRenderDispatcher
        val camera = CameraRenderState()

        poseStack.pushPose()
        try {
            poseStack.translate(state.centerX, state.centerY, 0.0)
            // 上下翻轉只套用在位置；法線只受視角旋轉影響。
            poseStack.scale(state.scale.toFloat(), -state.scale.toFloat(), state.scale.toFloat())
            poseStack.translate(-state.boundsCenterX, -state.boundsCenterY, 0f)
            poseStack.mulPose(Matrix4f(state.rotation))

            scene.blocks.forEach { block ->
                poseStack.pushPose()
                poseStack.translate(block.position.x.toFloat(), block.position.y.toFloat(), block.position.z.toFloat())
                drawBlockCuboid(poseStack, consumers)
                poseStack.popPose()
            }

            state.figureEntity?.let { entity ->
                scene.figures.forEach { figure ->
                    entity.faceAssetKey = figure.faceAssetKey
                    submitEntity(poseStack, collector, dispatcher, camera, state.partialTick, entity, figure.x, figure.y, figure.z, figure.yaw)
                }
            }
            scene.entities.forEach { entry ->
                submitEntity(poseStack, collector, dispatcher, camera, state.partialTick, entry.entity, entry.x, entry.y, entry.z, entry.yaw)
            }
            scene.tiles.forEach { tile -> drawTile(poseStack, consumers, tile) }
            state.roundInfoEntity?.let { entity ->
                scene.roundInfo?.let { info ->
                    entity.lines = info.lines
                    submitEntity(poseStack, collector, dispatcher, camera, state.partialTick, entity, info.x, info.y, info.z, 0f)
                }
            }
            state.playerInfoEntity?.let { entity ->
                scene.playerInfo?.let { info ->
                    entity.players = info.players
                    entity.dealerPlayerId = info.dealerPlayerId
                    submitEntity(poseStack, collector, dispatcher, camera, state.partialTick, entity, info.x, info.y, info.z, 0f)
                }
            }
        } finally {
            consumers.flush()
            poseStack.popPose()
        }
    }

    /**
     * 把一個實體交給原版繪製器。
     *
     * @param poseStack 目前的座標轉換。
     * @param collector 提交收集器。
     * @param dispatcher 實體繪製器。
     * @param camera 相機狀態。
     * @param partialTick 這一幀的 tick 進度。
     * @param entity 要畫的實體。
     * @param x 實體的 X 座標。
     * @param y 實體的 Y 座標。
     * @param z 實體的 Z 座標。
     * @param yaw 實體的水平朝向。
     */
    @Suppress("LongParameterList")
    private fun submitEntity(
        poseStack: PoseStack,
        collector: SubmitNodeCollector,
        dispatcher: net.minecraft.client.renderer.entity.EntityRenderDispatcher,
        camera: CameraRenderState,
        partialTick: Float,
        entity: Entity,
        x: Double,
        y: Double,
        z: Double,
        yaw: Float,
    ) {
        entity.setPos(x, y, z)
        entity.setYRot(yaw)
        entity.yRotO = yaw
        val renderState = dispatcher.getRenderer(entity).createRenderState(entity, partialTick)
        dispatcher.submit(renderState, camera, x, y, z, poseStack, collector)
    }

    /**
     * 畫一個代表牌桌的方塊。
     *
     * @param poseStack 目前的座標轉換。
     * @param consumers 頂點緩衝。
     */
    private fun drawBlockCuboid(poseStack: PoseStack, consumers: StagedMultiBufferSource) {
        val entry = poseStack.last()
        val buffer = consumers.getBuffer(RenderTypes.debugQuads())
        CUBE_FACES.forEachIndexed { faceIndex, corners ->
            val shade = if (faceIndex < 2) 1f else TABLE_BLOCK_SHADE
            val color = shadeColor(TABLE_BLOCK_COLOR, shade)
            corners.forEach { corner ->
                buffer.addVertex(entry.pose(), corner.x, corner.y, corner.z).setColor(color).setNormal(0f, 1f, 0f)
            }
        }
    }

    /**
     * 把顏色乘上一個亮度。
     *
     * @param color 原始顏色。
     * @param shade 亮度倍率。
     * @return 調整後的顏色。
     */
    private fun shadeColor(color: Int, shade: Float): Int {
        val alpha = color ushr 24 and 0xFF
        val red = ((color shr 16 and 0xFF) * shade).toInt().coerceIn(0, 255)
        val green = ((color shr 8 and 0xFF) * shade).toInt().coerceIn(0, 255)
        val blue = ((color and 0xFF) * shade).toInt().coerceIn(0, 255)
        return (alpha shl 24) or (red shl 16) or (green shl 8) or blue
    }

    /**
     * 畫一張麻將牌。
     *
     * @param poseStack 目前的座標轉換。
     * @param consumers 頂點緩衝。
     * @param tile 要畫的牌。
     */
    private fun drawTile(poseStack: PoseStack, consumers: StagedMultiBufferSource, tile: GuideSceneTile) {
        val assetKey = tile.assetKey ?: return
        poseStack.pushPose()
        poseStack.translate(tile.x, tile.y, tile.z)
        poseStack.mulPose(Matrix4f().rotateY(Math.toRadians(tile.yaw.toDouble()).toFloat()))
        MahjongTileItemRenderer.renderWithAppearance(
            appearanceId = BuiltInMinecraftTileAppearances.DEFAULT.id,
            assetKey = assetKey,
            mode = ItemDisplayContext.HEAD,
            matrices = poseStack,
            vertexConsumers = consumers,
            light = LightCoordsUtil.FULL_BRIGHT,
            overlay = 0,
        )
        poseStack.popPose()
    }

    /** 單位立方體的六個面。 */
    private val CUBE_FACES: List<List<Vector3f>> = run {
        fun v(x: Float, y: Float, z: Float) = Vector3f(x, y, z)
        listOf(
            listOf(v(0f, 1f, 0f), v(0f, 1f, 1f), v(1f, 1f, 1f), v(1f, 1f, 0f)),
            listOf(v(0f, 0f, 1f), v(0f, 0f, 0f), v(1f, 0f, 0f), v(1f, 0f, 1f)),
            listOf(v(0f, 1f, 0f), v(1f, 1f, 0f), v(1f, 0f, 0f), v(0f, 0f, 0f)),
            listOf(v(1f, 1f, 1f), v(0f, 1f, 1f), v(0f, 0f, 1f), v(1f, 0f, 1f)),
            listOf(v(1f, 1f, 0f), v(1f, 1f, 1f), v(1f, 0f, 1f), v(1f, 0f, 0f)),
            listOf(v(0f, 1f, 1f), v(0f, 1f, 0f), v(0f, 0f, 0f), v(0f, 0f, 1f)),
        )
    }
}

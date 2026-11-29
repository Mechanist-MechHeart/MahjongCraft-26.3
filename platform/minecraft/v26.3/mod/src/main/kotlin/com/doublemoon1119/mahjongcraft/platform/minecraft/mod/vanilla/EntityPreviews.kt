package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.inventory.InventoryScreen
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import org.joml.Quaternionf
import org.joml.Vector3f
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.roundToInt

/** 原版預覽以滑鼠位移換算視線角度時使用的除數。 */
private const val LOOK_DISTANCE = 40.0

/** 原版預覽把視線角度放大成模型轉動角度時使用的倍率。 */
private const val LOOK_ANGLE_SCALE = 20.0f

/** 角度換算弧度用的比例。 */
private const val DEGREES_TO_RADIANS = (Math.PI / 180.0).toFloat()

/**
 * 以原版物品欄預覽的方式畫出生物，讓它的頭與身體朝向指定方向。
 *
 * 26.3 的 GUI 不再提供 3D 姿態堆疊，實體預覽改由 `GuiGraphicsExtractor` 內部畫進離屏貼圖，
 * 這裡直接轉呼叫原版入口。
 *
 * @param context 繪製環境。
 * @param centerX 生物中心的水平位置。
 * @param feetY 生物腳底的垂直位置。
 * @param scale 縮放倍率。
 * @param lookX 視線方向相對於生物中心的水平位移。
 * @param lookY 視線方向相對於生物中心的垂直位移。
 * @param entity 要畫的生物。
 */
fun renderEntityFollowingLook(
    context: GuiGraphicsExtractor,
    centerX: Int,
    feetY: Int,
    scale: Int,
    lookX: Float,
    lookY: Float,
    entity: LivingEntity,
) {
    val height = entity.bbHeight * scale
    val boxCenterY = (feetY - height / 2).roundToInt()
    val halfExtent = ceil(height).toInt()
    val boxTop = boxCenterY - halfExtent
    // 原版以裁切框中心減去滑鼠位置作為視線位移，因此把位移換回滑鼠位置。
    InventoryScreen.extractEntityInInventoryFollowsMouse(
        context,
        centerX - halfExtent,
        boxTop,
        centerX + halfExtent,
        boxTop + 2 * halfExtent,
        scale,
        0f,
        centerX - lookX,
        boxCenterY - lookY,
        entity,
    )
}

/**
 * 依原版物品欄預覽的版面畫出任意實體，供原版入口不接受的非生物使用。
 *
 * 26.3 的物品欄預覽是「抽 render state → 交給 GUI 離屏繪製」，因此這裡先向 entity 的渲染器抽一份
 * render state，再把模型旋轉與視線角度一起交給 [GuiGraphicsExtractor.entity]。
 *
 * @param context 繪製環境。
 * @param centerX 實體中心的水平位置。
 * @param feetY 實體腳底的垂直位置。
 * @param scale 縮放倍率。
 * @param lookX 視線方向相對於中心的水平位移。
 * @param lookY 視線方向相對於中心的垂直位移。
 * @param entity 要畫的實體。
 * @param partialTick 本幀的 tick 進度。
 */
fun renderEntityLikeInventory(
    context: GuiGraphicsExtractor,
    centerX: Int,
    feetY: Int,
    scale: Int,
    lookX: Float,
    lookY: Float,
    entity: Entity,
    partialTick: Float,
) {
    val client = Minecraft.getInstance()
    val renderer = client.entityRenderDispatcher.getRenderer(entity)
    val renderState = renderer.createRenderState(entity, partialTick)
    renderState.shadowPieces.clear()
    renderState.outlineColor = 0

    val height = entity.bbHeight * scale
    val boxCenterY = (feetY - height / 2).roundToInt()
    val halfExtent = ceil(height).toInt()
    val boxTop = boxCenterY - halfExtent

    val pitchRadians = atan(lookY / LOOK_DISTANCE).toFloat() * LOOK_ANGLE_SCALE * DEGREES_TO_RADIANS
    val cameraAngle = Quaternionf().rotateX(pitchRadians)
    val rotation = Quaternionf().rotateZ(Math.PI.toFloat()).mul(Quaternionf().rotateX(pitchRadians))

    context.entity(
        renderState,
        scale.toFloat(),
        Vector3f(0f, renderState.boundingBoxHeight / 2f, 0f),
        rotation,
        cameraAngle,
        centerX - halfExtent,
        boxTop,
        centerX + halfExtent,
        boxTop + 2 * halfExtent,
    )
}

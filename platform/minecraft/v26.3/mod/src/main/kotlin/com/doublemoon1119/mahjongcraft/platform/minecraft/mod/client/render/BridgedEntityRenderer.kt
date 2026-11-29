package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.client.render

import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.MultiBufferSource
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.StagedMultiBufferSource
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.entity.EntityRenderer
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.state.EntityRenderState
import net.minecraft.client.renderer.state.level.CameraRenderState
import net.minecraft.resources.Identifier
import net.minecraft.util.Mth
import net.minecraft.world.entity.Entity
import net.minecraft.world.phys.AABB

/**
 * 26.3 的實體渲染器改成「先抽狀態、後提交」：`createRenderState` + `extractRenderState` + `submit`。
 *
 * 本模組的渲染程式大量依賴 entity 本身（動畫佇列、時間軸、綁定狀態…），全部改成狀態快照會是另一輪大改。
 * 這個基礎類別因此先把 entity 與幾個每幀算好的數值（yaw、tick 進度、光照座標）暫存在 render state 裡，
 * 讓既有的 `render(entity, …)` 邏輯原封不動搬進 [renderEntity]。
 *
 * 已知限制：render state 持有 entity 參照，若提交被延後到下一幀，entity 的即時狀態可能已經改變。
 * 之後要收斂成真正的狀態快照時，把 [RenderState] 的欄位一項項補齊即可。
 *
 * @param context Minecraft renderer factory 提供的 client context。
 */
abstract class BridgedEntityRenderer<T : Entity>(
    context: EntityRendererProvider.Context,
) : EntityRenderer<T, BridgedEntityRenderer.RenderState<T>>(context) {

    /** 這一幀要用的 entity 與預先算好的數值。 */
    class RenderState<T : Entity> : EntityRenderState() {
        /** 這次繪製的 entity；只在同一幀的 [submit] 內有效。 */
        var entity: T? = null

        /** 插值後的 body yaw，對應舊版 `render` 的 `yaw` 參數。 */
        var renderYaw: Float = 0f

        /** 這一幀的 tick 進度，對應舊版 `render` 的 `tickDelta` 參數。 */
        var partialTick: Float = 0f
    }

    final override fun createRenderState(): RenderState<T> = RenderState()

    override fun extractRenderState(entity: T, state: RenderState<T>, partialTick: Float) {
        super.extractRenderState(entity, state, partialTick)
        state.entity = entity
        state.partialTick = partialTick
        state.renderYaw = Mth.rotLerp(partialTick, entity.yRotO, entity.yRot)
        state.lightCoords = getPackedLightCoords(entity, partialTick)
    }

    final override fun submit(
        state: RenderState<T>,
        poseStack: PoseStack,
        collector: SubmitNodeCollector,
        camera: CameraRenderState,
    ) {
        val entity = state.entity ?: return
        val consumers = StagedMultiBufferSource(collector, poseStack)
        renderEntity(entity, state, poseStack, consumers, state.lightCoords)
        consumers.flush()
        super.submit(state, poseStack, collector, camera)
    }

    /**
     * 把這個 entity 畫出來。等同舊版 `render(entity, yaw, tickDelta, poseStack, consumers, light)`，
     * 其中 `yaw`／`tickDelta` 改從 [state] 取。
     *
     * @param entity 這次繪製的 entity。
     * @param state 這一幀的狀態快照。
     * @param poseStack 世界座標轉換。
     * @param consumers 舊式頂點入口，內容由 [StagedMultiBufferSource] 統一提交。
     * @param light 打包後的光照座標。
     */
    protected abstract fun renderEntity(
        entity: T,
        state: RenderState<T>,
        matrices: PoseStack,
        vertexConsumers: MultiBufferSource,
        light: Int,
    )

    fun textureOf(state: RenderState<T>): Identifier {
        val entity = state.entity
        return if (entity == null) EMPTY_TEXTURE else textureLocation(entity)
    }

    /**
     * 這個 entity 使用的貼圖。舊版 `getTextureLocation(entity)` 的替代。
     *
     * @param entity 要繪製的 entity。
     * @return 貼圖識別碼。
     */
    protected open fun textureLocation(entity: T): Identifier = EMPTY_TEXTURE

    /**
     * 放寬裁剪用的範圍。
     *
     * 26.3 的裁剪範圍改由繪製器決定，實體端不再有 `getBoundingBoxForCulling`。
     *
     * @param entity 要畫的實體。
     * @param base 繪製器預設算出的範圍。
     * @return 實際使用的裁剪範圍。
     */
    protected open fun cullingBox(entity: T, base: AABB): AABB = base

    override fun getBoundingBoxForCulling(entity: T, partialTicks: Float): AABB = cullingBox(entity, super.getBoundingBoxForCulling(entity, partialTicks))

    /** 這些 entity 不一定有材質，統一用一個不會被取樣的空貼圖滿足原版契約。 */
    private companion object {
        /** 不會實際取樣的空材質 ID。 */
        val EMPTY_TEXTURE: Identifier =
            Identifier.parse("mahjongcraft:textures/empty.png")
    }
}

package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.client.render

import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.entity.TablePropTileEntity
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.BLOCK_ATLAS_TEXTURE
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.MultiBufferSource
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.applyRotation
import com.doublemoon1119.mahjongcraft.platform.minecraft.tile.MahjongTileDimensions
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.resources.Identifier
import net.minecraft.world.item.ItemDisplayContext

/**
 * 使用標準麻將牌模型繪製公開展示副本，不查詢私人手牌或正式牌張的可見性索引。
 *
 * @param context 原生 renderer 建立情境。
 * @property tileFaceRenderer 共用的牌面輔助標籤繪製器。
 */
class TablePropTileEntityRenderer(
    context: EntityRendererProvider.Context,
    private val tileFaceRenderer: MahjongTileFaceRenderer,
) : BridgedEntityRenderer<TablePropTileEntity>(context) {
    /**
     * 將公開副本平放在平台分配的位置，沿用規則指定的整套牌組外觀。
     *
     * @param entity 公開展示實體。
     * @param yaw 原生插值朝向。
     * @param tickDelta 本幀 tick 進度。
     * @param matrices 模型矩陣。
     * @param vertexConsumers 頂點緩衝來源。
     * @param light 世界光照。
     */
    override fun renderEntity(
        entity: TablePropTileEntity,
        state: RenderState<TablePropTileEntity>,
        matrices: PoseStack,
        vertexConsumers: MultiBufferSource,
        light: Int,
    ) {
        val yaw = state.renderYaw
        val tickDelta = state.partialTick
        if (entity.isInvisible) return
        matrices.pushPose()
        matrices.applyRotation(Axis.YP.rotationDegrees(-entity.yRot + 180f))
        matrices.applyRotation(Axis.XP.rotationDegrees(90f))
        matrices.translate(0.0, 0.0, -MahjongTileDimensions.TILE_DEPTH / 2)
        MahjongTileItemRenderer.renderWithAppearance(
            appearanceId = entity.appearanceId,
            assetKey = entity.assetKey,
            mode = ItemDisplayContext.HEAD,
            matrices = matrices,
            vertexConsumers = vertexConsumers,
            light = light,
            overlay = OverlayTexture.NO_OVERLAY,
        )
        tileFaceRenderer.renderModelLabels(entity.assetKey, matrices, vertexConsumers, light)
        matrices.popPose()
    }

    /**
     * 材質由牌面模型自行選取，不使用單一實體貼圖。
     *
     * @param entity 要繪製的展示實體。
     * @return 牌面模型使用的方塊材質圖集。
     */
    override fun textureLocation(entity: TablePropTileEntity): Identifier = BLOCK_ATLAS_TEXTURE
}

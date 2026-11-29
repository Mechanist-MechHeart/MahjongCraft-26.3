package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.client.render

import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.entity.MahjongSoundTimelineEntity
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.MultiBufferSource
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.resourceId
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.resources.Identifier

/**
 * 無形聲音時間線的空 renderer。
 *
 * @param context Minecraft renderer factory 提供的 client context。
 */
class MahjongSoundTimelineEntityRenderer(
    context: EntityRendererProvider.Context,
) : BridgedEntityRenderer<MahjongSoundTimelineEntity>(context) {
    /** 這個實體不畫任何東西。 */
    override fun renderEntity(entity: MahjongSoundTimelineEntity, state: RenderState<MahjongSoundTimelineEntity>, matrices: PoseStack, vertexConsumers: MultiBufferSource, light: Int) = Unit

    /** 此 entity 不會繪製材質。回傳固定空材質 ID 以滿足 renderer 契約。 */
    override fun textureLocation(entity: MahjongSoundTimelineEntity): Identifier = EMPTY_TEXTURE

    /** 固定參數。 */
    private companion object {
        /** 不會實際取樣的空材質 ID。 */
        private val EMPTY_TEXTURE = resourceId("mahjongcraft", "textures/empty.png")
    }
}

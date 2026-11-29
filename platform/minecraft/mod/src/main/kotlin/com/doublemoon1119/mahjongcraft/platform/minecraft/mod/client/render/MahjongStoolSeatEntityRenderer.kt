package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.client.render

import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.entity.MahjongStoolSeatEntity
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.MultiBufferSource
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.resourceId
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.resources.Identifier

/**
 * 麻將凳隱形座位的空 renderer。
 *
 * @param context Minecraft renderer factory 提供的 client context。
 */
class MahjongStoolSeatEntityRenderer(
    context: EntityRendererProvider.Context,
) : BridgedEntityRenderer<MahjongStoolSeatEntity>(context) {
    /** 這個實體不畫任何東西。 */
    override fun renderEntity(entity: MahjongStoolSeatEntity, state: RenderState<MahjongStoolSeatEntity>, matrices: PoseStack, vertexConsumers: MultiBufferSource, light: Int) = Unit

    /** 座位不會繪製材質。回傳固定空材質 ID 以滿足 renderer 契約。 */
    override fun textureLocation(entity: MahjongStoolSeatEntity): Identifier = EMPTY_TEXTURE

    /** 固定參數。 */
    private companion object {
        /** 不會實際取樣的空材質 ID。 */
        private val EMPTY_TEXTURE = resourceId("mahjongcraft", "textures/empty.png")
    }
}

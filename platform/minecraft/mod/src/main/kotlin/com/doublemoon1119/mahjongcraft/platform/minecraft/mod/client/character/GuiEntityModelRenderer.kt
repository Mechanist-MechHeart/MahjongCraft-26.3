package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.client.character

import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.framePartialTick
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.renderEntityFollowingLook
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.renderEntityLikeInventory
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player

/**
 * 房間模型沿用玩家的預覽版面。生物使用原版入口，其他實體依各版本原版物品欄的步驟繪製。
 *
 * 26.3 的 GUI 不能再自己操作 3D 姿態堆疊，改走 `GuiGraphicsExtractor` 的實體預覽：
 * 生物交給原版 [net.minecraft.client.gui.screens.inventory.InventoryScreen] 的預覽入口，
 * 非生物則自行抽 render state 後送給 GUI，由原版把模型畫進離屏貼圖再貼回畫面。
 */
internal object GuiEntityModelRenderer {
    /**
     * 依卡片原有基線與游標偏移繪製。
     *
     * @param entity 已載入的本人或獨立預覽模型。
     * @param context GUI 繪製上下文。
     * @param area 卡片上畫人物的範圍與放大倍數。
     * @param mouseX 游標水平位置。
     * @param mouseY 游標垂直位置。
     * @return 尺寸有效並完成繪製時為 true。
     */
    fun render(entity: Entity, context: GuiGraphicsExtractor, area: RoomFigureArea, mouseX: Int, mouseY: Int): Boolean {
        if (area.width <= 0 || !entity.bbHeight.isFinite() || !entity.bbWidth.isFinite() || entity.bbHeight <= 0f || entity.bbWidth <= 0f || entity.bbHeight > 128f || entity.bbWidth > 128f) return false
        val view = RoomModelPreviewLayout.forCard(area, mouseX, mouseY)
        val scale = if (entity is Player) view.scale else (view.scale * minOf(1f, RoomFigureArea.MODEL_EXTENT / maxOf(entity.bbHeight, entity.bbWidth))).toInt().coerceAtLeast(1)
        if (entity is LivingEntity) {
            renderEntityFollowingLook(context, view.centerX, view.feetY, scale, view.lookX, view.lookY, entity)
        } else {
            renderEntityLikeInventory(
                context = context,
                centerX = view.centerX,
                feetY = view.feetY,
                scale = scale,
                lookX = view.lookX,
                lookY = view.lookY,
                entity = entity,
                partialTick = Minecraft.getInstance().framePartialTick,
            )
        }
        return true
    }
}

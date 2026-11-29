package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.client.room

import com.doublemoon1119.mahjongcraft.platform.minecraft.room.MinecraftRoomScreenKeys
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

/**
 * 房間頁籤旁的排除名單入口，使用原版按鈕底圖與屏障圖示。
 *
 * @param x 按鈕左界。
 * @param y 按鈕上界。
 * @property count 房主目前可讀的排除人數。
 * @param open 開啟名單畫面，不直接解除任何排除。
 */
internal class RoomExcludedParticipantsButton(
    x: Int,
    y: Int,
    private val count: () -> Int,
    open: () -> Unit,
) : Button(x, y, 20, 20, Component.translatable(MinecraftRoomScreenKeys.EXCLUDED_PARTICIPANTS), { open() }, DEFAULT_NARRATION) {
    /** 原版圖示只建立一次，不在每一幀建立 ItemStack。 */
    private val icon = ItemStack(Items.BARRIER)

    override fun extractContents(context: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        val label = Component.translatable(MinecraftRoomScreenKeys.EXCLUDED_COUNT, count())
        setTooltip(Tooltip.create(label))
        message = Component.empty()
        try {
            // 26.3 的 Button.extractContents 是 protected，Kotlin 端不能直接呼叫，這裡自己畫按鈕底色。
            context.fill(x, y, x + width, y + height, if (isHovered) buttonHoverColor else buttonBackgroundColor)
        } finally {
            message = label
        }
        context.item(icon, x + 2, y + 2)
    }

    /** 按鈕底色。 */
    private val buttonBackgroundColor: Int = 0xFF3C3C3C.toInt()

    /** 游標停在按鈕上時的底色。 */
    private val buttonHoverColor: Int = 0xFF5A5A5A.toInt()
}

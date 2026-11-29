package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.client.gui

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.Button
import net.minecraft.network.chat.Component

/**
 * 麻將畫面共用的按鈕基底。
 *
 * 26.3 的 `AbstractWidget` 自己就管提示框（`setTooltip`／`extractTooltipForNextRenderPass`），
 * 因此這裡只保留「畫出按鈕內容」這個覆寫點，不再自行保存與排程提示框。
 *
 * @param x 按鈕左界。
 * @param y 按鈕上界。
 * @param width 按鈕寬度。
 * @param height 按鈕高度。
 * @param message 按鈕文字。
 * @param onPress 按下按鈕時執行的動作。
 * @param narration 產生旁白文字的方式。
 */
internal abstract class MahjongButton(
    x: Int,
    y: Int,
    width: Int,
    height: Int,
    message: Component,
    onPress: OnPress,
    narration: CreateNarration,
) : Button(x, y, width, height, message, onPress, narration) {
    /**
     * 畫出按鈕。預設畫原版按鈕。
     *
     * @param context 繪製環境。
     * @param mouseX 滑鼠 X 座標。
     * @param mouseY 滑鼠 Y 座標。
     * @param delta 這一幀在目前遊戲刻中的進度。
     */
    protected open fun renderContents(context: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        // AbstractButton.extractContents 是抽象成員，這裡不呼叫父類別實作。
    }

    final override fun extractContents(context: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        renderContents(context, mouseX, mouseY, delta)
    }
}

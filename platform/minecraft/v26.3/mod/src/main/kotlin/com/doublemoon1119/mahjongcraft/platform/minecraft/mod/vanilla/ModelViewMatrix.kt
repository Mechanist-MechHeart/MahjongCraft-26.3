package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla

/**
 * 繪製狀態的模型檢視矩陣。
 *
 * 26.3 拿掉了 `RenderSystem` 的模型檢視矩陣堆疊，繪製一律由姿態堆疊與提交節點決定，
 * 因此這些呼叫保留為空實作，讓共用程式碼不必分版本改寫。
 */
object ModelViewMatrix {
    /** 保存目前的矩陣。26.3 沒有全域模型檢視矩陣，這裡沒有作用。 */
    fun push() = Unit

    /** 還原最近一次 [push] 保存的矩陣。26.3 沒有全域模型檢視矩陣，這裡沒有作用。 */
    fun pop() = Unit

    /** 把目前的矩陣設為單位矩陣。26.3 沒有全域模型檢視矩陣，這裡沒有作用。 */
    fun setIdentity() = Unit

    /** 把目前的矩陣套用到之後的繪製。26.3 沒有全域模型檢視矩陣，這裡沒有作用。 */
    fun apply() = Unit
}

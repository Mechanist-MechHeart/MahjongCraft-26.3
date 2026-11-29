package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla

import net.minecraft.nbt.CompoundTag
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput

/**
 * 26.3 的 entity 存檔改走 [ValueInput]／[ValueOutput]，不再直接給一個 [CompoundTag]。
 *
 * 本模組的存檔邏輯大量集中在各種 `...Nbt` 輔助物件上（都吃 [CompoundTag]），因此在 entity
 * 邊界把整包資料摺疊成單一個 tag：寫入時存到 [SAVED_DATA_KEY] 底下，讀取時再展開。
 * 這樣輔助物件不必改寫，欄位名稱也維持原樣。
 */
private const val SAVED_DATA_KEY: String = "MahjongCraftData"

/** 讀取本模組寫入的整包存檔資料；沒有資料時回傳空的 tag。 */
fun ValueInput.savedData(): CompoundTag = read(SAVED_DATA_KEY, CompoundTag.CODEC).orElseGet { CompoundTag() }

/** 寫入本模組的整包存檔資料。 */
fun ValueOutput.storeSavedData(tag: CompoundTag) {
    store(SAVED_DATA_KEY, CompoundTag.CODEC, tag)
}

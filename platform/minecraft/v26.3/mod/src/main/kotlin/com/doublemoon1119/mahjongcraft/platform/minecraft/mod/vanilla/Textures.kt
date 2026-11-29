package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla

import net.minecraft.resources.Identifier

/**
 * 方塊材質圖集的位置。
 *
 * 26.3 把 `TextureAtlas.LOCATION_BLOCKS` 標為棄用，但沒有提供替代常數，
 * 因此這裡自己宣告一次，避免到處引用棄用欄位。
 */
val BLOCK_ATLAS_TEXTURE: Identifier = Identifier.withDefaultNamespace("textures/atlas/blocks.png")

package com.doublemoon1119.mahjongcraft.platform.fabric.loader

import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.loader.ClientRegistrar
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.loader.ItemProperty
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.loader.ItemStackRenderer
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.loader.ItemTint
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.loader.ModelLoading
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.logging.mahjongCraftLogger
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.resources.Identifier
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.item.Item

/**
 * 以 Fabric API 實作 [ClientRegistrar]：呼叫當下就完成登記。
 *
 * 26.3 移除了 `BuiltinItemRendererRegistry` 與舊的模型載入 API，物品改由 `Items` 的模型定義
 * （`assets/<ns>/items/<item>.json`）搭配 `ItemModel`／`SpecialModelRenderer` 決定外觀。
 * 這個版本先把「以程式繪製物品」與「模型載入外掛」登記成空實作，
 * 物品外觀改用一般的模型定義；詳見 `docs/temp/port-26.3-status.md`。
 */
object FabricClientRegistrar : ClientRegistrar {
    private val logger = mahjongCraftLogger(FabricClientRegistrar::class)

    // 26.3 的 Fabric API 把 EntityRendererRegistry 標為棄用，但目前沒有替代入口。
    @Suppress("DEPRECATION")
    override fun <T : Entity> registerEntityRenderer(type: EntityType<out T>, provider: EntityRendererProvider<T>) {
        EntityRendererRegistry.register(type, provider)
    }

    override fun registerItemColor(items: Collection<Item>, color: ItemTint) {
        logger.debug("Custom item tint for {} is ignored on this Minecraft version", items)
    }

    override fun registerItemProperty(item: Item, id: Identifier, property: ItemProperty) {
        logger.debug("Item model property {} for {} is ignored on this Minecraft version", id, item)
    }

    override fun registerItemRenderer(item: Item, renderer: ItemStackRenderer) {
        logger.debug(
            "Custom item renderer for {} is ignored on this Minecraft version; item models drive rendering instead",
            item,
        )
    }

    override fun <T : Any> registerModelLoading(loading: ModelLoading<T>) {
        logger.debug("Model loading plugin {} is ignored on this Minecraft version", loading)
    }
}

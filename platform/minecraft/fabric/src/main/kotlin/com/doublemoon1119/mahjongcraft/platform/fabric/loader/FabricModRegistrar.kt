package com.doublemoon1119.mahjongcraft.platform.fabric.loader

import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.loader.ModRegistrar
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.loader.RegisteredEntry
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.world.item.CreativeModeTab

/** 以 Fabric 的方式實作 [ModRegistrar]：呼叫當下就寫入登記表。 */
object FabricModRegistrar : ModRegistrar {
    override fun <R : Any, T : R> register(
        registry: ResourceKey<out Registry<R>>,
        id: Identifier,
        factory: () -> T,
    ): RegisteredEntry<T> {
        // 26.3 的登記表一律以 `Registry<?>` 儲存，這裡依呼叫端給的鍵取回同一個登記表。
        val raw: Registry<*>? = BuiltInRegistries.REGISTRY.get(registry.identifier()).orElse(null)?.value()

        @Suppress("UNCHECKED_CAST")
        val target = checkNotNull(raw as Registry<R>?) {
            "Unknown registry ${registry.identifier()}"
        }
        val value = Registry.register(target, id, factory())
        return RegisteredEntry { value }
    }

    override fun afterRegistration(action: () -> Unit) {
        action()
    }

    override fun creativeModeTabBuilder(): CreativeModeTab.Builder = FabricCreativeModeTab.builder()
}

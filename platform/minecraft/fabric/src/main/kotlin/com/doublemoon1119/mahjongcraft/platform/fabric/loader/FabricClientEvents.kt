package com.doublemoon1119.mahjongcraft.platform.fabric.loader

import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.client.render.GuideScenePictureRenderer
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.loader.ClientCommand
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.loader.ClientEvents
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.loader.HudBeforeChatHook
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.MultiBufferSource
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.StagedMultiBufferSource
import com.mojang.blaze3d.vertex.PoseStack
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.fabricmc.fabric.api.event.player.UseEntityCallback
import net.fabricmc.fabric.api.event.player.UseItemCallback
import net.fabricmc.fabric.api.resource.ResourceManagerHelper
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.client.player.LocalPlayer
import net.minecraft.resources.Identifier
import net.minecraft.server.packs.PackType
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.Entity

/** 以 Fabric API 的用戶端事件實作 [ClientEvents]。 */
object FabricClientEvents : ClientEvents {
    /** 登記手冊 3D 場景的離屏繪製器。 */
    fun registerGuideSceneRenderer() {
        PictureInPictureRendererRegistry.register { GuideScenePictureRenderer() }
    }

    override fun onRegisterClientCommand(command: ClientCommand) {
        ClientCommandRegistrationCallback.EVENT.register { dispatcher, _ ->
            dispatcher.register(command.build<FabricClientCommandSource>())
        }
    }

    override fun onClientTickEnd(listener: (Minecraft) -> Unit) {
        ClientTickEvents.END_CLIENT_TICK.register(listener)
    }

    override fun onClientJoin(listener: () -> Unit) {
        ClientPlayConnectionEvents.JOIN.register { _, _, _ -> listener() }
    }

    override fun onClientDisconnect(listener: () -> Unit) {
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> listener() }
    }

    override fun onClientEntityUnload(listener: (Entity, ClientLevel) -> Unit) {
        ClientEntityEvents.ENTITY_UNLOAD.register(listener)
    }

    /** Fabric 在伺服器與用戶端都會觸發這個事件，這裡只轉交用戶端的那一次。 */
    override fun onClientUseEntity(listener: (LocalPlayer, ClientLevel, InteractionHand, Entity) -> InteractionResult) {
        UseEntityCallback.EVENT.register { player, world, hand, entity, _ ->
            if (player is LocalPlayer && world is ClientLevel) listener(player, world, hand, entity) else InteractionResult.PASS
        }
    }

    /** Fabric 在伺服器與用戶端都會觸發這個事件，這裡只轉交用戶端的那一次。 */
    override fun onClientUseItem(listener: (LocalPlayer, ClientLevel, InteractionHand) -> InteractionResult) {
        UseItemCallback.EVENT.register { player, world, hand ->
            if (player is LocalPlayer && world is ClientLevel) listener(player, world, hand) else InteractionResult.PASS
        }
    }

    /** Fabric 以原版 `Gui.render` 繪製遊戲畫面，由共用的 mixin 經 [HudBeforeChatHook] 通知。 */
    override fun onHudRenderBeforeChat(listener: (GuiGraphicsExtractor) -> Unit) {
        HudBeforeChatHook.addListener(listener)
    }

    /** 26.3 的世界繪製改成先收集提交節點，這裡把收集器包成舊式繪製緩衝交給呼叫端。 */
    override fun onWorldCollectSubmits(listener: (PoseStack, MultiBufferSource) -> Unit) {
        LevelRenderEvents.COLLECT_SUBMITS.register { context ->
            val consumers = StagedMultiBufferSource(context.submitNodeCollector(), context.poseStack())
            listener(context.poseStack(), consumers)
            consumers.flush()
        }
    }

    // 26.3 的 Fabric API 仍以這組介面登記資源重載監聽，新版介面尚未提供等價入口。
    @Suppress("DEPRECATION")
    override fun onClientResourceReload(id: Identifier, listener: (ResourceManager) -> Unit) {
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(
            object : SimpleSynchronousResourceReloadListener {
                override fun getFabricId(): Identifier = id

                override fun onResourceManagerReload(manager: ResourceManager) {
                    listener(manager)
                }
            },
        )
    }

    override fun registerKeyMapping(mapping: KeyMapping): KeyMapping = KeyMappingHelper.registerKeyMapping(mapping)
}

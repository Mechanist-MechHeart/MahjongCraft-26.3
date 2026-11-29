package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.client.character

import com.doublemoon1119.mahjongcraft.platform.minecraft.api.character.AiCharacterDefinition
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.api.character.AiCharacterPreviewHandle
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.logging.mahjongCraftLogger
import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientLevel

/**
 * 將獨立模型截成有透明背景的圖片，不將預覽實體加入世界，也不執行 tick。
 *
 * 26.3 拿掉了立即模式繪製：`TextureTarget` + `RenderSystem` + `BufferSource` 這條路徑不存在了，
 * 離屏截圖必須改成「自建 render pass → 提交節點 → 讀回貼圖」。這一輪移植先不接，
 * [capture] 直接回傳 null，上層會退回內建頭像或直接在 GUI 內畫模型。
 *
 * @property registry 只在客戶端初始化的工廠。
 */
internal class NativeCharacterPreviewRenderer(private val registry: ClientAiCharacterPreviewRegistry) {
    private val logger = mahjongCraftLogger(NativeCharacterPreviewRenderer::class)

    private var warned = false

    /**
     * 由公開參數建立獨立備援。違約返回本人時不呼叫可能影響本人的 close。
     *
     * @param world 目前客戶端世界。
     * @param character 提供者自行解讀的公開外觀描述。
     * @return 經檢查的預覽 handle，能力不可用時為 null。
     */
    fun create(world: ClientLevel, character: AiCharacterDefinition): AiCharacterPreviewHandle? {
        val capability = character.preview?.capabilityId ?: return null
        val provider = registry.find(capability)?.provider ?: return null
        val handle = provider.create(world, character) ?: return null
        val entity = handle.entity
        check(entity.level() === world && world.getEntity(entity.id) !== entity) { "Preview factory returned a live world entity" }
        try {
            check(!entity.isPassenger && !entity.isVehicle) { "Preview entity must be independent" }
            check(entity.bbHeight.isFinite() && entity.bbWidth.isFinite() && entity.bbHeight > 0f && entity.bbWidth > 0f && entity.bbHeight <= 128f && entity.bbWidth <= 128f) { "Invalid preview dimensions" }
        } catch (cause: Throwable) {
            try {
                handle.close()
            } catch (cleanup: Throwable) {
                if (cleanup !== cause) cause.addSuppressed(cleanup)
            }
            throw cause
        }
        return handle
    }

    /**
     * 擷取完整模型與可選頭像區域。
     *
     * 26.3 版的離屏截圖尚未接上，見類別說明。
     *
     * @param world 目前連線的客戶端世界。
     * @param character 當場已保存的公開描述。
     * @return 這個版本固定回傳 null。
     */
    fun capture(world: ClientLevel, character: AiCharacterDefinition): CharacterPreviewImage? {
        check(Minecraft.getInstance().isSameThread) { "Character preview requires the client thread" }
        if (!warned) {
            warned = true
            logger.warn(
                "Character preview capture is unavailable on this Minecraft version; falling back to built-in avatars",
            )
        }
        return null
    }
}

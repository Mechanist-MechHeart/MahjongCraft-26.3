package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.client.render

import com.doublemoon1119.mahjongcraft.platform.minecraft.metadata.MinecraftModMetadata
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.logging.mahjongCraftLogger
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.MultiBufferSource
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.addVertex
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.finishVertex
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.resourceId
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.setColor
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.setLight
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.setNormal
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.setOverlay
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.setUv
import com.doublemoon1119.mahjongcraft.platform.minecraft.tile.BuiltInMinecraftTileAppearances
import com.doublemoon1119.mahjongcraft.platform.minecraft.tile.MinecraftTileAssetRegistry
import com.doublemoon1119.mahjongcraft.platform.minecraft.tile.UNKNOWN_TILE_ASSET_KEY
import com.doublemoon1119.mahjongcraft.platform.minecraft.tile.tileTextureAssetPath
import com.doublemoon1119.mahjongcraft.platform.minecraft.tile.tileTextureResourceId
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import com.mojang.math.Transformation
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.resources.Identifier
import net.minecraft.world.item.ItemDisplayContext
import org.joml.Quaternionf
import org.joml.Vector3f
import org.koin.core.context.GlobalContext

/**
 * 麻將牌的自訂繪製入口。
 *
 * - 依 NBT 存的 asset key 動態選擇材質，不使用固定的 item model predicate override 清單，
 *   內建與第三方 registry 註冊的牌面都能正確顯示。
 * - 幾何固定為與 `mahjong_tile_base.json` 相同的立方體：正面綁定 runtime 解析的貼圖，
 *   其餘五面沿用牌組共用的 cover 貼圖。
 * - 26.3 的 item 模型改由 `ItemModels`／`SpecialModelRenderer` 決定。這個版本先保留世界中的牌
 *   （entity 渲染器）與其他自訂外觀繪製用的入口；item 形式的動態牌面要另外接上新的模型系統。
 */
object MahjongTileItemRenderer {
    private val logger = mahjongCraftLogger(MahjongTileItemRenderer::class)

    /** 已回報缺少材質警告的 asset key，避免同一個 key 每幀重複記錄。 */
    private val reportedMissingTextureKeys = mutableSetOf<String>()

    /** 半透明牌繪製時的縮放倍率。略小於 1，避免貼著桌面的面與桌面重疊閃爍，肉眼看不出大小差異。 */
    private const val TRANSLUCENT_TILE_SCALE: Float = 0.995f

    /** 角度換算弧度用的比例。 */
    private const val DEGREES_TO_RADIANS: Float = (Math.PI / 180.0).toFloat()

    /**
     * 依 [ItemDisplayContext] 對應 `mahjong_tile_base.json` 的 display 設定。
     *
     * 26.3 的 item 模型會自己套用 display transform，這個對照表只給世界中的牌與其他自行擺放牌面的呼叫端使用。
     *
     * @param mode Minecraft item 顯示模式。
     * @return 對應的座標轉換。
     */
    private fun displayTransform(mode: ItemDisplayContext): Transformation = when (mode) {
        ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, ItemDisplayContext.THIRD_PERSON_LEFT_HAND ->
            transformation(rotateY = -180f, scale = 0.15f)
        ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, ItemDisplayContext.FIRST_PERSON_LEFT_HAND ->
            transformation(rotateY = -180f, translateY = 0.75f, scale = 0.15f)
        ItemDisplayContext.GROUND -> transformation(translateY = 2f, scale = 0.15f)
        ItemDisplayContext.GUI -> transformation(rotateX = 15f, rotateY = 150f, scale = 0.7f)
        ItemDisplayContext.HEAD -> transformation(scale = 0.15f)
        ItemDisplayContext.FIXED -> transformation(translateZ = -3f, scale = 1f)
        else -> transformation(scale = 1f)
    }

    /**
     * 建立單一 display 設定。
     *
     * @param rotateX X 軸旋轉角度（度）。
     * @param rotateY Y 軸旋轉角度（度）。
     * @param translateY Y 軸位移。
     * @param translateZ Z 軸位移。
     * @param scale 三軸縮放。
     * @return 對應的座標轉換。
     */
    private fun transformation(
        rotateX: Float = 0f,
        rotateY: Float = 0f,
        translateY: Float = 0f,
        translateZ: Float = 0f,
        scale: Float = 1f,
    ): Transformation = Transformation(
        Vector3f(0f, translateY, translateZ),
        Quaternionf().rotationXYZ(rotateX * DEGREES_TO_RADIANS, rotateY * DEGREES_TO_RADIANS, 0f),
        Vector3f(scale, scale, scale),
        null,
    )

    /**
     * 依牌面 key 與牌組外觀繪製一張牌。
     *
     * @param appearanceId 牌組共用外觀的完整識別碼。
     * @param assetKey 牌面素材 key。
     * @param mode Minecraft item 顯示模式。
     * @param matrices 目前的模型矩陣。
     * @param vertexConsumers 頂點緩衝提供者。
     * @param light 世界光照值。
     * @param overlay 覆蓋貼圖座標。
     * @param alpha 0 到 1 之間的不透明度。小於 1 時以半透明圖層畫出淡化的牌。
     */
    fun renderWithAppearance(
        appearanceId: String,
        assetKey: String,
        mode: ItemDisplayContext,
        matrices: PoseStack,
        vertexConsumers: MultiBufferSource,
        light: Int,
        overlay: Int,
        alpha: Float = 1f,
    ) {
        matrices.pushPose()
        matrices.translate(-0.5, -0.5, -0.5)
        try {
            renderInternal(
                assetKey = assetKey,
                appearanceId = appearanceId,
                mode = mode,
                matrices = matrices,
                vertexConsumers = vertexConsumers,
                light = light,
                overlay = overlay,
                alpha = alpha,
            )
        } finally {
            matrices.popPose()
        }
    }

    /**
     * 以公開牌組外觀繪製一張未知牌。不會讀取或推導未知牌背後的真實牌種。
     *
     * @param appearanceId 牌組共用外觀的完整識別碼。
     * @param mode Minecraft item 顯示模式。
     * @param matrices 目前的模型矩陣。
     * @param vertexConsumers 頂點緩衝提供者。
     * @param light 世界光照值。
     * @param overlay 覆蓋貼圖座標。
     */
    fun renderUnknownWithAppearance(
        appearanceId: String,
        mode: ItemDisplayContext,
        matrices: PoseStack,
        vertexConsumers: MultiBufferSource,
        light: Int,
        overlay: Int,
    ) {
        matrices.pushPose()
        matrices.translate(-0.5, -0.5, -0.5)
        try {
            renderInternal(
                assetKey = UNKNOWN_TILE_ASSET_KEY,
                appearanceId = appearanceId,
                mode = mode,
                matrices = matrices,
                vertexConsumers = vertexConsumers,
                light = light,
                overlay = overlay,
            )
        } finally {
            matrices.popPose()
        }
    }

    /**
     * 這張牌是否需要以半透明圖層繪製。
     *
     * @param appearanceId 牌組共用外觀的完整識別碼。
     * @param assetKey 牌面素材 key。
     * @return 這個外觀需要半透明繪製時為 true。
     */
    fun isTranslucent(appearanceId: String, assetKey: String): Boolean {
        val registry = GlobalContext.get().get<MinecraftTileAssetRegistry>()
        return effectiveAppearance(registry, assetKey, appearanceId)?.translucent == true
    }

    /**
     * 解析實際使用的牌組外觀。
     *
     * @param registry 牌面資源登記表。
     * @param assetKey 牌面素材 key。
     * @param appearanceId 呼叫端指定的外觀識別碼。
     * @return 實際使用的外觀，沒有指定也沒有牌身樣式時為 null。
     */
    private fun effectiveAppearance(
        registry: MinecraftTileAssetRegistry,
        assetKey: String,
        appearanceId: String?,
    ) = registry.findAppearance(appearanceId ?: registry.findBodyAppearance(assetKey)?.id ?: BuiltInMinecraftTileAppearances.DEFAULT.id)

    /**
     * 依牌面 key 與牌組外觀繪製牌面。外觀樣式指定牌身時改用該牌身外觀。
     *
     * @param assetKey 牌面素材 key。
     * @param appearanceId 規則的牌組外觀識別碼。
     * @param mode Minecraft item 顯示模式。
     * @param matrices 目前的模型矩陣。
     * @param vertexConsumers 頂點緩衝提供者。
     * @param light 世界光照值。
     * @param overlay 覆蓋貼圖座標。
     * @param alpha 0 到 1 之間的不透明度。
     */
    private fun renderInternal(
        assetKey: String,
        appearanceId: String?,
        mode: ItemDisplayContext,
        matrices: PoseStack,
        vertexConsumers: MultiBufferSource,
        light: Int,
        overlay: Int,
        alpha: Float = 1f,
    ) {
        val registry = GlobalContext.get().get<MinecraftTileAssetRegistry>()
        val appearance = effectiveAppearance(registry, assetKey, appearanceId)
        val resource = registry.findResources(assetKey)
        val textureId = resource?.textureId?.let(::resourceId)
            ?: resourceId(tileTextureResourceId(assetKey, registry))
        val coverTextureId = appearance?.coverTextureId?.let(::resourceId)
            ?: resourceId(MinecraftModMetadata.MOD_ID, tileTextureAssetPath("cover"))
        val translucent = appearance?.translucent == true

        matrices.pushPose()
        // 呼叫端已經置中過一次；先抵銷再依 display 設定重建，維持與遷移前相同的組合順序。
        matrices.translate(0.5, 0.5, 0.5)
        matrices.mulPose(displayTransform(mode))
        // 半透明牌貼著桌面的面若與桌面同一平面會閃爍；以模型中心略微縮小，讓每一面都離開所接觸的平面。
        if (translucent) matrices.scale(TRANSLUCENT_TILE_SCALE, TRANSLUCENT_TILE_SCALE, TRANSLUCENT_TILE_SCALE)
        matrices.translate(-0.5, -0.5, -0.5)

        if (Minecraft.getInstance().resourceManager.getResource(textureId).isPresent) {
            drawDynamicCuboid(
                faceTextureId = textureId,
                coverTextureId = coverTextureId,
                matrices = matrices,
                vertexConsumers = vertexConsumers,
                light = light,
                overlay = overlay,
                translucent = translucent,
                alpha = alpha,
            )
        } else if (reportedMissingTextureKeys.add(assetKey)) {
            logger.warn("No mahjong tile texture found for asset key '{}'; falling back to unknown", assetKey)
        }
        matrices.popPose()
    }

    /**
     * 牌使用的頂點緩衝：一般牌用鏤空圖層。半透明牌用不剔除背面的半透明圖層，讓牌面從背面也看得到。
     * 淡化的牌用剔除背面的半透明圖層並把不透明度乘上比例，與原版畫看得見的隱形生物相同。
     *
     * @param vertexConsumers 頂點緩衝提供者。
     * @param texture 圖層使用的貼圖。
     * @param translucent 是否為半透明牌。
     * @param alpha 0 到 1 之間的不透明度。
     * @return 頂點緩衝。
     */
    private fun tileBuffer(vertexConsumers: MultiBufferSource, texture: Identifier, translucent: Boolean, alpha: Float): VertexConsumer = when {
        alpha < 1f -> AlphaVertexConsumer(vertexConsumers.getBuffer(RenderTypes.itemTranslucent(texture)), alpha)
        translucent -> vertexConsumers.getBuffer(RenderTypes.entityTranslucent(texture))
        else -> vertexConsumers.getBuffer(RenderTypes.entityCutout(texture))
    }

    /**
     * 以內建立方體畫出牌面，正面綁定登記的貼圖，其餘五面沿用牌體材質圖集。
     *
     * @param faceTextureId 動態解析的正面貼圖。
     * @param coverTextureId 牌組共用牌體貼圖。
     * @param matrices 目前的模型矩陣。
     * @param vertexConsumers 提供正面貼圖與牌體材質圖集的頂點緩衝。
     * @param light 世界光照值。
     * @param overlay 覆蓋貼圖座標。
     * @param translucent 是否以半透明圖層繪製。
     * @param alpha 0 到 1 之間的不透明度。
     */
    private fun drawDynamicCuboid(
        faceTextureId: Identifier,
        coverTextureId: Identifier,
        matrices: PoseStack,
        vertexConsumers: MultiBufferSource,
        light: Int,
        overlay: Int,
        translucent: Boolean = false,
        alpha: Float = 1f,
    ) {
        val entry = matrices.last()
        val faceBuffer = tileBuffer(vertexConsumers, faceTextureId, translucent, alpha)
        val coverBuffer = tileBuffer(vertexConsumers, coverTextureId, translucent, alpha)

        CUBOID_FACES.forEach { face ->
            val buffer = if (face.usesFaceTexture) faceBuffer else coverBuffer
            face.corners.forEachIndexed { index, corner ->
                val (u, v) = face.uvAt(index)
                buffer.addVertex(entry.pose(), corner.x, corner.y, corner.z)
                    .setColor(1.0f, 1.0f, 1.0f, 1.0f)
                    .setUv(u, v)
                    .setOverlay(overlay)
                    .setLight(light)
                    .setNormal(entry, face.normal.x, face.normal.y, face.normal.z)
                    .finishVertex()
            }
        }
    }

    /**
     * 立方體單一面的幾何與材質對應。
     *
     * @property corners 此面的四個頂點。
     * @property normal 此面的法線方向。
     * @property uvRect 此面的 UV 範圍。
     * @property usesFaceTexture 是否使用正面貼圖。否則使用內建牌體材質圖集。
     */
    private class CuboidFace(
        val corners: List<Vector3f>,
        val normal: Vector3f,
        val uvRect: FloatArray,
        val usesFaceTexture: Boolean,
    ) {
        /**
         * 依頂點索引取得對應 UV。四角依序對應 uvRect 的 (u0,v0)/(u1,v0)/(u1,v1)/(u0,v1)。
         *
         * @param index 頂點在面內的索引。
         * @return 對應的 U、V 座標。
         */
        fun uvAt(index: Int): Pair<Float, Float> {
            val (u0, v0, u1, v1) = uvRect
            return when (index) {
                0 -> u0 to v0
                1 -> u1 to v0
                2 -> u1 to v1
                else -> u0 to v1
            }
        }
    }

    /**
     * 與 `mahjong_tile_base.json` 相同的立方體幾何（`from=[2,0,4]`、`to=[14,16,12]`，除以 16 換算為
     * 0..1 model 空間）。正面使用 runtime 材質，其餘五面沿用內建 `mahjong_tile_cover.png` 的 UV
     * 裁切比例（原始 uv 值除以宣告的 `texture_size` 64，與貼圖實際解析度無關）。
     */
    private val CUBOID_FACES: List<CuboidFace> = run {
        val x0 = 2f / 16f
        val x1 = 14f / 16f
        val y0 = 0f / 16f
        val y1 = 16f / 16f
        val z0 = 4f / 16f
        val z1 = 12f / 16f

        fun v(x: Float, y: Float, z: Float) = Vector3f(x, y, z)

        listOf(
            CuboidFace(
                corners = listOf(v(x0, y1, z0), v(x1, y1, z0), v(x1, y0, z0), v(x0, y0, z0)),
                normal = v(0f, 0f, -1f),
                uvRect = floatArrayOf(0f, 0f, 1f, 1f),
                usesFaceTexture = true,
            ),
            CuboidFace(
                corners = listOf(v(x1, y1, z1), v(x0, y1, z1), v(x0, y0, z1), v(x1, y0, z1)),
                normal = v(0f, 0f, 1f),
                uvRect = floatArrayOf(3f / 64f, 0f / 64f, 6f / 64f, 4f / 64f),
                usesFaceTexture = false,
            ),
            CuboidFace(
                corners = listOf(v(x1, y1, z0), v(x1, y1, z1), v(x1, y0, z1), v(x1, y0, z0)),
                normal = v(1f, 0f, 0f),
                uvRect = floatArrayOf(0f / 64f, 4f / 64f, 2f / 64f, 8f / 64f),
                usesFaceTexture = false,
            ),
            CuboidFace(
                corners = listOf(v(x0, y1, z1), v(x0, y1, z0), v(x0, y0, z0), v(x0, y0, z1)),
                normal = v(-1f, 0f, 0f),
                uvRect = floatArrayOf(2f / 64f, 4f / 64f, 4f / 64f, 8f / 64f),
                usesFaceTexture = false,
            ),
            CuboidFace(
                corners = listOf(v(x0, y1, z0), v(x0, y1, z1), v(x1, y1, z1), v(x1, y1, z0)),
                normal = v(0f, 1f, 0f),
                uvRect = floatArrayOf(7f / 64f, 6f / 64f, 4f / 64f, 4f / 64f),
                usesFaceTexture = false,
            ),
            CuboidFace(
                corners = listOf(v(x0, y0, z1), v(x0, y0, z0), v(x1, y0, z0), v(x1, y0, z1)),
                normal = v(0f, -1f, 0f),
                uvRect = floatArrayOf(9f / 64f, 0f / 64f, 6f / 64f, 2f / 64f),
                usesFaceTexture = false,
            ),
        )
    }
}

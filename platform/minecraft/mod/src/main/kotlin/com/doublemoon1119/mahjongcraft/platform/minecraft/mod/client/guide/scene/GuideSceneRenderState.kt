package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.client.guide.scene

import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.entity.MahjongBotEntity
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.entity.MahjongPlayerInfoEntity
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.entity.MahjongRoundInfoEntity
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState
import org.joml.Matrix4f

/**
 * 手冊 3D 場景的離屏繪製狀態。
 *
 * 26.3 的 GUI 只剩 2D 姿態堆疊，3D 內容要先畫進離屏貼圖再貼回畫面。這個狀態帶著整份場景、
 * 畫面參數與共用的預覽實體，交給 `GuideScenePictureRenderer` 畫。
 *
 * @property scene 要畫的場景。
 * @property centerX 場景中心在畫面座標上的水平位置。
 * @property centerY 場景中心在畫面座標上的垂直位置。
 * @property scale 場景座標換算成畫面座標的倍率。
 * @property rotation 場景的旋轉矩陣。
 * @property boundsCenterX 場景範圍中心的 X。
 * @property boundsCenterY 場景範圍中心的 Y。
 * @property partialTick 這一幀的 tick 進度。
 * @property hoveredTileKey 滑鼠指著的牌，供外框使用。
 * @property figureEntity 畫角色用的預覽實體，沒有時不畫角色。
 * @property roundInfoEntity 畫局況用的預覽實體，沒有時不畫局況。
 * @property playerInfoEntity 畫玩家資訊用的預覽實體，沒有時不畫玩家資訊。
 * @property hoveredTileKeyOf 滑鼠指著的牌，供外框使用。
 */
internal class GuideSceneRenderState(
    val scene: GuideScene,
    private val left: Int,
    private val top: Int,
    private val right: Int,
    private val bottom: Int,
    private val scissorArea: ScreenRectangle?,
    val centerX: Double,
    val centerY: Double,
    val scale: Double,
    val rotation: Matrix4f,
    val boundsCenterX: Float,
    val boundsCenterY: Float,
    val partialTick: Float,
    val figureEntity: MahjongBotEntity?,
    val roundInfoEntity: MahjongRoundInfoEntity?,
    val playerInfoEntity: MahjongPlayerInfoEntity?,
    val hoveredTileKeyOf: Int?,
) : PictureInPictureRenderState {
    override fun x0(): Int = left

    override fun x1(): Int = right

    override fun y0(): Int = top

    override fun y1(): Int = bottom

    override fun scale(): Float = 1f

    override fun scissorArea(): ScreenRectangle? = scissorArea

    override fun bounds(): ScreenRectangle? = scissorArea
}

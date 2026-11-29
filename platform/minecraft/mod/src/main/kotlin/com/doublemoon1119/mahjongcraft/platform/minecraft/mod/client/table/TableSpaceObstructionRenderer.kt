package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.client.table

import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.loader.ClientEvents
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.addVertex
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.setColor
import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.setNormal
import com.doublemoon1119.mahjongcraft.platform.minecraft.table.TableSpaceCellDto
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.world.phys.AABB

/**
 * 在世界中以紅色線框標出等待開局桌子被擋住的擺牌格。
 *
 * 26.3 起世界幾何只能經提交節點送出，這裡掛在收集提交的時間點，把線框寫進舊式繪製緩衝，
 * 由 `StagedMultiBufferSource` 統一提交。
 *
 * @property store 被擋住的格子。
 */
class TableSpaceObstructionRenderer(
    private val store: ClientTableSpaceObstructionStore,
) {
    /**
     * 註冊世界繪製事件。
     *
     * @param events 登記用戶端事件用的事件來源。
     */
    fun registerEvents(events: ClientEvents) {
        events.onWorldCollectSubmits { matrices, consumers ->
            val world = Minecraft.getInstance().level ?: return@onWorldCollectSubmits
            val cells = store.cellsIn(world.dimension().identifier().toString())
            if (cells.isEmpty()) return@onWorldCollectSubmits
            val lines = consumers.getBuffer(RenderTypes.lines())
            cells.forEach { cell -> writeBoxOutline(matrices, lines, cellBox(cell)) }
        }
    }

    /**
     * 把一個方塊的線框寫進頂點緩衝。
     *
     * @param matrices 目前的座標轉換（已經是相對鏡頭的座標）。
     * @param buffer 線條用的頂點緩衝。
     * @param box 要畫的範圍。
     */
    private fun writeBoxOutline(matrices: PoseStack, buffer: VertexConsumer, box: AABB) {
        val pose = matrices.last()
        val corners = listOf(
            Triple(box.minX, box.minY, box.minZ),
            Triple(box.maxX, box.minY, box.minZ),
            Triple(box.maxX, box.minY, box.maxZ),
            Triple(box.minX, box.minY, box.maxZ),
            Triple(box.minX, box.maxY, box.minZ),
            Triple(box.maxX, box.maxY, box.minZ),
            Triple(box.maxX, box.maxY, box.maxZ),
            Triple(box.minX, box.maxY, box.maxZ),
        )
        // 底面、頂面與四條垂直邊，每條邊兩個端點。
        listOf(0 to 1, 1 to 2, 2 to 3, 3 to 0, 4 to 5, 5 to 6, 6 to 7, 7 to 4, 0 to 4, 1 to 5, 2 to 6, 3 to 7)
            .forEach { (from, to) ->
                writeEdge(pose, buffer, corners[from], corners[to])
            }
    }

    /**
     * 寫出一條線段的兩個端點。
     *
     * @param pose 目前的姿態。
     * @param buffer 線條用的頂點緩衝。
     * @param from 起點。
     * @param to 終點。
     */
    private fun writeEdge(pose: PoseStack.Pose, buffer: VertexConsumer, from: Triple<Double, Double, Double>, to: Triple<Double, Double, Double>) {
        buffer.addVertex(pose.pose(), from.first.toFloat(), from.second.toFloat(), from.third.toFloat())
            .setColor(RED, GREEN, BLUE, ALPHA)
            .setNormal(pose, 0f, 1f, 0f)
        buffer.addVertex(pose.pose(), to.first.toFloat(), to.second.toFloat(), to.third.toFloat())
            .setColor(RED, GREEN, BLUE, ALPHA)
            .setNormal(pose, 0f, 1f, 0f)
    }

    /**
     * 被擋住的格子換成稍微外擴的方塊範圍。
     *
     * @param cell 格子的方塊座標。
     * @return 世界座標範圍。
     */
    private fun cellBox(cell: TableSpaceCellDto): AABB = AABB(
        cell.x.toDouble(),
        cell.y.toDouble(),
        cell.z.toDouble(),
        cell.x + 1.0,
        cell.y + 1.0,
        cell.z + 1.0,
    ).inflate(OUTLINE_INFLATION)

    /** 線框的顏色與大小。 */
    private companion object {
        /** 線框向外放大的距離，避免與方塊表面重疊閃爍。 */
        const val OUTLINE_INFLATION: Double = 0.002

        /** 線框的紅色分量。 */
        const val RED: Int = 255

        /** 線框的綠色分量。 */
        const val GREEN: Int = 51

        /** 線框的藍色分量。 */
        const val BLUE: Int = 51

        /** 線框的不透明度。 */
        const val ALPHA: Int = 255
    }
}

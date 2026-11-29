package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.model.Model
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.item.ItemStackRenderState
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.resources.Identifier
import net.minecraft.util.FormattedCharSequence
import net.minecraft.util.Unit
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level

/**
 * 舊版 `net.minecraft.client.renderer.MultiBufferSource` 的替代介面。
 *
 * 26.3 的實體渲染改成「先提交、後繪製」：渲染器拿到 [SubmitNodeCollector]，把幾何資料交給它，
 * 由 Minecraft 統一在稍後繪製。這個介面保留舊版渲染程式熟悉的 `getBuffer(type)` 用法，
 * 由 [StagedMultiBufferSource] 收集頂點後在提交時一次寫入。
 */
fun interface MultiBufferSource {
    /** 取得某個 render type 的頂點寫入器。 */
    fun getBuffer(type: RenderType): VertexConsumer

    /** 舊版 BufferSource 的批次結束呼叫；26.3 由提交機制統一處理，因此沒有作用。 */
    fun endBatch() {}

    /**
     * 畫一段世界空間的文字。
     *
     * 26.3 的文字只能經提交節點送出，預設沒有作用；需要文字的實作會覆寫。
     *
     * @param poseStack 目前的座標轉換。
     * @param x 文字左緣。
     * @param y 文字上緣。
     * @param text 要畫的文字。
     * @param dropShadow 是否畫陰影。
     * @param displayMode 顯示模式。
     * @param lightCoords 打包後的光照座標。
     * @param color 文字顏色。
     * @param backgroundColor 背景顏色。
     * @param outlineColor 描邊顏色。
     */
    @Suppress("LongParameterList", "UNUSED_PARAMETER")
    fun submitText(
        poseStack: PoseStack,
        x: Float,
        y: Float,
        text: FormattedCharSequence,
        dropShadow: Boolean,
        displayMode: Font.DisplayMode,
        lightCoords: Int,
        color: Int,
        backgroundColor: Int,
        outlineColor: Int,
    ) = Unit

    /**
     * 以物品模型畫一個物品堆疊。
     *
     * 26.3 的物品也只能經提交節點送出；預設沒有作用，需要物品的實作會覆寫。
     *
     * @param stack 要畫的物品。
     * @param mode 顯示模式，決定模型 transform。
     * @param poseStack 目前的座標轉換。
     * @param lightCoords 打包後的光照座標。
     * @param overlayCoords 覆蓋貼圖座標。
     * @param level 物品所在世界，可以為 null。
     * @param seed 決定物品模型細節的種子。
     */
    @Suppress("LongParameterList", "UNUSED_PARAMETER")
    fun submitItem(
        stack: ItemStack,
        mode: ItemDisplayContext,
        poseStack: PoseStack,
        lightCoords: Int,
        overlayCoords: Int,
        level: Level?,
        seed: Int,
    ) = Unit

    /**
     * 以烘焙好的模型畫出幾何。
     *
     * @param model 要畫的模型。
     * @param poseStack 目前的座標轉換。
     * @param texture 模型使用的貼圖。
     * @param lightCoords 打包後的光照座標。
     * @param overlayCoords 覆蓋貼圖座標。
     * @param color 顏色乘數。
     */
    @Suppress("UNUSED_PARAMETER")
    fun submitModel(
        model: Model<*>,
        poseStack: PoseStack,
        texture: Identifier,
        lightCoords: Int,
        overlayCoords: Int,
        color: Int = -1,
    ) = Unit
}

/** 一個已完成的頂點：位置與屬性。 */
private class BufferedVertex {
    var x = 0f
    var y = 0f
    var z = 0f
    var color = -1
    var u = 0f
    var v = 0f
    var u1 = 0
    var v1 = 0
    var u2 = 0
    var v2 = 0
    var nx = 0f
    var ny = 1f
    var nz = 0f
}

/**
 * 把舊式頂點寫入收集起來，於 [flush] 時透過 [SubmitNodeCollector.submitCustomGeometry] 提交。
 *
 * @param collector 這次 submit 的提交收集器。
 * @param poseStack 提交時使用的姿態堆疊。
 */
class StagedMultiBufferSource(
    private val collector: SubmitNodeCollector,
    private val poseStack: PoseStack,
) : MultiBufferSource {

    private val buffers = LinkedHashMap<RenderType, MutableList<BufferedVertex>>()

    /** 目前發出去的寫入器，收尾時要先把它們手上那個還沒結束的頂點補上。 */
    private val openConsumers = mutableListOf<BufferingConsumer>()

    override fun getBuffer(type: RenderType): VertexConsumer {
        val vertices = buffers.getOrPut(type) { mutableListOf() }
        return BufferingConsumer(vertices).also { openConsumers += it }
    }

    override fun submitText(
        poseStack: PoseStack,
        x: Float,
        y: Float,
        text: FormattedCharSequence,
        dropShadow: Boolean,
        displayMode: Font.DisplayMode,
        lightCoords: Int,
        color: Int,
        backgroundColor: Int,
        outlineColor: Int,
    ) {
        collector.submitText(poseStack, x, y, text, dropShadow, displayMode, lightCoords, color, backgroundColor, outlineColor)
    }

    override fun submitItem(
        stack: ItemStack,
        mode: ItemDisplayContext,
        poseStack: PoseStack,
        lightCoords: Int,
        overlayCoords: Int,
        level: Level?,
        seed: Int,
    ) {
        val itemState = ItemStackRenderState()
        Minecraft.getInstance().itemModelResolver.updateForTopItem(itemState, stack, mode, level, null, seed)
        itemState.submit(poseStack, collector, lightCoords, overlayCoords, -1)
    }

    override fun submitModel(
        model: Model<*>,
        poseStack: PoseStack,
        texture: Identifier,
        lightCoords: Int,
        overlayCoords: Int,
        color: Int,
    ) {
        @Suppress("UNCHECKED_CAST")
        val typed = model as Model<Unit>
        collector.submitModel(typed, Unit.INSTANCE, poseStack, typed.renderType(texture), lightCoords, overlayCoords, color, null, 0)
    }

    /** 把目前收集到的所有頂點交給 Minecraft 繪製。 */
    fun flush() {
        openConsumers.forEach(BufferingConsumer::endVertex)
        openConsumers.clear()
        for ((type, vertices) in buffers) {
            if (vertices.isEmpty()) continue
            val snapshot = vertices.toList()
            collector.submitCustomGeometry(poseStack, type) { pose, buffer ->
                for (vertex in snapshot) {
                    buffer.addVertex(pose, vertex.x, vertex.y, vertex.z)
                    buffer.setColor(vertex.color)
                    buffer.setUv(vertex.u, vertex.v)
                    buffer.setUv1(vertex.u1, vertex.v1)
                    buffer.setUv2(vertex.u2, vertex.v2)
                    buffer.setNormal(pose, vertex.nx, vertex.ny, vertex.nz)
                }
            }
        }
        buffers.clear()
    }

    /** 逐頂點累積屬性的寫入器，語意與舊版 VertexConsumer 相同（沒有 endVertex）。 */
    private class BufferingConsumer(private val vertices: MutableList<BufferedVertex>) : VertexConsumer {
        private var current: BufferedVertex? = null

        /** 結束目前這個頂點，把它收進清單。 */
        fun endVertex() {
            current?.let { vertices += it }
            current = null
        }

        private fun begin(): BufferedVertex {
            val vertex = BufferedVertex()
            current?.let { vertices += it }
            current = vertex
            return vertex
        }

        override fun addVertex(x: Float, y: Float, z: Float): VertexConsumer {
            val vertex = begin()
            vertex.x = x
            vertex.y = y
            vertex.z = z
            return this
        }

        override fun setColor(r: Int, g: Int, b: Int, a: Int): VertexConsumer {
            current?.color = (a shl 24) or (r shl 16) or (g shl 8) or b
            return this
        }

        override fun setColor(color: Int): VertexConsumer {
            current?.color = color
            return this
        }

        override fun setUv(u: Float, v: Float): VertexConsumer {
            current?.let {
                it.u = u
                it.v = v
            }
            return this
        }

        override fun setUv1(u: Int, v: Int): VertexConsumer {
            current?.let {
                it.u1 = u
                it.v1 = v
            }
            return this
        }

        override fun setUv2(u: Int, v: Int): VertexConsumer {
            current?.let {
                it.u2 = u
                it.v2 = v
            }
            return this
        }

        override fun setUv3(u: Float, v: Float): VertexConsumer = this

        override fun setNormal(x: Float, y: Float, z: Float): VertexConsumer {
            current?.let {
                it.nx = x
                it.ny = y
                it.nz = z
            }
            return this
        }

        override fun setLineWidth(width: Float): VertexConsumer = this
    }
}

package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.rendertype.RenderType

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
}

/** 一個已完成的頂點：位置與屬性。 */
private class BufferedVertex {
    var x = 0f; var y = 0f; var z = 0f
    var color = -1
    var u = 0f; var v = 0f
    var u1 = 0; var v1 = 0
    var u2 = 0; var v2 = 0
    var nx = 0f; var ny = 1f; var nz = 0f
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

    override fun getBuffer(type: RenderType): VertexConsumer {
        val vertices = buffers.getOrPut(type) { mutableListOf() }
        return BufferingConsumer(vertices)
    }

    /** 把目前收集到的所有頂點交給 Minecraft 繪製。 */
    fun flush() {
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

        private fun begin(): BufferedVertex {
            val vertex = BufferedVertex()
            current?.let { vertices += it }
            current = vertex
            return vertex
        }

        override fun addVertex(x: Float, y: Float, z: Float): VertexConsumer {
            val vertex = begin()
            vertex.x = x; vertex.y = y; vertex.z = z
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
            current?.let { it.u = u; it.v = v }
            return this
        }

        override fun setUv1(u: Int, v: Int): VertexConsumer {
            current?.let { it.u1 = u; it.v1 = v }
            return this
        }

        override fun setUv2(u: Int, v: Int): VertexConsumer {
            current?.let { it.u2 = u; it.v2 = v }
            return this
        }

        override fun setUv3(u: Float, v: Float): VertexConsumer = this

        override fun setNormal(x: Float, y: Float, z: Float): VertexConsumer {
            current?.let { it.nx = x; it.ny = y; it.nz = z }
            return this
        }

        override fun setLineWidth(width: Float): VertexConsumer = this
    }
}

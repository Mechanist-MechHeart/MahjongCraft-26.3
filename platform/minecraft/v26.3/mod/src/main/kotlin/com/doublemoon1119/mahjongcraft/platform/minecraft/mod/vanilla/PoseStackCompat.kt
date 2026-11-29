package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla

import com.mojang.blaze3d.vertex.PoseStack
import org.joml.Matrix4f
import org.joml.Quaternionf

/**
 * 26.3 的 [PoseStack.mulPose] 只接受 [Matrix4f]（或 `Transformation`），不再接受四元數。
 *
 * 舊程式直接把 `Axis.YP.rotationDegrees(...)` 產生的四元數交給姿態堆疊，這裡補一個語意相同的入口：
 * 先把四元數轉成旋轉矩陣，再套用到堆疊上。
 *
 * @param rotation 要套用的旋轉。
 */
fun PoseStack.applyRotation(rotation: Quaternionf) {
    mulPose(Matrix4f().rotation(rotation))
}

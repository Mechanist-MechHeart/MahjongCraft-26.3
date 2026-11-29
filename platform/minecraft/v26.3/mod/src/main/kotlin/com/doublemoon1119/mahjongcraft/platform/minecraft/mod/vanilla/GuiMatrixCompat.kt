package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla

import org.joml.Matrix3x2fStack

/**
 * 26.3 的 GUI 姿態堆疊是 [Matrix3x2fStack]，旋轉以弧度為單位。
 *
 * 舊程式沿用 `Axis.*.rotationDegrees(...)` 的角度寫法，這裡保留角度語意。
 *
 * @param degrees 旋轉角度（度）。
 */
fun Matrix3x2fStack.rotateDegrees(degrees: Float) {
    rotate(Math.toRadians(degrees.toDouble()).toFloat())
}

package com.example.engine

import android.graphics.Color
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Interleaved vertex buffer builder:
 * [px, py, pz, nx, ny, nz, r, g, b, a] = 10 floats per vertex (40 bytes).
 */
class GlMesh(val buffer: FloatBuffer, val vertexCount: Int)

class MeshBuilder(initialCapacityFloats: Int = 4096) {
    private var data = FloatArray(initialCapacityFloats)
    private var count = 0

    private fun ensure(extra: Int) {
        if (count + extra <= data.size) return
        var newCap = data.size * 2
        while (newCap < count + extra) newCap *= 2
        data = data.copyOf(newCap)
    }

    fun vertex(px: Float, py: Float, pz: Float, nx: Float, ny: Float, nz: Float, r: Float, g: Float, b: Float, a: Float = 1f) {
        ensure(10)
        data[count++] = px
        data[count++] = py
        data[count++] = pz
        data[count++] = nx
        data[count++] = ny
        data[count++] = nz
        data[count++] = r
        data[count++] = g
        data[count++] = b
        data[count++] = a
    }

    fun tri(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        argb: Int,
        alphaOverride: Float = -1f,
    ) {
        val ux = x2 - x1; val uy = y2 - y1; val uz = z2 - z1
        val vx = x3 - x1; val vy = y3 - y1; val vz = z3 - z1
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        nx /= len; ny /= len; nz /= len
        val r = Color.red(argb) / 255f
        val g = Color.green(argb) / 255f
        val b = Color.blue(argb) / 255f
        val a = if (alphaOverride >= 0f) alphaOverride else Color.alpha(argb) / 255f
        vertex(x1, y1, z1, nx, ny, nz, r, g, b, a)
        vertex(x2, y2, z2, nx, ny, nz, r, g, b, a)
        vertex(x3, y3, z3, nx, ny, nz, r, g, b, a)
    }

    fun quad(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        x4: Float, y4: Float, z4: Float,
        argb: Int,
        alphaOverride: Float = -1f,
    ) {
        tri(x1, y1, z1, x2, y2, z2, x3, y3, z3, argb, alphaOverride)
        tri(x1, y1, z1, x3, y3, z3, x4, y4, z4, argb, alphaOverride)
    }

    /** Horizontal flat plane facing +Y. */
    fun flatRect(cx: Float, y: Float, cz: Float, sx: Float, sz: Float, argb: Int, alpha: Float = -1f) {
        val hx = sx * 0.5f
        val hz = sz * 0.5f
        quad(
            cx - hx, y, cz + hz,
            cx + hx, y, cz + hz,
            cx + hx, y, cz - hz,
            cx - hx, y, cz - hz,
            argb,
            alpha,
        )
    }

    /** Axis-aligned box centered horizontally at (cx, cz) resting from yMin to yMax. */
    fun box(cx: Float, yMin: Float, cz: Float, sx: Float, sy: Float, sz: Float, argb: Int, topShade: Float = 1.0f, sideShade: Float = 1.0f) {
        val hx = sx * 0.5f
        val hz = sz * 0.5f
        val y1 = yMin
        val y2 = yMin + sy
        val topCol = mulColor(argb, topShade)
        val sideCol = mulColor(argb, sideShade)
        val darkSide = mulColor(argb, sideShade * 0.90f)
        // Front (+Z)
        quad(cx - hx, y1, cz + hz, cx + hx, y1, cz + hz, cx + hx, y2, cz + hz, cx - hx, y2, cz + hz, sideCol)
        // Back (-Z)
        quad(cx + hx, y1, cz - hz, cx - hx, y1, cz - hz, cx - hx, y2, cz - hz, cx + hx, y2, cz - hz, sideCol)
        // Right (+X)
        quad(cx + hx, y1, cz + hz, cx + hx, y1, cz - hz, cx + hx, y2, cz - hz, cx + hx, y2, cz + hz, darkSide)
        // Left (-X)
        quad(cx - hx, y1, cz - hz, cx - hx, y1, cz + hz, cx - hx, y2, cz + hz, cx - hx, y2, cz - hz, darkSide)
        // Top (+Y)
        quad(cx - hx, y2, cz + hz, cx + hx, y2, cz + hz, cx + hx, y2, cz - hz, cx - hx, y2, cz - hz, topCol)
        // Bottom (-Y)
        quad(cx - hx, y1, cz - hz, cx + hx, y1, cz - hz, cx + hx, y1, cz + hz, cx - hx, y1, cz + hz, darkSide)
    }

    /** Box centered around (0, 0, 0) for dynamic object transforms. */
    fun centeredBox(sx: Float, sy: Float, sz: Float, argb: Int) {
        box(0f, -sy * 0.5f, 0f, sx, sy, sz, argb)
    }

    /** Pitched gabled roof (traditional Bangladesh house / barn). */
    fun gableRoof(cx: Float, yBase: Float, cz: Float, sx: Float, sy: Float, sz: Float, argb: Int) {
        val hx = sx * 0.5f
        val hz = sz * 0.5f
        val yTop = yBase + sy
        // Front slope (+Z)
        quad(cx - hx, yBase, cz + hz, cx + hx, yBase, cz + hz, cx + hx, yTop, cz, cx - hx, yTop, cz, argb)
        // Back slope (-Z)
        quad(cx + hx, yBase, cz - hz, cx - hx, yBase, cz - hz, cx - hx, yTop, cz, cx + hx, yTop, cz, mulColor(argb, 0.92f))
        // Right gable triangle
        tri(cx + hx, yBase, cz + hz, cx + hx, yBase, cz - hz, cx + hx, yTop, cz, mulColor(argb, 0.85f))
        // Left gable triangle
        tri(cx - hx, yBase, cz - hz, cx - hx, yBase, cz + hz, cx - hx, yTop, cz, mulColor(argb, 0.85f))
    }

    /** Vertical cylinder (tree trunks, pillars, minarets, wheels). */
    fun cylinder(cx: Float, yMin: Float, cz: Float, radiusBottom: Float, radiusTop: Float, height: Float, segments: Int, argb: Int) {
        val yTop = yMin + height
        val step = (Math.PI * 2.0 / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            quad(
                cx + c0 * radiusBottom, yMin, cz + s0 * radiusBottom,
                cx + c1 * radiusBottom, yMin, cz + s1 * radiusBottom,
                cx + c1 * radiusTop, yTop, cz + s1 * radiusTop,
                cx + c0 * radiusTop, yTop, cz + s0 * radiusTop,
                argb,
            )
            if (radiusTop > 0.01f) {
                tri(cx, yTop, cz, cx + c1 * radiusTop, yTop, cz + s1 * radiusTop, cx + c0 * radiusTop, yTop, cz + s0 * radiusTop, mulColor(argb, 1.05f))
            }
        }
    }

    /** Hemisphere dome (Mosque dome, canopy top). */
    fun dome(cx: Float, yBase: Float, cz: Float, radius: Float, rings: Int, segments: Int, argb: Int) {
        for (r in 0 until rings) {
            val phi0 = (Math.PI * 0.5 * r / rings).toFloat()
            val phi1 = (Math.PI * 0.5 * (r + 1) / rings).toFloat()
            val y0 = yBase + sin(phi0) * radius
            val y1 = yBase + sin(phi1) * radius
            val rad0 = cos(phi0) * radius
            val rad1 = cos(phi1) * radius
            for (s in 0 until segments) {
                val th0 = (Math.PI * 2.0 * s / segments).toFloat()
                val th1 = (Math.PI * 2.0 * (s + 1) / segments).toFloat()
                val x00 = cx + cos(th0) * rad0; val z00 = cz + sin(th0) * rad0
                val x10 = cx + cos(th1) * rad0; val z10 = cz + sin(th1) * rad0
                val x11 = cx + cos(th1) * rad1; val z11 = cz + sin(th1) * rad1
                val x01 = cx + cos(th0) * rad1; val z01 = cz + sin(th0) * rad1
                quad(x00, y0, z00, x10, y0, z10, x11, y1, z11, x01, y1, z01, argb)
            }
        }
    }

    /** Glowing hollow ring on the ground for mission/job waypoints. */
    fun ring(cx: Float, y: Float, cz: Float, innerR: Float, outerR: Float, segments: Int, argb: Int, alpha: Float = 0.8f) {
        val step = (Math.PI * 2.0 / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            quad(
                cx + c0 * innerR, y, cz + s0 * innerR,
                cx + c0 * outerR, y, cz + s0 * outerR,
                cx + c1 * outerR, y, cz + s1 * outerR,
                cx + c1 * innerR, y, cz + s1 * innerR,
                argb,
                alpha,
            )
        }
    }

    /** Add window bands around the 4 walls of a building for crisp realistic detail. */
    fun windowBands(cx: Float, yMin: Float, cz: Float, sx: Float, sy: Float, sz: Float, windowColor: Int, floors: Int) {
        if (floors <= 0) return
        val hx = sx * 0.5f + 0.06f
        val hz = sz * 0.5f + 0.06f
        val bandSpacing = (sy - 2.6f) / floors
        val bandH = (bandSpacing * 0.44f).coerceIn(0.6f, 1.4f)
        for (f in 0 until floors) {
            val yb = 2.2f + yMin + f * bandSpacing
            val yt = yb + bandH
            if (yt > yMin + sy - 0.6f) break
            // Front (+Z) & Back (-Z) segmented panes
            val panesX = ((sx - 1.4f) / 2.6f).toInt().coerceIn(2, 6)
            val stepX = (sx - 1.2f) / panesX
            for (p in 0 until panesX) {
                val x0 = cx - sx * 0.5f + 0.7f + p * stepX
                val x1 = x0 + stepX * 0.68f
                quad(x0, yb, cz + hz, x1, yb, cz + hz, x1, yt, cz + hz, x0, yt, cz + hz, windowColor)
                quad(x1, yb, cz - hz, x0, yb, cz - hz, x0, yt, cz - hz, x1, yt, cz - hz, windowColor)
            }
            val panesZ = ((sz - 1.4f) / 2.6f).toInt().coerceIn(2, 6)
            val stepZ = (sz - 1.2f) / panesZ
            for (p in 0 until panesZ) {
                val z0 = cz - sz * 0.5f + 0.7f + p * stepZ
                val z1 = z0 + stepZ * 0.68f
                quad(cx + hx, yb, z1, cx + hx, yb, z0, cx + hx, yt, z0, cx + hx, yt, z1, windowColor)
                quad(cx - hx, yb, z0, cx - hx, yb, z1, cx - hx, yt, z1, cx - hx, yt, z0, windowColor)
            }
        }
    }

    fun build(): GlMesh {
        val byteBuf = ByteBuffer.allocateDirect(count * 4).order(ByteOrder.nativeOrder())
        val fb = byteBuf.asFloatBuffer()
        fb.put(data, 0, count)
        fb.position(0)
        return GlMesh(fb, count / 10)
    }

    companion object {
        fun mulColor(argb: Int, factor: Float): Int {
            val a = Color.alpha(argb)
            val r = (Color.red(argb) * factor).toInt().coerceIn(0, 255)
            val g = (Color.green(argb) * factor).toInt().coerceIn(0, 255)
            val b = (Color.blue(argb) * factor).toInt().coerceIn(0, 255)
            return Color.argb(a, r, g, b)
        }
    }
}

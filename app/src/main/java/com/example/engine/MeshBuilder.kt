package com.example.engine

import android.graphics.Color
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Packed interleaved vertex mesh: [x, y, z, nx, ny, nz, r, g, b] (9 floats per vertex).
 */
class GlMesh(data: FloatArray) {
    val vertexCount: Int = data.size / 9
    val buffer: FloatBuffer = ByteBuffer.allocateDirect(data.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(data)
            position(0)
        }
}

class MeshBuilder(initialFloats: Int = 2048) {
    private var data = FloatArray(initialFloats)
    private var count = 0

    private fun ensure(extra: Int) {
        if (count + extra > data.size) {
            var newSize = data.size * 2
            while (newSize < count + extra) newSize *= 2
            data = data.copyOf(newSize)
        }
    }

    fun vertex(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, r: Float, g: Float, b: Float) {
        ensure(9)
        data[count++] = x
        data[count++] = y
        data[count++] = z
        data[count++] = nx
        data[count++] = ny
        data[count++] = nz
        data[count++] = r
        data[count++] = g
        data[count++] = b
    }

    fun tri(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        r: Float, g: Float, b: Float
    ) {
        val ux = x2 - x1; val uy = y2 - y1; val uz = z2 - z1
        val vx = x3 - x1; val vy = y3 - y1; val vz = z3 - z1
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        nx /= len; ny /= len; nz /= len
        vertex(x1, y1, z1, nx, ny, nz, r, g, b)
        vertex(x2, y2, z2, nx, ny, nz, r, g, b)
        vertex(x3, y3, z3, nx, ny, nz, r, g, b)
    }

    fun quad(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        x4: Float, y4: Float, z4: Float,
        r: Float, g: Float, b: Float
    ) {
        tri(x1, y1, z1, x2, y2, z2, x3, y3, z3, r, g, b)
        tri(x1, y1, z1, x3, y3, z3, x4, y4, z4, r, g, b)
    }

    fun box(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, colorInt: Int) {
        val r = Color.red(colorInt) / 255f
        val g = Color.green(colorInt) / 255f
        val b = Color.blue(colorInt) / 255f
        val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
        val x0 = cx - hx; val x1 = cx + hx
        val y0 = cy - hy; val y1 = cy + hy
        val z0 = cz - hz; val z1 = cz + hz
        // Front (+Z)
        quad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b)
        // Back (-Z)
        quad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b)
        // Right (+X)
        quad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r * 0.94f, g * 0.94f, b * 0.94f)
        // Left (-X)
        quad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r * 0.94f, g * 0.94f, b * 0.94f)
        // Top (+Y)
        quad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, (r * 1.06f).coerceAtMost(1f), (g * 1.06f).coerceAtMost(1f), (b * 1.06f).coerceAtMost(1f))
        // Bottom (-Y)
        quad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r * 0.72f, g * 0.72f, b * 0.72f)
    }

    /** Cylinder oriented along X axis (ideal for motorcycle wheels & axles). */
    fun wheelCylinder(cx: Float, cy: Float, cz: Float, radius: Float, width: Float, segments: Int, colorInt: Int) {
        val r = Color.red(colorInt) / 255f
        val g = Color.green(colorInt) / 255f
        val b = Color.blue(colorInt) / 255f
        val hw = width * 0.5f
        for (i in 0 until segments) {
            val a0 = (i.toDouble() / segments) * 2.0 * PI
            val a1 = ((i + 1).toDouble() / segments) * 2.0 * PI
            val y0 = cy + (cos(a0) * radius).toFloat()
            val z0 = cz + (sin(a0) * radius).toFloat()
            val y1 = cy + (cos(a1) * radius).toFloat()
            val z1 = cz + (sin(a1) * radius).toFloat()
            quad(cx - hw, y0, z0, cx + hw, y0, z0, cx + hw, y1, z1, cx - hw, y1, z1, r, g, b)
            tri(cx + hw, cy, cz, cx + hw, y1, z1, cx + hw, y0, z0, r * 0.9f, g * 0.9f, b * 0.9f)
            tri(cx - hw, cy, cz, cx - hw, y0, z0, cx - hw, y1, z1, r * 0.9f, g * 0.9f, b * 0.9f)
        }
    }

    /** Cone / volcano mountain peak with optional crater flat top. */
    fun volcanoCone(
        cx: Float, baseY: Float, cz: Float,
        baseRadius: Float, topRadius: Float, height: Float,
        segments: Int, baseColor: Int, peakColor: Int, ridgeAmp: Float = 0.08f
    ) {
        val br = Color.red(baseColor) / 255f; val bg = Color.green(baseColor) / 255f; val bb = Color.blue(baseColor) / 255f
        val pr = Color.red(peakColor) / 255f; val pg = Color.green(peakColor) / 255f; val pb = Color.blue(peakColor) / 255f
        val rings = 4
        for (ring in 0 until rings) {
            val t0 = ring.toFloat() / rings
            val t1 = (ring + 1).toFloat() / rings
            val rad0 = baseRadius + (topRadius - baseRadius) * (t0 * 0.85f + t0 * t0 * 0.15f)
            val rad1 = baseRadius + (topRadius - baseRadius) * (t1 * 0.85f + t1 * t1 * 0.15f)
            val y0 = baseY + height * t0
            val y1 = baseY + height * t1
            val cr = br + (pr - br) * t0
            val cg = bg + (pg - bg) * t0
            val cb = bb + (pb - bb) * t0
            for (i in 0 until segments) {
                val a0 = (i.toDouble() / segments) * 2.0 * PI
                val a1 = ((i + 1).toDouble() / segments) * 2.0 * PI
                val rMod0 = 1f + sin(a0 * 5.0 + ring * 0.9).toFloat() * ridgeAmp
                val rMod1 = 1f + sin(a1 * 5.0 + ring * 0.9).toFloat() * ridgeAmp
                val x00 = cx + (cos(a0) * rad0 * rMod0).toFloat()
                val z00 = cz + (sin(a0) * rad0 * rMod0).toFloat()
                val x01 = cx + (cos(a1) * rad0 * rMod1).toFloat()
                val z01 = cz + (sin(a1) * rad0 * rMod1).toFloat()
                val x10 = cx + (cos(a0) * rad1 * rMod0).toFloat()
                val z10 = cz + (sin(a0) * rad1 * rMod0).toFloat()
                val x11 = cx + (cos(a1) * rad1 * rMod1).toFloat()
                val z11 = cz + (sin(a1) * rad1 * rMod1).toFloat()
                quad(x00, y0, z00, x01, y0, z01, x11, y1, z11, x10, y1, z10, cr, cg, cb)
            }
        }
    }

    /** Vertical cylinder / disc for turntable, lamp posts, or tree trunks. */
    fun discY(cx: Float, y: Float, cz: Float, radius: Float, height: Float, segments: Int, colorInt: Int) {
        val r = Color.red(colorInt) / 255f
        val g = Color.green(colorInt) / 255f
        val b = Color.blue(colorInt) / 255f
        for (i in 0 until segments) {
            val a0 = (i.toDouble() / segments) * 2.0 * PI
            val a1 = ((i + 1).toDouble() / segments) * 2.0 * PI
            val x0 = cx + (cos(a0) * radius).toFloat()
            val z0 = cz + (sin(a0) * radius).toFloat()
            val x1 = cx + (cos(a1) * radius).toFloat()
            val z1 = cz + (sin(a1) * radius).toFloat()
            quad(x0, y, z0, x1, y, z1, x1, y + height, z1, x0, y + height, z0, r * 0.85f, g * 0.85f, b * 0.85f)
            tri(cx, y + height, cz, x1, y + height, z1, x0, y + height, z0, r, g, b)
        }
    }

    fun build(): GlMesh = GlMesh(data.copyOf(count))
}

object GuatemalanMeshFactory {
    fun buildUnitCube(colorInt: Int): GlMesh = MeshBuilder(324).apply {
        box(0f, 0f, 0f, 1f, 1f, 1f, colorInt)
    }.build()

    fun buildWheelTire(radius: Float, width: Float): GlMesh = MeshBuilder(1200).apply {
        wheelCylinder(0f, 0f, 0f, radius, width, 16, 0xFF171D22.toInt())
    }.build()

    fun buildWheelRim(radius: Float, width: Float, colorInt: Int): GlMesh = MeshBuilder(1200).apply {
        wheelCylinder(0f, 0f, 0f, radius * 0.64f, width + 0.02f, 12, colorInt)
        // Brake rotor disc accent
        wheelCylinder(width * 0.54f, 0f, 0f, radius * 0.44f, 0.02f, 10, 0xFFBAC8D4.toInt())
    }.build()

    fun buildTikalPyramid(): GlMesh = MeshBuilder(3600).apply {
        val limestone = 0xFFC5B9A3.toInt()
        val stoneDark = 0xFF918571.toInt()
        val accent = 0xFF7D715E.toInt()
        // 7 stepped Maya terraces like Templo I (El Gran Jaguar)
        var w = 38f
        var y = 0f
        for (tier in 0 until 7) {
            val h = 4.6f
            box(0f, y + h * 0.5f, 0f, w, h, w * 0.88f, if (tier % 2 == 0) limestone else stoneDark)
            y += h
            w -= 4.4f
        }
        // Central grand staircase
        for (s in 0 until 8) {
            box(0f, s * 4.0f + 2f, 18.5f - s * 1.45f, 9.2f, 4.2f, 2.4f, stoneDark)
        }
        // Roof comb temple sanctuary
        box(0f, y + 4.8f, 0f, 9.5f, 9.6f, 8.2f, limestone)
        box(0f, y + 12.6f, 0f, 6.8f, 6.2f, 3.2f, accent)
        // Dark temple doorway
        box(0f, y + 3.2f, 4.2f, 2.8f, 5.2f, 0.6f, 0xFF1E1A16.toInt())
    }.build()

    fun buildColonialArch(): GlMesh = MeshBuilder(2400).apply {
        // Iconic Antigua Guatemala Arco de Santa Catalina spanning the road
        val colonialYellow = 0xFFF2C14E.toInt()
        val trimWhite = 0xFFF8F4EB.toInt()
        val roofClay = 0xFF9E4427.toInt()
        box(-11.5f, 6.5f, 0f, 5.8f, 13f, 5.2f, colonialYellow)
        box(11.5f, 6.5f, 0f, 5.8f, 13f, 5.2f, colonialYellow)
        box(0f, 11.4f, 0f, 28.8f, 4.2f, 4.8f, colonialYellow)
        box(0f, 13.7f, 0f, 29.6f, 0.8f, 5.2f, trimWhite)
        // Clock belfry cupola
        box(0f, 16.0f, 0f, 5.2f, 4.0f, 4.0f, colonialYellow)
        box(0f, 18.5f, 0f, 4.6f, 1.4f, 4.0f, roofClay)
        box(0f, 16.0f, 2.15f, 2.1f, 2.1f, 0.25f, 0xFFFDFDFD.toInt())
        // Side trims
        box(-11.5f, 13.3f, 0f, 6.4f, 0.9f, 5.8f, roofClay)
        box(11.5f, 13.3f, 0f, 6.4f, 0.9f, 5.8f, roofClay)
    }.build()

    fun buildTorreReformador(): GlMesh = MeshBuilder(1800).apply {
        val steel = 0xFFBCC7D1.toInt()
        val base = 0xFF3F4C54.toInt()
        box(-5.5f, 5f, -5.5f, 2.2f, 10f, 2.2f, base)
        box(5.5f, 5f, -5.5f, 2.2f, 10f, 2.2f, base)
        box(-5.5f, 5f, 5.5f, 2.2f, 10f, 2.2f, base)
        box(5.5f, 5f, 5.5f, 2.2f, 10f, 2.2f, base)
        box(0f, 18f, 0f, 7.6f, 18f, 7.6f, steel)
        box(0f, 34f, 0f, 4.8f, 16f, 4.8f, steel)
        box(0f, 48f, 0f, 2.0f, 14f, 2.0f, 0xFFEF4444.toInt())
    }.build()

    fun buildPineTree(): GlMesh = MeshBuilder(1200).apply {
        box(0f, 2.6f, 0f, 0.7f, 5.2f, 0.7f, 0xFF5A3D29.toInt())
        volcanoCone(0f, 4.0f, 0f, 3.6f, 0.1f, 5.4f, 7, 0xFF14452F.toInt(), 0xFF216A49.toInt(), 0.06f)
        volcanoCone(0f, 7.2f, 0f, 2.7f, 0.1f, 4.8f, 7, 0xFF1A573B.toInt(), 0xFF2E855B.toInt(), 0.05f)
    }.build()

    fun buildPalmTree(): GlMesh = MeshBuilder(1200).apply {
        box(0f, 4.2f, 0f, 0.55f, 8.4f, 0.55f, 0xFF6B533B.toInt())
        for (i in 0 until 6) {
            val a = (i * PI / 3.0).toFloat()
            val fx = cos(a) * 2.2f
            val fz = sin(a) * 2.2f
            box(fx, 8.3f, fz, 2.2f, 0.25f, 0.85f, 0xFF2B7A4B.toInt())
        }
    }.build()

    fun buildGasStation(): GlMesh = MeshBuilder(1800).apply {
        val concrete = 0xFF475569.toInt()
        val canopy = 0xFF0EA5E9.toInt()
        val white = 0xFFF1F5F9.toInt()
        val amber = 0xFFFF7A2F.toInt()
        box(0f, 0.15f, 0f, 13f, 0.3f, 18f, concrete)
        box(-4.8f, 3.2f, -6f, 0.7f, 6.2f, 0.7f, white)
        box(4.8f, 3.2f, -6f, 0.7f, 6.2f, 0.7f, white)
        box(-4.8f, 3.2f, 6f, 0.7f, 6.2f, 0.7f, white)
        box(4.8f, 3.2f, 6f, 0.7f, 6.2f, 0.7f, white)
        box(0f, 6.6f, 0f, 12.6f, 1.3f, 16.4f, white)
        box(0f, 7.35f, 0f, 12.9f, 0.55f, 16.7f, canopy)
        box(0f, 6.1f, 0f, 12.2f, 0.25f, 16.0f, amber)
        // Pumps
        box(-2.2f, 1.3f, -2.5f, 0.9f, 2.0f, 1.2f, amber)
        box(-2.2f, 1.3f, 2.5f, 0.9f, 2.0f, 1.2f, amber)
    }.build()

    fun buildWorkshop(): GlMesh = MeshBuilder(1600).apply {
        box(0f, 3.4f, 0f, 12f, 6.8f, 15f, 0xFF283742.toInt())
        box(0f, 6.95f, 0f, 12.8f, 0.6f, 15.8f, 0xFFFF7A2F.toInt())
        box(-6.1f, 2.2f, 0f, 0.3f, 4.2f, 7.2f, 0xFF0F172A.toInt())
        box(-6.2f, 5.2f, 0f, 0.35f, 1.0f, 8.8f, 0xFF1CD9C8.toInt())
    }.build()

    fun buildColonialHouse(colorInt: Int): GlMesh = MeshBuilder(1200).apply {
        box(0f, 2.6f, 0f, 7.2f, 5.2f, 9.2f, colorInt)
        box(0f, 5.6f, 0f, 7.9f, 1.1f, 9.8f, 0xFF9E4427.toInt())
        box(-3.65f, 1.4f, 0f, 0.25f, 2.6f, 1.7f, 0xFF3E2A1E.toInt())
        box(-3.65f, 2.8f, 2.6f, 0.25f, 1.4f, 1.3f, 0xFF1E293B.toInt())
        box(-3.65f, 2.8f, -2.6f, 0.25f, 1.4f, 1.3f, 0xFF1E293B.toInt())
    }.build()

    fun buildSkyscraper(height: Float, colorInt: Int): GlMesh = MeshBuilder(900).apply {
        box(0f, height * 0.5f, 0f, 14f, height, 14f, colorInt)
        box(0f, height + 1.2f, 0f, 10f, 2.4f, 10f, 0xFF1CD9C8.toInt())
    }.build()

    fun buildTrafficMesh(type: TrafficType, bodyColor: Int): GlMesh = MeshBuilder(1800).apply {
        when (type) {
            TrafficType.CHICKEN_BUS -> {
                // Iconic colorful Guatemalan bus!
                box(0f, 1.65f, 0f, 2.55f, 2.2f, 8.8f, 0xFFFACC15.toInt())
                box(0f, 2.85f, 0f, 2.45f, 0.38f, 8.4f, 0xFFDC2626.toInt())
                box(0f, 1.35f, 0f, 2.62f, 0.38f, 8.85f, bodyColor)
                box(0f, 2.0f, 0f, 2.62f, 0.72f, 7.6f, 0xFF0F172A.toInt()) // windows band
                box(0f, 0.9f, -4.6f, 2.1f, 0.9f, 1.1f, 0xFFFACC15.toInt()) // front hood
                wheelCylinder(-1.25f, 0.55f, -2.7f, 0.55f, 0.35f, 10, 0xFF111827.toInt())
                wheelCylinder(1.25f, 0.55f, -2.7f, 0.55f, 0.35f, 10, 0xFF111827.toInt())
                wheelCylinder(-1.25f, 0.55f, 2.5f, 0.55f, 0.35f, 10, 0xFF111827.toInt())
                wheelCylinder(1.25f, 0.55f, 2.5f, 0.55f, 0.35f, 10, 0xFF111827.toInt())
            }
            TrafficType.TRUCK -> {
                box(0f, 1.9f, 1.0f, 2.45f, 2.5f, 5.8f, 0xFFE2E8F0.toInt())
                box(0f, 1.35f, -3.0f, 2.3f, 1.9f, 2.2f, bodyColor)
                box(0f, 1.75f, -3.6f, 2.15f, 0.75f, 1.2f, 0xFF0F172A.toInt())
                wheelCylinder(-1.2f, 0.5f, -3.0f, 0.5f, 0.3f, 10, 0xFF111827.toInt())
                wheelCylinder(1.2f, 0.5f, -3.0f, 0.5f, 0.3f, 10, 0xFF111827.toInt())
                wheelCylinder(-1.2f, 0.5f, 2.4f, 0.5f, 0.3f, 10, 0xFF111827.toInt())
                wheelCylinder(1.2f, 0.5f, 2.4f, 0.5f, 0.3f, 10, 0xFF111827.toInt())
            }
            TrafficType.PICKUP -> {
                box(0f, 0.9f, 0f, 2.0f, 0.85f, 4.9f, bodyColor)
                box(0f, 1.55f, -0.4f, 1.85f, 0.85f, 2.1f, bodyColor)
                box(0f, 1.58f, -0.4f, 1.9f, 0.52f, 1.7f, 0xFF0F172A.toInt())
                wheelCylinder(-0.98f, 0.42f, -1.55f, 0.42f, 0.28f, 10, 0xFF111827.toInt())
                wheelCylinder(0.98f, 0.42f, -1.55f, 0.42f, 0.28f, 10, 0xFF111827.toInt())
                wheelCylinder(-0.98f, 0.42f, 1.55f, 0.42f, 0.28f, 10, 0xFF111827.toInt())
                wheelCylinder(0.98f, 0.42f, 1.55f, 0.42f, 0.28f, 10, 0xFF111827.toInt())
            }
            TrafficType.MOTOTAXI -> {
                // Tuk-tuk popular across Antigua, Panajachel, Petén!
                box(0f, 1.05f, 0.2f, 1.35f, 1.45f, 2.2f, 0xFFDC2626.toInt())
                box(0f, 1.82f, 0.1f, 1.4f, 0.22f, 2.4f, 0xFFF8FAFC.toInt())
                box(0f, 0.6f, -0.8f, 1.15f, 0.7f, 0.9f, 0xFFFACC15.toInt())
                wheelCylinder(0f, 0.28f, -1.05f, 0.28f, 0.18f, 8, 0xFF111827.toInt())
                wheelCylinder(-0.66f, 0.28f, 0.75f, 0.28f, 0.18f, 8, 0xFF111827.toInt())
                wheelCylinder(0.66f, 0.28f, 0.75f, 0.28f, 0.18f, 8, 0xFF111827.toInt())
            }
            TrafficType.SEDAN -> {
                box(0f, 0.72f, 0f, 1.88f, 0.65f, 4.3f, bodyColor)
                box(0f, 1.24f, 0.1f, 1.66f, 0.56f, 2.25f, bodyColor)
                box(0f, 1.26f, 0.1f, 1.72f, 0.36f, 1.85f, 0xFF0F172A.toInt())
                wheelCylinder(-0.92f, 0.36f, -1.35f, 0.36f, 0.24f, 10, 0xFF111827.toInt())
                wheelCylinder(0.92f, 0.36f, -1.35f, 0.36f, 0.24f, 10, 0xFF111827.toInt())
                wheelCylinder(-0.92f, 0.36f, 1.35f, 0.36f, 0.24f, 10, 0xFF111827.toInt())
                wheelCylinder(0.92f, 0.36f, 1.35f, 0.36f, 0.24f, 10, 0xFF111827.toInt())
            }
        }
    }.build()

    fun buildBikeBodyMesh(category: com.example.data.BikeCategory, paintInt: Int, exhaustInt: Int): GlMesh = MeshBuilder(2400).apply {
        val darkMetal = 0xFF1F2A32.toInt()
        val chrome = 0xFFCBD5E1.toInt()
        val seatBlack = 0xFF15191D.toInt()

        // Engine block & chassis core
        box(0f, 0.58f, 0.05f, 0.38f, 0.42f, 0.72f, darkMetal)
        box(0f, 0.74f, 0.02f, 0.28f, 0.14f, 1.15f, 0xFF334155.toInt())
        // Swingarm
        box(-0.18f, 0.38f, 0.56f, 0.06f, 0.12f, 0.68f, chrome)
        box(0.18f, 0.38f, 0.56f, 0.06f, 0.12f, 0.68f, chrome)
        // Exhaust pipe
        box(0.24f, 0.46f, 0.62f, 0.11f, 0.13f, 0.85f, exhaustInt)
        if (category == com.example.data.BikeCategory.SPORT || category == com.example.data.BikeCategory.RACE) {
            box(-0.24f, 0.46f, 0.62f, 0.10f, 0.12f, 0.82f, exhaustInt)
        }

        // Fuel tank & body fairing per category
        when (category) {
            com.example.data.BikeCategory.SPORT, com.example.data.BikeCategory.RACE -> {
                box(0f, 0.96f, -0.14f, 0.46f, 0.32f, 0.68f, paintInt)
                box(0f, 0.78f, -0.58f, 0.52f, 0.48f, 0.62f, paintInt)
                box(0f, 1.12f, -0.78f, 0.40f, 0.24f, 0.34f, 0xCC99E5F5.toInt()) // windscreen
                if (category == com.example.data.BikeCategory.RACE) {
                    box(-0.34f, 0.84f, -0.74f, 0.22f, 0.05f, 0.18f, 0xFFFF7A2F.toInt()) // aero winglet
                    box(0.34f, 0.84f, -0.74f, 0.22f, 0.05f, 0.18f, 0xFFFF7A2F.toInt())
                }
                box(0f, 0.94f, 0.66f, 0.30f, 0.18f, 0.64f, paintInt) // tail cowl
            }
            com.example.data.BikeCategory.CROSS, com.example.data.BikeCategory.ENDURO -> {
                box(0f, 1.02f, -0.14f, 0.34f, 0.30f, 0.62f, paintInt)
                box(0f, 0.88f, -0.78f, 0.26f, 0.10f, 0.52f, paintInt) // high front fender
                box(0f, 1.04f, 0.62f, 0.26f, 0.16f, 0.72f, paintInt) // rear fender
                if (category == com.example.data.BikeCategory.ENDURO) {
                    box(0f, 1.24f, -0.66f, 0.34f, 0.38f, 0.18f, 0xFFCBD5E1.toInt()) // rally tower windscreen
                    box(-0.34f, 0.96f, 0.62f, 0.22f, 0.36f, 0.48f, darkMetal) // side cases
                    box(0.34f, 0.96f, 0.62f, 0.22f, 0.36f, 0.48f, darkMetal)
                }
            }
            com.example.data.BikeCategory.TOURING -> {
                box(0f, 0.94f, -0.12f, 0.54f, 0.36f, 0.74f, paintInt)
                box(0f, 1.02f, -0.64f, 0.66f, 0.56f, 0.56f, paintInt) // touring fairing
                box(0f, 1.40f, -0.68f, 0.58f, 0.42f, 0.08f, 0xCC99E5F5.toInt()) // tall screen
                box(-0.42f, 0.78f, 0.66f, 0.28f, 0.42f, 0.66f, paintInt) // panniers
                box(0.42f, 0.78f, 0.66f, 0.28f, 0.42f, 0.66f, paintInt)
                box(0f, 1.18f, 0.94f, 0.52f, 0.32f, 0.44f, paintInt) // top box
            }
            com.example.data.BikeCategory.STREET -> {
                box(0f, 0.96f, -0.14f, 0.44f, 0.30f, 0.64f, paintInt)
                box(-0.26f, 0.84f, -0.38f, 0.10f, 0.26f, 0.32f, paintInt) // radiator shrouds
                box(0.26f, 0.84f, -0.38f, 0.10f, 0.26f, 0.32f, paintInt)
                box(0f, 0.90f, 0.60f, 0.28f, 0.14f, 0.58f, paintInt)
            }
        }
        // Seat
        box(0f, 0.86f, 0.26f, 0.30f, 0.10f, 0.66f, seatBlack)
        // Front forks + handlebars
        box(-0.15f, 0.74f, -0.64f, 0.06f, 0.78f, 0.07f, chrome)
        box(0.15f, 0.74f, -0.64f, 0.06f, 0.78f, 0.07f, chrome)
        box(0f, 1.16f, -0.54f, 0.76f, 0.05f, 0.06f, darkMetal)
    }.build()

    fun buildTurntableMesh(): GlMesh = MeshBuilder(1200).apply {
        discY(0f, -0.22f, 0f, 2.75f, 0.22f, 28, 0xFF1A2B36.toInt())
        discY(0f, -0.02f, 0f, 2.38f, 0.02f, 28, 0xFF0E1820.toInt())
    }.build()
}

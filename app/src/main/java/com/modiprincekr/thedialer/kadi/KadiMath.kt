package com.modiprincekr.thedialer.kadi

import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class KadiVec3(val x: Float, val y: Float, val z: Float) {
    fun length(): Float = sqrt(x * x + y * y + z * z)

    fun normalized(): KadiVec3 {
        val len = length()
        return if (len < 1e-6f) KadiVec3(0f, 0f, 1f) else KadiVec3(x / len, y / len, z / len)
    }

    operator fun plus(o: KadiVec3): KadiVec3 = KadiVec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: KadiVec3): KadiVec3 = KadiVec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float): KadiVec3 = KadiVec3(x * s, y * s, z * s)
    infix fun dot(o: KadiVec3): Float = x * o.x + y * o.y + z * o.z
    infix fun cross(o: KadiVec3): KadiVec3 = KadiVec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x
    )
}

/**
 * Unit quaternion for gimbal-lock-free 360-degree 3D sphere rotation.
 */
data class KadiQuat(val w: Float, val x: Float, val y: Float, val z: Float) {
    fun normalized(): KadiQuat {
        val len = sqrt(w * w + x * x + y * y + z * z)
        return if (len < 1e-6f) IDENTITY else KadiQuat(w / len, x / len, y / len, z / len)
    }

    operator fun times(o: KadiQuat): KadiQuat = KadiQuat(
        w = w * o.w - x * o.x - y * o.y - z * o.z,
        x = w * o.x + x * o.w + y * o.z - z * o.y,
        y = w * o.y - x * o.z + y * o.w + z * o.x,
        z = w * o.z + x * o.y - y * o.x + z * o.w
    )

    fun rotate(v: KadiVec3): KadiVec3 {
        // q * (0, v) * q^-1 optimized form
        val u = KadiVec3(x, y, z)
        val t = (u cross v) * 2f
        return v + t * w + (u cross t)
    }

    fun slerp(target: KadiQuat, tRaw: Float): KadiQuat {
        val t = tRaw.coerceIn(0f, 1f)
        var bx = target.x
        var by = target.y
        var bz = target.z
        var bw = target.w
        var dot = w * bw + x * bx + y * by + z * bz
        if (dot < 0f) {
            dot = -dot
            bx = -bx
            by = -by
            bz = -bz
            bw = -bw
        }
        if (dot > 0.9995f) {
            return KadiQuat(
                w = w + (bw - w) * t,
                x = x + (bx - x) * t,
                y = y + (by - y) * t,
                z = z + (bz - z) * t
            ).normalized()
        }
        val theta0 = acos(dot.coerceIn(-1f, 1f))
        val sinTheta0 = sin(theta0)
        val theta = theta0 * t
        val sinTheta = sin(theta)
        val s0 = cos(theta) - dot * sinTheta / sinTheta0
        val s1 = sinTheta / sinTheta0
        return KadiQuat(
            w = s0 * w + s1 * bw,
            x = s0 * x + s1 * bx,
            y = s0 * y + s1 * by,
            z = s0 * z + s1 * bz
        ).normalized()
    }

    companion object {
        val IDENTITY = KadiQuat(1f, 0f, 0f, 0f)

        fun fromAxisAngle(axis: KadiVec3, radians: Float): KadiQuat {
            val n = axis.normalized()
            val half = radians * 0.5f
            val s = sin(half)
            return KadiQuat(cos(half), n.x * s, n.y * s, n.z * s).normalized()
        }

        /**
         * Returns the rotation quaternion that aligns [fromDir] onto +Z (facing the viewer).
         */
        fun lookAtFront(dir: KadiVec3): KadiQuat {
            val from = dir.normalized()
            val to = KadiVec3(0f, 0f, 1f)
            val d = (from dot to).coerceIn(-1f, 1f)
            if (d > 0.9999f) return IDENTITY
            if (d < -0.9999f) return fromAxisAngle(KadiVec3(0f, 1f, 0f), PI.toFloat())
            val axis = (from cross to).normalized()
            val angle = acos(d)
            return fromAxisAngle(axis, angle)
        }
    }
}

object KadiPlacement {
    private const val GOLDEN_ANGLE = 2.3999632f // pi * (3 - sqrt(5))

    /**
     * Generates decorative evenly-distributed unit points on the central "Me" sphere.
     */
    fun fibonacciSpherePoints(count: Int): List<KadiVec3> {
        if (count <= 0) return emptyList()
        return (0 until count).map { i ->
            val y = 1f - (i.toFloat() / (count - 1).coerceAtLeast(1)) * 2f
            val radius = sqrt((1f - y * y).coerceAtLeast(0f))
            val theta = GOLDEN_ANGLE * i
            KadiVec3(cos(theta) * radius, y, sin(theta) * radius).normalized()
        }
    }

    /**
     * Picks a well-spaced unit direction for a direct Level-1 contact attached to `Me`,
     * maximizing minimum angular distance from existing Level-1 pins.
     */
    fun nextLevel1Direction(existingDirs: List<KadiVec3>): KadiVec3 {
        if (existingDirs.isEmpty()) {
            // Start first contact slightly upper-right on the front hemisphere for immediate clarity
            return KadiVec3(0.68f, -0.34f, 0.65f).normalized()
        }
        val candidates = fibonacciSpherePoints(maxOf(48, existingDirs.size * 6))
        var best = candidates.first()
        var bestScore = -1f
        for (cand in candidates) {
            val minDist = existingDirs.minOf { existing ->
                val d = (cand dot existing.normalized()).coerceIn(-1f, 1f)
                acos(d)
            }
            // Slight preference for front-facing slots early on while still spreading 360 degrees
            val frontBias = if (existingDirs.size < 6) cand.z * 0.08f else 0f
            val score = minDist + frontBias
            if (score > bestScore) {
                bestScore = score
                best = cand
            }
        }
        return best.normalized()
    }

    /**
     * Fans a Level-2+ child outward from its parent's direction vector with golden-angle
     * orthogonal spread so multi-child branches never overlap.
     */
    fun nextChildBranch(
        parentDir: KadiVec3,
        parentRadial: Float,
        siblingIndex: Int
    ): Pair<KadiVec3, Float> {
        val base = parentDir.normalized()
        val refUp = if (kotlin.math.abs(base.y) < 0.85f) KadiVec3(0f, 1f, 0f) else KadiVec3(1f, 0f, 0f)
        val u = (base cross refUp).normalized()
        val v = (base cross u).normalized()
        val azimuth = GOLDEN_ANGLE * (siblingIndex + 1)
        val spread = (0.34f + (siblingIndex / 4) * 0.14f).coerceAtMost(0.72f)
        val dir = (base + (u * cos(azimuth) + v * sin(azimuth)) * spread).normalized()
        val nextRadial = (parentRadial + 0.68f + (siblingIndex % 2) * 0.14f).coerceAtMost(4.4f)
        return dir to nextRadial
    }
}

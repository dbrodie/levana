/*
 * Minimal port of Material Color Utilities' HCT colour space (hct/cam16, hct/viewing_conditions,
 * hct/hct_solver, utils/color_utils and blend/Blend.harmonize), from
 * @material/material-color-utilities 0.4.0.
 *
 * Copyright 2021 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package ninja.doskey.app.levana.ui.theme

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A colour in Material's HCT space: CAM16 [hue] and [chroma], and [tone] (CIE L*). Only what
 * [calendarDisplayColor] needs: reading a colour, solving a hue/chroma/tone back to sRGB, and
 * [harmonize]. Results match MCU's.
 */
internal class Hct private constructor(val hue: Double, val chroma: Double, val tone: Double, val argb: Int) {

    companion object {
        fun fromInt(argb: Int): Hct {
            val (hue, chroma) = Cam16.hueAndChroma(argb)
            return Hct(hue, chroma, ColorUtils.lstarFromArgb(argb), argb)
        }

        /** The sRGB colour nearest [hue], [chroma] and [tone]; chroma is reduced if out of gamut. */
        fun from(hue: Double, chroma: Double, tone: Double): Hct =
            fromInt(HctSolver.solveToInt(hue, chroma, tone))

        /** MCU `Blend.harmonize`: [design]'s hue turned toward [source]'s by half the gap, at most 15°. */
        fun harmonize(design: Int, source: Int): Int {
            val from = fromInt(design)
            val to = fromInt(source)
            val difference = differenceDegrees(from.hue, to.hue)
            val rotation = min(difference * 0.5, 15.0)
            val hue = sanitizeDegrees(from.hue + rotation * rotationDirection(from.hue, to.hue))
            return HctSolver.solveToInt(hue, from.chroma, from.tone)
        }

        fun differenceDegrees(a: Double, b: Double): Double = 180.0 - abs(abs(a - b) - 180.0)

        private fun rotationDirection(from: Double, to: Double): Double =
            if (sanitizeDegrees(to - from) <= 180.0) 1.0 else -1.0

        internal fun sanitizeDegrees(degrees: Double): Double {
            val d = degrees % 360.0
            return if (d < 0) d + 360.0 else d
        }
    }
}

private object ColorUtils {
    private val WHITE_POINT_D65 = doubleArrayOf(95.047, 100.0, 108.883)

    fun argbFromRgb(r: Int, g: Int, b: Int): Int =
        (255 shl 24) or ((r and 255) shl 16) or ((g and 255) shl 8) or (b and 255)

    fun argbFromLinrgb(linrgb: DoubleArray): Int =
        argbFromRgb(delinearized(linrgb[0]), delinearized(linrgb[1]), delinearized(linrgb[2]))

    fun argbFromLstar(lstar: Double): Int {
        val component = delinearized(yFromLstar(lstar))
        return argbFromRgb(component, component, component)
    }

    fun lstarFromArgb(argb: Int): Double {
        val y = 0.2126 * linearized(argb shr 16 and 255) +
            0.7152 * linearized(argb shr 8 and 255) +
            0.0722 * linearized(argb and 255)
        return 116.0 * labF(y / 100.0) - 16.0
    }

    fun yFromLstar(lstar: Double): Double = 100.0 * labInvf((lstar + 16.0) / 116.0)

    /** An sRGB channel (0–255) as linear RGB (0–100). */
    fun linearized(component: Int): Double {
        val n = component / 255.0
        return if (n <= 0.040449936) n / 12.92 * 100.0 else ((n + 0.055) / 1.055).pow(2.4) * 100.0
    }

    /** Linear RGB (0–100) as an sRGB channel (0–255). */
    fun delinearized(component: Double): Int {
        val n = component / 100.0
        val d = if (n <= 0.0031308) n * 12.92 else 1.055 * n.pow(1.0 / 2.4) - 0.055
        return (d * 255.0).roundToInt().coerceIn(0, 255)
    }

    fun whitePointD65(): DoubleArray = WHITE_POINT_D65

    private fun labF(t: Double): Double {
        val e = 216.0 / 24389.0
        val kappa = 24389.0 / 27.0
        return if (t > e) cbrt(t) else (kappa * t + 16) / 116
    }

    private fun labInvf(ft: Double): Double {
        val e = 216.0 / 24389.0
        val kappa = 24389.0 / 27.0
        val ft3 = ft * ft * ft
        return if (ft3 > e) ft3 else (116 * ft - 16) / kappa
    }
}

/** MCU's default viewing conditions (sRGB, D65, 200 / π lux background at L* 50, average surround). */
private object ViewingConditions {
    val n: Double
    val aw: Double
    val nbb: Double
    val ncb: Double
    val c: Double
    val nc: Double
    val rgbD: DoubleArray
    val fl: Double
    val fLRoot: Double
    val z: Double

    init {
        val xyz = ColorUtils.whitePointD65()
        val adaptingLuminance = 200.0 / Math.PI * ColorUtils.yFromLstar(50.0) / 100.0
        val backgroundLstar = 50.0
        val surround = 2.0
        val rW = xyz[0] * 0.401288 + xyz[1] * 0.650173 + xyz[2] * -0.051461
        val gW = xyz[0] * -0.250268 + xyz[1] * 1.204414 + xyz[2] * 0.045854
        val bW = xyz[0] * -0.002079 + xyz[1] * 0.048952 + xyz[2] * 0.953127
        val f = 0.8 + surround / 10.0
        c = if (f >= 0.9) lerp(0.59, 0.69, (f - 0.9) * 10.0) else lerp(0.525, 0.59, (f - 0.8) * 10.0)
        val d = (f * (1.0 - 1.0 / 3.6 * exp((-adaptingLuminance - 42.0) / 92.0))).coerceIn(0.0, 1.0)
        nc = f
        rgbD = doubleArrayOf(d * (100.0 / rW) + 1.0 - d, d * (100.0 / gW) + 1.0 - d, d * (100.0 / bW) + 1.0 - d)
        val k = 1.0 / (5.0 * adaptingLuminance + 1.0)
        val k4 = k * k * k * k
        val k4F = 1.0 - k4
        fl = k4 * adaptingLuminance + 0.1 * k4F * k4F * cbrt(5.0 * adaptingLuminance)
        n = ColorUtils.yFromLstar(backgroundLstar) / xyz[1]
        z = 1.48 + sqrt(n)
        nbb = 0.725 / n.pow(0.2)
        ncb = nbb
        val factors = doubleArrayOf(
            (fl * rgbD[0] * rW / 100.0).pow(0.42),
            (fl * rgbD[1] * gW / 100.0).pow(0.42),
            (fl * rgbD[2] * bW / 100.0).pow(0.42),
        )
        val rgbA = DoubleArray(3) { 400.0 * factors[it] / (factors[it] + 27.13) }
        aw = (2.0 * rgbA[0] + rgbA[1] + 0.05 * rgbA[2]) * nbb
        fLRoot = fl.pow(0.25)
    }

    private fun lerp(start: Double, stop: Double, amount: Double) = (1.0 - amount) * start + amount * stop
}

private object Cam16 {
    /** CAM16 hue (degrees) and chroma of [argb] in the default viewing conditions. */
    fun hueAndChroma(argb: Int): Pair<Double, Double> {
        val vc = ViewingConditions
        val redL = ColorUtils.linearized(argb shr 16 and 255)
        val greenL = ColorUtils.linearized(argb shr 8 and 255)
        val blueL = ColorUtils.linearized(argb and 255)
        val x = 0.41233895 * redL + 0.35762064 * greenL + 0.18051042 * blueL
        val y = 0.2126 * redL + 0.7152 * greenL + 0.0722 * blueL
        val z = 0.01932141 * redL + 0.11916382 * greenL + 0.95034478 * blueL
        val rD = vc.rgbD[0] * (0.401288 * x + 0.650173 * y - 0.051461 * z)
        val gD = vc.rgbD[1] * (-0.250268 * x + 1.204414 * y + 0.045854 * z)
        val bD = vc.rgbD[2] * (-0.002079 * x + 0.048952 * y + 0.953127 * z)
        val rA = adapt(rD)
        val gA = adapt(gD)
        val bA = adapt(bD)
        val a = (11.0 * rA + -12.0 * gA + bA) / 11.0
        val b = (rA + gA - 2.0 * bA) / 9.0
        val u = (20.0 * rA + 20.0 * gA + 21.0 * bA) / 20.0
        val p2 = (40.0 * rA + 20.0 * gA + bA) / 20.0
        val hue = Hct.sanitizeDegrees(Math.toDegrees(atan2(b, a)))
        val ac = p2 * vc.nbb
        val j = 100.0 * (ac / vc.aw).pow(vc.c * vc.z)
        val huePrime = if (hue < 20.14) hue + 360 else hue
        val eHue = 0.25 * (cos(Math.toRadians(huePrime) + 2.0) + 3.8)
        val p1 = 50000.0 / 13.0 * eHue * vc.nc * vc.ncb
        val t = p1 * sqrt(a * a + b * b) / (u + 0.305)
        val alpha = t.pow(0.9) * (1.64 - 0.29.pow(vc.n)).pow(0.73)
        return hue to alpha * sqrt(j / 100.0)
    }

    private fun adapt(component: Double): Double {
        val af = (ViewingConditions.fl * abs(component) / 100.0).pow(0.42)
        return sign(component) * 400.0 * af / (af + 27.13)
    }
}

/** MCU's `HctSolver.solveToInt`: the sRGB colour for a CAM16 hue and chroma at an L* tone. */
private object HctSolver {
    private val SCALED_DISCOUNT_FROM_LINRGB = arrayOf(
        doubleArrayOf(0.001200833568784504, 0.002389694492170889, 0.0002795742885861124),
        doubleArrayOf(0.0005891086651375999, 0.0029785502573438758, 0.0003270666104008398),
        doubleArrayOf(0.00010146692491640572, 0.0005364214359186694, 0.0032979401770712076),
    )
    private val LINRGB_FROM_SCALED_DISCOUNT = arrayOf(
        doubleArrayOf(1373.2198709594231, -1100.4251190754821, -7.278681089101213),
        doubleArrayOf(-271.815969077903, 559.6580465940733, -32.46047482791194),
        doubleArrayOf(1.9622899599665666, -57.173814538844006, 308.7233197812385),
    )
    private val Y_FROM_LINRGB = doubleArrayOf(0.2126, 0.7152, 0.0722)

    // The linear RGB value (0–100) halfway between each pair of adjacent sRGB channel values;
    // MCU ships these as a literal table
    private val CRITICAL_PLANES = DoubleArray(255) { i ->
        val n = (i + 0.5) / 255.0
        (if (n <= 0.040449936) n / 12.92 else ((n + 0.055) / 1.055).pow(2.4)) * 100.0
    }

    fun solveToInt(hueDegrees: Double, chroma: Double, lstar: Double): Int {
        if (chroma < 0.0001 || lstar < 0.0001 || lstar > 99.9999) return ColorUtils.argbFromLstar(lstar)
        val hueRadians = Math.toRadians(Hct.sanitizeDegrees(hueDegrees))
        val y = ColorUtils.yFromLstar(lstar)
        val exact = findResultByJ(hueRadians, chroma, y)
        if (exact != 0) return exact
        return ColorUtils.argbFromLinrgb(bisectToLimit(y, hueRadians))
    }

    private fun sanitizeRadians(angle: Double) = (angle + Math.PI * 8) % (Math.PI * 2)

    private fun trueDelinearized(component: Double): Double {
        val n = component / 100.0
        val d = if (n <= 0.0031308) n * 12.92 else 1.055 * n.pow(1.0 / 2.4) - 0.055
        return d * 255.0
    }

    private fun chromaticAdaptation(component: Double): Double {
        val af = abs(component).pow(0.42)
        return sign(component) * 400.0 * af / (af + 27.13)
    }

    private fun hueOf(linrgb: DoubleArray): Double {
        val sd = multiply(linrgb, SCALED_DISCOUNT_FROM_LINRGB)
        val rA = chromaticAdaptation(sd[0])
        val gA = chromaticAdaptation(sd[1])
        val bA = chromaticAdaptation(sd[2])
        return atan2((rA + gA - 2.0 * bA) / 9.0, (11.0 * rA + -12.0 * gA + bA) / 11.0)
    }

    private fun areInCyclicOrder(a: Double, b: Double, c: Double) = sanitizeRadians(b - a) < sanitizeRadians(c - a)

    private fun setCoordinate(source: DoubleArray, coordinate: Double, target: DoubleArray, axis: Int): DoubleArray {
        val t = (coordinate - source[axis]) / (target[axis] - source[axis])
        return DoubleArray(3) { source[it] + (target[it] - source[it]) * t }
    }

    private fun isBounded(x: Double) = x in 0.0..100.0

    private fun nthVertex(y: Double, n: Int): DoubleArray {
        val (kR, kG, kB) = Triple(Y_FROM_LINRGB[0], Y_FROM_LINRGB[1], Y_FROM_LINRGB[2])
        val coordA = if (n % 4 <= 1) 0.0 else 100.0
        val coordB = if (n % 2 == 0) 0.0 else 100.0
        val none = doubleArrayOf(-1.0, -1.0, -1.0)
        return when {
            n < 4 -> { val r = (y - coordA * kG - coordB * kB) / kR; if (isBounded(r)) doubleArrayOf(r, coordA, coordB) else none }
            n < 8 -> { val g = (y - coordB * kR - coordA * kB) / kG; if (isBounded(g)) doubleArrayOf(coordB, g, coordA) else none }
            else -> { val b = (y - coordA * kR - coordB * kG) / kB; if (isBounded(b)) doubleArrayOf(coordA, coordB, b) else none }
        }
    }

    private fun bisectToSegment(y: Double, targetHue: Double): Pair<DoubleArray, DoubleArray> {
        var left = doubleArrayOf(-1.0, -1.0, -1.0)
        var right = left
        var leftHue = 0.0
        var rightHue = 0.0
        var initialized = false
        var uncut = true
        for (n in 0 until 12) {
            val mid = nthVertex(y, n)
            if (mid[0] < 0) continue
            val midHue = hueOf(mid)
            if (!initialized) {
                left = mid; right = mid; leftHue = midHue; rightHue = midHue; initialized = true
                continue
            }
            if (uncut || areInCyclicOrder(leftHue, midHue, rightHue)) {
                uncut = false
                if (areInCyclicOrder(leftHue, targetHue, midHue)) {
                    right = mid; rightHue = midHue
                } else {
                    left = mid; leftHue = midHue
                }
            }
        }
        return left to right
    }

    private fun bisectToLimit(y: Double, targetHue: Double): DoubleArray {
        var (left, right) = bisectToSegment(y, targetHue)
        var leftHue = hueOf(left)
        for (axis in 0 until 3) {
            if (left[axis] != right[axis]) {
                var lPlane: Int
                var rPlane: Int
                if (left[axis] < right[axis]) {
                    lPlane = floor(trueDelinearized(left[axis]) - 0.5).toInt()
                    rPlane = ceil(trueDelinearized(right[axis]) - 0.5).toInt()
                } else {
                    lPlane = ceil(trueDelinearized(left[axis]) - 0.5).toInt()
                    rPlane = floor(trueDelinearized(right[axis]) - 0.5).toInt()
                }
                for (i in 0 until 8) {
                    if (abs(rPlane - lPlane) <= 1) break
                    val mPlane = floor((lPlane + rPlane) / 2.0).toInt()
                    val mid = setCoordinate(left, CRITICAL_PLANES[mPlane], right, axis)
                    val midHue = hueOf(mid)
                    if (areInCyclicOrder(leftHue, targetHue, midHue)) {
                        right = mid; rPlane = mPlane
                    } else {
                        left = mid; leftHue = midHue; lPlane = mPlane
                    }
                }
            }
        }
        return DoubleArray(3) { (left[it] + right[it]) / 2 }
    }

    private fun inverseChromaticAdaptation(adapted: Double): Double {
        val a = abs(adapted)
        val base = max(0.0, 27.13 * a / (400.0 - a))
        return sign(adapted) * base.pow(1.0 / 0.42)
    }

    private fun findResultByJ(hueRadians: Double, chroma: Double, y: Double): Int {
        val vc = ViewingConditions
        var j = sqrt(y) * 11.0
        val tInnerCoeff = 1 / (1.64 - 0.29.pow(vc.n)).pow(0.73)
        val eHue = 0.25 * (cos(hueRadians + 2.0) + 3.8)
        val p1 = eHue * (50000.0 / 13.0) * vc.nc * vc.ncb
        val hSin = sin(hueRadians)
        val hCos = cos(hueRadians)
        for (round in 0 until 5) {
            val jNormalized = j / 100.0
            val alpha = if (chroma == 0.0 || j == 0.0) 0.0 else chroma / sqrt(jNormalized)
            val t = (alpha * tInnerCoeff).pow(1.0 / 0.9)
            val ac = vc.aw * jNormalized.pow(1.0 / vc.c / vc.z)
            val p2 = ac / vc.nbb
            val gamma = 23.0 * (p2 + 0.305) * t / (23.0 * p1 + 11 * t * hCos + 108.0 * t * hSin)
            val a = gamma * hCos
            val b = gamma * hSin
            val rA = (460.0 * p2 + 451.0 * a + 288.0 * b) / 1403.0
            val gA = (460.0 * p2 - 891.0 * a - 261.0 * b) / 1403.0
            val bA = (460.0 * p2 - 220.0 * a - 6300.0 * b) / 1403.0
            val linrgb = multiply(
                doubleArrayOf(inverseChromaticAdaptation(rA), inverseChromaticAdaptation(gA), inverseChromaticAdaptation(bA)),
                LINRGB_FROM_SCALED_DISCOUNT,
            )
            if (linrgb[0] < 0 || linrgb[1] < 0 || linrgb[2] < 0) return 0
            val fnj = Y_FROM_LINRGB[0] * linrgb[0] + Y_FROM_LINRGB[1] * linrgb[1] + Y_FROM_LINRGB[2] * linrgb[2]
            if (fnj <= 0) return 0
            if (round == 4 || abs(fnj - y) < 0.002) {
                if (linrgb[0] > 100.01 || linrgb[1] > 100.01 || linrgb[2] > 100.01) return 0
                return ColorUtils.argbFromLinrgb(linrgb)
            }
            j -= (fnj - y) * j / (2 * fnj)
        }
        return 0
    }

    private fun multiply(row: DoubleArray, m: Array<DoubleArray>) = DoubleArray(3) {
        row[0] * m[it][0] + row[1] * m[it][1] + row[2] * m[it][2]
    }
}

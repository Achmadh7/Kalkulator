package com.uiui.calculator.theme

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import kotlin.math.PI

object GlassSpring {
    private const val TAU = 2.0 * PI

    // stiffness = (2π / response)^2 assuming mass = 1.
    fun stiffnessFromResponse(response: Double): Float {
        val safeResponse = response.coerceAtLeast(1e-3)
        val omega = TAU / safeResponse
        return (omega * omega).toFloat()
    }

    fun dampingRatioFromBounce(bounce: Double): Float {
        val ratio = when {
            bounce <= -1.0 -> 2.0
            bounce < 0.0 -> 1.0 / (bounce + 1.0)
            bounce == 0.0 -> 1.0
            bounce <= 1.0 -> 1.0 - bounce
            else -> 0.05
        }
        return ratio.toFloat().coerceAtLeast(0.05f)
    }

    fun <T> fromResponse(
        response: Double,
        dampingRatio: Double,
        visibilityThreshold: T? = null
    ): SpringSpec<T> = spring(
        dampingRatio = dampingRatio.toFloat().coerceAtLeast(0.05f),
        stiffness = stiffnessFromResponse(response),
        visibilityThreshold = visibilityThreshold
    )

    fun <T> fromDurationBounce(
        duration: Double = 0.5,
        bounce: Double = 0.0,
        visibilityThreshold: T? = null
    ): SpringSpec<T> = spring(
        dampingRatio = dampingRatioFromBounce(bounce),
        stiffness = stiffnessFromResponse(duration),
        visibilityThreshold = visibilityThreshold
    )

    fun <T> flexPress(): SpringSpec<T> = fromResponse(response = 0.40, dampingRatio = 0.55)
    fun <T> flexRelease(): SpringSpec<T> = fromResponse(response = 0.40, dampingRatio = 0.375)
    fun <T> flexTracking(): SpringSpec<T> = fromResponse(response = 0.262, dampingRatio = 0.625)
    fun <T> glassMorph(): SpringSpec<T> = fromResponse(response = 0.38, dampingRatio = 0.82)
    fun <T> sheet(): SpringSpec<T> = fromResponse(response = 0.42, dampingRatio = 0.86)
    fun <T> colorTransition(): SpringSpec<T> = fromResponse(response = 0.28, dampingRatio = 0.90)
}

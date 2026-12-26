package com.charm.launcher;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.SystemClock;
import android.util.Log;
import android.view.Display;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.View;
import android.view.animation.OvershootInterpolator;

/**
 * Gemini Charm — Living 4-Color Molded-Glass Gemini Agent Spark in native AGSL GPU:
 * - Iconic pill-rounded 4-point concave Spark silhouette with dual studio specular ribbons
 * - Gravity/accelerometer tilt parallax, jelly squish, and concentric shimmer ripples
 * - Reactive musical groove (rhythmic bounce, sway, pulsing sound-wave rings, album-art rim harmony)
 * - Widget-aware visual personalities (Clock serene, Now Playing groove/vinyl halo,
 *   Calendar orbital focus ring + satellite spark, Weather live sun/cloud/rain/snow/storm aura,
 *   and calm warm Nightstand ember mode)
 * - Immediate playful bounce + directional twirl + color-matched shimmer ripple on widget switches
 *   and launcher selections
 */
final class OrbView extends View {
    enum State { IDLE, CHARGING, CONNECTING }

    static final int MOOD_CLOCK = 0;
    static final int MOOD_MEDIA = 1;
    static final int MOOD_CALENDAR = 2;
    static final int MOOD_WEATHER = 3;
    static final int MOOD_NIGHT = 4;

    private static final String TAG = "CharmOrb";
    private static final long FRAME_MS = 22L;

    private static final String AGSL_SRC =
            "uniform float2 uRes;\n" +
            "uniform float  uTime;\n" +
            "uniform float  uRadius;\n" +
            "uniform float  uEnergy;\n" +
            "uniform float  uCharge;\n" +
            "uniform float  uSquish;\n" +
            "uniform float  uRipple;\n" +
            "uniform float3 uRippleColor;\n" +
            "uniform float  uSpin;\n" +
            "uniform float2 uTouch;\n" +
            "uniform float2 uTilt;\n" +
            "uniform float3 uMoodTint;\n" +
            "uniform float  uMoodMix;\n" +
            "uniform float  uAlertPulse;\n" +
            "uniform float  uBeat;\n" +
            "uniform float4 uMoodWeights;\n" + // x=media, y=calendar, z=weather, w=night
            "uniform float  uWeatherStyle;\n" + // 0=sunny, 1=cloudy, 2=rain, 3=snow, 4=storm
            "uniform float  uReactY;\n" +
            "\n" +
            "float2 rot2(float2 v, float a) {\n" +
            "    float s = sin(a), c = cos(a);\n" +
            "    return float2(v.x * c - v.y * s, v.x * s + v.y * c);\n" +
            "}\n" +
            "\n" +
            "// Plump rounded-tip 4-point Gemini Agent Spark field (blunted friendly pill tips, sleek waist)\n" +
            "float geminiSparkField(float2 p) {\n" +
            "    float e = 0.0075;\n" +
            "    float hp = 0.200;\n" +
            "    float fTip = pow(1.0 + e, hp) + pow(e, hp);\n" +
            "    float f = pow(p.x * p.x + e, hp) + pow(p.y * p.y + e, hp);\n" +
            "    return f / fTip;\n" +
            "}\n" +
            "\n" +
            "// Exact 3-stop Vega cast-glow falloff: 0%->1.0, 36%->0.72, 70%->0.30, 100%->0.0\n" +
            "float vegaGlowFalloff(float d) {\n" +
            "    float t = clamp(d, 0.0, 1.0);\n" +
            "    if (t < 0.36) return mix(1.0, 0.72, t / 0.36);\n" +
            "    if (t < 0.70) return mix(0.72, 0.30, (t - 0.36) / 0.34);\n" +
            "    return mix(0.30, 0.0, (t - 0.70) / 0.30);\n" +
            "}\n" +
            "\n" +
            "half4 main(float2 fragCoord) {\n" +
            "    float2 center = uRes * 0.5;\n" +
            "    float2 uv = (fragCoord - center) / max(1.0, uRadius);\n" +
            "    float2 halfBox = (uRes * 0.5) / max(1.0, uRadius);\n" +
            "    float rLen = length(uv);\n" +
            "\n" +
            "    float wMedia   = uMoodWeights.x;\n" +
            "    float wCal     = uMoodWeights.y;\n" +
            "    float wWeather = uMoodWeights.z;\n" +
            "    float wNight   = uMoodWeights.w;\n" +
            "    float calmMask = 1.0 - wNight;\n" +
            "\n" +
            "    // Musical beat pulse (~117 BPM snappy kick + half-time playful sway)\n" +
            "    float beat = uBeat * calmMask;\n" +
            "    float beatPhase = fract(uTime * 1.95);\n" +
            "    float beatHit = exp(-beatPhase * 4.5) * smoothstep(0.0, 0.08, beatPhase);\n" +
            "    float musicSway = sin(uTime * 3.063);\n" +
            "\n" +
            "    // Characterful 7.6s animation loop: calm hover -> anticipation tuck -> slow 90-deg twirl -> elastic settle\n" +
            "    float cyc = fract((uTime + 1.8) / 7.6);\n" +
            "    float turn = 0.0;\n" +
            "    float turnSquish = 0.0;\n" +
            "    float colorSlosh = 0.0;\n" +
            "    if (cyc >= 0.56 && cyc < 0.65) {\n" +
            "        float a = (cyc - 0.56) / 0.09;\n" +
            "        float s = a * a * (3.0 - 2.0 * a);\n" +
            "        turn = -0.11 * s;\n" +
            "        turnSquish = 0.22 * s;\n" +
            "    } else if (cyc >= 0.65 && cyc < 0.89) {\n" +
            "        float b = (cyc - 0.65) / 0.24;\n" +
            "        float e = b * b * b * (b * (b * 6.0 - 15.0) + 10.0);\n" +
            "        turn = mix(-0.11, 1.645, e);\n" +
            "        turnSquish = 0.22 * (1.0 - b) * (1.0 - b) - 0.14 * sin(b * 3.14159265);\n" +
            "        colorSlosh = 0.30 * sin(b * 3.14159265);\n" +
            "    } else if (cyc >= 0.89) {\n" +
            "        float d = (cyc - 0.89) / 0.11;\n" +
            "        float s = d * d * (3.0 - 2.0 * d);\n" +
            "        turn = mix(1.645, 1.5707963, s);\n" +
            "        turnSquish = 0.10 * sin(d * 3.14159265);\n" +
            "    }\n" +
            "    // Suppress idle twirl in calm Nightstand mode or while actively grooving to music\n" +
            "    float twirlGate = calmMask * (1.0 - beat * 0.65);\n" +
            "    turn *= twirlGate;\n" +
            "    turnSquish *= twirlGate;\n" +
            "    colorSlosh = colorSlosh * twirlGate + 0.32 * musicSway * beat;\n" +
            "\n" +
            "    // Sunny weather adds buoyant lift; Calendar keeps a slightly steadier poised float\n" +
            "    float isSunny = 1.0 - step(0.5, uWeatherStyle);\n" +
            "    float hoverAmp = mix(0.026, 0.015, wCal * 0.8 + wNight * 0.5);\n" +
            "    float hoverSpeed = mix(1.15, 0.68, wNight);\n" +
            "    float hoverY = sin(uTime * hoverSpeed) * hoverAmp\n" +
            "                 + sin(uTime * 3.1) * 0.022 * uAlertPulse * calmMask\n" +
            "                 - 0.052 * beatHit * beat\n" +
            "                 - 0.030 * isSunny * wWeather * calmMask\n" +
            "                 + uReactY;\n" +
            "    float hoverX = 0.044 * musicSway * beat;\n" +
            "    float2 tiltShift = uTilt * float2(0.24, 0.16);\n" +
            "    float musicSquish = (0.28 * beatHit - 0.09 * (1.0 - beatHit)) * beat;\n" +
            "    float totalSquish = clamp(uSquish + turnSquish * (1.0 - uEnergy * 0.7) + musicSquish, -0.38, 1.18);\n" +
            "    float sx = 1.0 + 0.16 * totalSquish;\n" +
            "    float sy = 1.0 - 0.15 * totalSquish;\n" +
            "    float2 p = uv - float2(hoverX, hoverY) - tiltShift - uTouch * (0.14 * max(0.0, uSquish));\n" +
            "    p = float2(p.x / max(0.5, sx), p.y / max(0.5, sy));\n" +
            "\n" +
            "    // Alive breathing + musical beat pop + character spin + tilt lean\n" +
            "    float breath = 1.0 + 0.022 * sin(uTime * mix(1.35, 0.72, wNight))\n" +
            "                 + 0.048 * uEnergy\n" +
            "                 + 0.024 * sin(uTime * 3.1) * uAlertPulse * calmMask\n" +
            "                 + 0.060 * beatHit * beat;\n" +
            "    float idleTilt = sin(uTime * 0.65) * 0.045 * (1.0 - wCal * 0.45) * calmMask;\n" +
            "    float spinAngle = turn + idleTilt + 0.14 * musicSway * beat - uTilt.x * 0.24 + uSpin;\n" +
            "    float2 wp = p / breath;\n" +
            "    float2 sp = rot2(wp, spinAngle);\n" +
            "\n" +
            "    // Gradient-normalized exact Euclidean signed distance for crisp anti-aliasing & glass depth\n" +
            "    float f = geminiSparkField(sp);\n" +
            "    float eps = 0.014;\n" +
            "    float fx = (geminiSparkField(sp + float2(eps, 0.0)) - geminiSparkField(sp - float2(eps, 0.0))) / (2.0 * eps);\n" +
            "    float fy = (geminiSparkField(sp + float2(0.0, eps)) - geminiSparkField(sp - float2(0.0, eps))) / (2.0 * eps);\n" +
            "    float gLen = max(0.15, length(float2(fx, fy)));\n" +
            "    float sd = (f - 1.0) / gLen;\n" +
            "    float aa = max(0.009, 1.25 / max(1.0, uRadius));\n" +
            "    float bodyMask = 1.0 - smoothstep(-aa, aa, sd);\n" +
            "\n" +
            "    // Smooth inflated molded-glass depth & pillow normal rotated into world space for realistic light glide\n" +
            "    float depth = clamp(-sd / 0.44, 0.0, 1.0);\n" +
            "    float2 rimGrad = rot2(float2(fx, fy) / gLen, -spinAngle);\n" +
            "    float slope = (1.0 - depth) * 1.05;\n" +
            "    float3 n = normalize(float3(rimGrad.x * slope, rimGrad.y * slope, 0.78 + depth * 1.35));\n" +
            "\n" +
            "    // World-anchored official Google 4-color palette with playful internal liquid slosh during twirl, music & tilt\n" +
            "    float2 drift = float2(sin(uTime * 0.80), cos(uTime * 0.65)) * (0.028 + 0.022 * beat);\n" +
            "    float2 cp = rot2(wp, colorSlosh + idleTilt * 0.6 - uTilt.x * 0.14) + drift + uTilt * 0.08;\n" +
            "\n" +
            "    float3 cBlueDeep = float3(0.04, 0.37, 1.00);  // #0A5EFF Rich Electric Cobalt-Royal Blue heart\n" +
            "    float3 cBlueSky  = float3(0.18, 0.56, 1.00);  // #2E8FFF Luminous Blue right wing\n" +
            "    float3 cViolet   = float3(0.46, 0.34, 0.99);  // Clean orchid bridge (coral -> royal blue)\n" +
            "    float3 cRed      = float3(1.00, 0.25, 0.30);  // #FF404D Vibrant Coral Red top tip\n" +
            "    float3 cOrange   = float3(1.00, 0.54, 0.14);  // Warm tangerine shoulder (yellow -> red)\n" +
            "    float3 cYellow   = float3(1.00, 0.82, 0.02);  // #FFD105 Pure Solar Yellow left tip\n" +
            "    float3 cLime     = float3(0.20, 0.88, 0.36);  // Crisp lime-emerald bridge (yellow -> green)\n" +
            "    float3 cGreen    = float3(0.05, 0.82, 0.44);  // #0DD170 Vivid Emerald bottom tip\n" +
            "    float3 cCyan     = float3(0.00, 0.74, 0.96);  // Electric cyan transition (emerald -> royal blue)\n" +
            "\n" +
            "    float3 baseCol = mix(cBlueDeep, cBlueSky, smoothstep(0.05, 0.92, cp.x));\n" +
            "\n" +
            "    float wCyan  = exp(-dot(cp - float2(-0.30,  0.34), cp - float2(-0.30,  0.34)) * 5.6);\n" +
            "    float wGreen = exp(-dot(cp - float2(-0.08,  0.86), cp - float2(-0.08,  0.86)) * 4.2);\n" +
            "    baseCol = mix(baseCol, cCyan,  clamp(wCyan * 0.78, 0.0, 1.0));\n" +
            "    baseCol = mix(baseCol, cGreen, clamp(wGreen * 1.18, 0.0, 1.0));\n" +
            "\n" +
            "    float wViol = exp(-dot(cp - float2(-0.04, -0.44), cp - float2(-0.04, -0.44)) * 5.2);\n" +
            "    float wRed  = exp(-dot(cp - float2(-0.04, -0.88), cp - float2(-0.04, -0.88)) * 4.0);\n" +
            "    baseCol = mix(baseCol, cViolet, clamp(wViol * 0.55, 0.0, 1.0));\n" +
            "    baseCol = mix(baseCol, cRed,    clamp(wRed * 1.24, 0.0, 1.0));\n" +
            "\n" +
            "    float wLeft   = exp(-dot(cp - float2(-0.84,  0.00), cp - float2(-0.84,  0.00)) * 4.5);\n" +
            "    float wOrange = exp(-dot(cp - float2(-0.46, -0.34), cp - float2(-0.46, -0.34)) * 6.4);\n" +
            "    float wLime   = exp(-dot(cp - float2(-0.44,  0.28), cp - float2(-0.44,  0.28)) * 6.4);\n" +
            "    baseCol = mix(baseCol, cOrange, clamp(wOrange * 0.88, 0.0, 1.0));\n" +
            "    baseCol = mix(baseCol, cLime,   clamp(wLime * 0.84, 0.0, 1.0));\n" +
            "    baseCol = mix(baseCol, cYellow, clamp(wLeft * 1.28, 0.0, 1.0));\n" +
            "\n" +
            "    // Molded-glass outer rim harmony: kisses the beveled edge with album/weather/night mood tint\n" +
            "    // while preserving the unmistakable 4-color Google Gemini Spark core!\n" +
            "    float outerRim = 1.0 - smoothstep(0.0, 0.42, depth);\n" +
            "    float rimKiss = clamp(uMoodMix * (0.34 + 0.22 * beatHit * beat + 0.26 * wNight), 0.0, 0.68);\n" +
            "    baseCol = mix(baseCol, mix(baseCol, uMoodTint, 0.78), outerRim * rimKiss);\n" +
            "    // Warm cozy wash across body in Nightstand dim mode\n" +
            "    baseCol = mix(baseCol, baseCol * float3(1.05, 0.76, 0.52), wNight * 0.62);\n" +
            "\n" +
            "    // Storm lightning glint (only active in Weather Storm mood)\n" +
            "    float isStorm = step(3.5, uWeatherStyle);\n" +
            "    float stormRaw = max(0.0, sin(uTime * 1.73) * sin(uTime * 4.31 + 1.1));\n" +
            "    float stormFlash = stormRaw * stormRaw * stormRaw * stormRaw * stormRaw * stormRaw * isStorm * wWeather * calmMask;\n" +
            "\n" +
            "    // World-space dual glossy studio reflections\n" +
            "    float3 lightDir = normalize(float3(0.42 - uTilt.x * 0.45, -0.48 - uTilt.y * 0.40, 0.77));\n" +
            "    float diff = 0.92 + 0.12 * max(0.0, dot(n, lightDir)) + 0.12 * beatHit * beat + 0.28 * stormFlash;\n" +
            "\n" +
            "    float bandUR = smoothstep(0.035, 0.095, depth) * (1.0 - smoothstep(0.115, 0.215, depth));\n" +
            "    float arcUR  = smoothstep(-0.01, 0.09, wp.x) * smoothstep(0.01, -0.09, wp.y)\n" +
            "                 * (1.0 - smoothstep(0.76, 0.95, wp.x)) * (1.0 - smoothstep(0.84, 0.97, -wp.y));\n" +
            "    float streakUR = pow(clamp(bandUR * arcUR, 0.0, 1.0), 0.68) * 0.96;\n" +
            "\n" +
            "    float bandLL = smoothstep(0.035, 0.095, depth) * (1.0 - smoothstep(0.11, 0.20, depth));\n" +
            "    float arcLL  = smoothstep(0.01, -0.09, wp.x) * smoothstep(-0.01, 0.09, wp.y)\n" +
            "                 * (1.0 - smoothstep(0.72, 0.92, -wp.x)) * (1.0 - smoothstep(0.84, 0.97, wp.y));\n" +
            "    float streakLL = pow(clamp(bandLL * arcLL, 0.0, 1.0), 0.70) * 0.88;\n" +
            "\n" +
            "    // Luminous glass rim polish tinted softly toward active mood\n" +
            "    float glassEdge = smoothstep(0.0, 0.06, depth) * (1.0 - smoothstep(0.06, 0.18, depth))\n" +
            "                    * (0.15 + 0.18 * uMoodMix + 0.16 * beatHit * beat + 0.45 * stormFlash);\n" +
            "    float3 edgeCol = mix(float3(0.88, 0.95, 1.0), mix(uMoodTint, float3(1.0), 0.35), uMoodMix);\n" +
            "    float3 specCol = mix(cBlueSky, float3(1.0), 0.90);\n" +
            "    float3 sparkRgb = baseCol * diff + specCol * (streakUR + streakLL) + edgeCol * glassEdge;\n" +
            "\n" +
            "    // vega-spark-cast-glow: downward 3-pool cast glow + responsive mood halo\n" +
            "    float2 glowUv = uv - tiltShift * 0.85;\n" +
            "    float gGold  = vegaGlowFalloff(length((glowUv - float2(-0.52, 0.36)) * float2(1.0, 1.05)) / 1.15);\n" +
            "    float gGreen = vegaGlowFalloff(length((glowUv - float2(-0.02, 0.76)) * float2(1.1, 0.95)) / 1.18);\n" +
            "    float gBlue  = vegaGlowFalloff(length((glowUv - float2( 0.56, 0.42)) * float2(0.95, 1.0)) / 1.26);\n" +
            "    float gHalo  = vegaGlowFalloff(length(glowUv) / 1.55) * uMoodMix * (0.48 + 0.38 * beatHit * beat);\n" +
            "    float glowBoost = 0.46 + 0.18 * uEnergy + 0.06 * sin(uTime * 1.55)\n" +
            "                    + 0.14 * uAlertPulse * calmMask\n" +
            "                    + 0.32 * beat * (0.35 + 0.65 * beatHit);\n" +
            "    float3 castGold  = mix(float3(0.96, 0.68, 0.08), uMoodTint, uMoodMix);\n" +
            "    float3 castGreen = mix(float3(0.06, 0.78, 0.36), uMoodTint, uMoodMix * 0.90);\n" +
            "    float3 castBlue  = mix(float3(0.05, 0.36, 1.00), uMoodTint, uMoodMix);\n" +
            "    float3 castRgb = (castGold * gGold * 0.62 + castGreen * gGreen * 0.85 + castBlue * gBlue * 1.15) * glowBoost\n" +
            "                   + uMoodTint * gHalo;\n" +
            "    float castAlpha = clamp((gGold * 0.30 + gGreen * 0.38 + gBlue * 0.48) * glowBoost + gHalo * 0.58, 0.0, 0.84);\n" +
            "\n" +
            "    // ---- Widget & Music Ambient Effects (loop-free analytic GPU effects) ----\n" +
            "    float3 fxRgb = float3(0.0);\n" +
            "    float fxAlpha = 0.0;\n" +
            "\n" +
            "    // 1. Music pulsing sound-wave rings (strongest on Now Playing, subtle in background)\n" +
            "    if (beat > 0.01) {\n" +
            "        float waveAmp = beat * (0.52 + 0.48 * wMedia);\n" +
            "        float wr1 = 0.80 + beatPhase * 1.08;\n" +
            "        float d1 = (rLen - wr1) * 14.0;\n" +
            "        float wRing1 = exp(-d1 * d1) * (1.0 - beatPhase);\n" +
            "        float bp2 = fract(beatPhase + 0.50);\n" +
            "        float wr2 = 0.80 + bp2 * 1.08;\n" +
            "        float d2 = (rLen - wr2) * 14.0;\n" +
            "        float wRing2 = exp(-d2 * d2) * (1.0 - bp2);\n" +
            "        float mRing = (wRing1 * 0.58 + wRing2 * 0.36) * waveAmp;\n" +
            "        float3 mCol = mix(uMoodTint, float3(1.0), 0.30);\n" +
            "        fxRgb += mCol * mRing;\n" +
            "        fxAlpha += mRing * 0.82;\n" +
            "    }\n" +
            "    // Calm tinted vinyl ring when viewing Now Playing while paused\n" +
            "    if (wMedia > 0.01 && beat < 0.95) {\n" +
            "        float dv = (rLen - 1.20) * 20.0;\n" +
            "        float vRing = exp(-dv * dv) * 0.26 * wMedia * (1.0 - beat) * calmMask;\n" +
            "        fxRgb += mix(uMoodTint, float3(1.0), 0.25) * vRing;\n" +
            "        fxAlpha += vRing;\n" +
            "    }\n" +
            "\n" +
            "    // 2. Calendar attentive orbital focus ring + gliding sapphire satellite spark\n" +
            "    if (wCal > 0.01) {\n" +
            "        float calMask = wCal * calmMask;\n" +
            "        float dc = (rLen - 1.24) * 24.0;\n" +
            "        float cRing = exp(-dc * dc) * 0.30 * calMask;\n" +
            "        float orbA = uTime * 0.85;\n" +
            "        float2 sat1 = float2(cos(orbA), sin(orbA)) * 1.24;\n" +
            "        float2 sat2 = float2(cos(orbA - 0.16), sin(orbA - 0.16)) * 1.24;\n" +
            "        float satDot = exp(-dot(uv - sat1, uv - sat1) * 58.0) * 0.95 * calMask;\n" +
            "        float satTail = exp(-dot(uv - sat2, uv - sat2) * 34.0) * 0.42 * calMask;\n" +
            "        float3 calCol = float3(0.45, 0.72, 1.00);\n" +
            "        fxRgb += calCol * (cRing + satTail) + float3(0.88, 0.95, 1.00) * satDot;\n" +
            "        fxAlpha += cRing + satDot * 0.90 + satTail * 0.55;\n" +
            "    }\n" +
            "\n" +
            "    // 3. Weather live atmospheric aura (Sunny rays, Cloudy drift, Rain drops, Snow sparkles, Storm glint)\n" +
            "    if (wWeather > 0.01) {\n" +
            "        float ww = wWeather * calmMask;\n" +
            "        float ang = atan(uv.y, uv.x + 1e-5);\n" +
            "        if (uWeatherStyle < 0.5) {\n" +
            "            // Sunny: warm golden solar corona + 8 gently rotating sun-ray petals\n" +
            "            float rays = 0.5 + 0.5 * cos(ang * 8.0 - uTime * 0.55);\n" +
            "            float ds = (rLen - 1.15) * 4.2;\n" +
            "            float sunGlow = exp(-ds * ds) * (0.28 + 0.38 * rays) * ww;\n" +
            "            fxRgb += float3(1.00, 0.78, 0.28) * sunGlow;\n" +
            "            fxAlpha += sunGlow * 0.82;\n" +
            "        } else if (uWeatherStyle < 1.5) {\n" +
            "            // Cloudy / Fog: dreamy drifting silver-blue cloud puffs\n" +
            "            float2 c1 = float2(sin(uTime * 0.35) * 0.55 - 0.35, -0.78);\n" +
            "            float2 c2 = float2(cos(uTime * 0.28) * 0.60 + 0.35,  0.86);\n" +
            "            float puff = exp(-dot(uv - c1, uv - c1) * 2.2) * 0.36\n" +
            "                       + exp(-dot(uv - c2, uv - c2) * 2.0) * 0.34;\n" +
            "            fxRgb += float3(0.68, 0.82, 1.00) * puff * ww;\n" +
            "            fxAlpha += puff * 0.70 * ww;\n" +
            "        } else if (uWeatherStyle < 2.5) {\n" +
            "            // Rain / Showers: crisp ocean-cyan falling droplet streaks around the outer halo\n" +
            "            float gx = uv.x * 2.8 + 0.5;\n" +
            "            float colId = floor(gx);\n" +
            "            float rx = fract(gx) - 0.5;\n" +
            "            float ry = fract(uv.y * 0.80 - uTime * 1.18 + sin(colId * 12.9898) * 4.3);\n" +
            "            float drop = exp(-rx * rx * 220.0) * smoothstep(0.0, 0.18, ry) * (1.0 - smoothstep(0.18, 0.55, ry));\n" +
            "            float ringMask = smoothstep(0.75, 1.12, rLen) * (1.0 - smoothstep(1.38, 1.95, rLen));\n" +
            "            float rainAmt = drop * ringMask * 0.85 * ww;\n" +
            "            fxRgb += float3(0.32, 0.80, 1.00) * rainAmt;\n" +
            "            fxAlpha += rainAmt;\n" +
            "        } else if (uWeatherStyle < 3.5) {\n" +
            "            // Snow: gentle icy-cyan twinkling flakes drifting downward\n" +
            "            float sx1 = uv.x * 2.4 + sin(uTime * 0.8 + uv.y * 1.4) * 0.22;\n" +
            "            float sy1 = uv.y * 2.4 - uTime * 0.42;\n" +
            "            float2 fl = fract(float2(sx1, sy1)) - 0.5;\n" +
            "            float flake = exp(-dot(fl, fl) * 42.0);\n" +
            "            float ringMask = smoothstep(0.78, 1.12, rLen) * (1.0 - smoothstep(1.38, 1.95, rLen));\n" +
            "            float snowAmt = flake * ringMask * 0.78 * ww;\n" +
            "            fxRgb += float3(0.82, 0.95, 1.00) * snowAmt;\n" +
            "            fxAlpha += snowAmt;\n" +
            "        } else {\n" +
            "            // Storm: deep electric-violet corona + occasional lightning glint\n" +
            "            float dt = (rLen - 1.18) * 4.8;\n" +
            "            float sGlow = exp(-dt * dt) * (0.34 + 0.85 * stormFlash) * ww;\n" +
            "            float3 sCol = mix(float3(0.60, 0.44, 1.00), float3(0.90, 0.96, 1.00), stormFlash);\n" +
            "            fxRgb += sCol * sGlow;\n" +
            "            fxAlpha += sGlow * 0.86;\n" +
            "        }\n" +
            "    }\n" +
            "\n" +
            "    // vega-thinking-header-ripple-host: expanding concentric shimmer rings on wake/tap/switch/Live\n" +
            "    float rippleAlpha = 0.0;\n" +
            "    if (uRipple > 0.005) {\n" +
            "        float r1 = 0.72 + uRipple * 1.50;\n" +
            "        float dr1 = (rLen - r1) * 12.0;\n" +
            "        float ring1 = exp(-dr1 * dr1) * (1.0 - uRipple);\n" +
            "        float rp2 = fract(uRipple + 0.48);\n" +
            "        float r2 = 0.72 + rp2 * 1.50;\n" +
            "        float dr2 = (rLen - r2) * 14.0;\n" +
            "        float ring2 = exp(-dr2 * dr2) * (1.0 - rp2) * uEnergy;\n" +
            "        rippleAlpha = clamp((ring1 * 0.80 + ring2 * 0.52), 0.0, 0.90);\n" +
            "    }\n" +
            "    float3 rippleRgb = mix(uRippleColor, float3(1.0), 0.36) * rippleAlpha;\n" +
            "\n" +
            "    // Pure circular radial feather so alpha reaches exact 0 well inside view bounds\n" +
            "    float maxR = max(0.01, min(halfBox.x, halfBox.y));\n" +
            "    float edgeFade = 1.0 - smoothstep(0.52, 0.97, rLen / maxR);\n" +
            "\n" +
            "    // Composite cast glow + widget/music aura + ripple behind the 3D glossy Gemini Agent Charm\n" +
            "    float3 bgRgb = (castRgb + fxRgb + rippleRgb) * edgeFade;\n" +
            "    float bgAlpha = clamp((castAlpha + fxAlpha + rippleAlpha) * edgeFade, 0.0, 1.0);\n" +
            "    float3 outRgb = mix(bgRgb, sparkRgb, bodyMask);\n" +
            "    float outAlpha = clamp(max(bgAlpha, bodyMask), 0.0, 1.0);\n" +
            "    outRgb = min(outRgb, float3(1.0));\n" +
            "    return half4(outRgb * outAlpha, outAlpha);\n" +
            "}\n";

    private static final OvershootInterpolator JELLY_SPRING = new OvershootInterpolator(2.2f);

    private final Paint shaderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fallbackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float coreRadiusPx;
    private RuntimeShader shader;

    private State state = State.IDLE;
    private boolean active = false;
    private boolean running = false;
    private long startMs = SystemClock.uptimeMillis();
    private long lastTickMs = startMs;
    private float energy = 0f, targetEnergy = 0f;
    private float chargeAmt = 0f, targetCharge = 0f;
    private float squishAmt = 0f;
    private float rippleAmt = 0f;
    private float rippleR = 0.18f, rippleG = 0.56f, rippleB = 1.0f;
    private float spinAccum = 0f;
    private float touchX = 0f, touchY = 0f;
    private float tiltX = 0f, tiltY = 0f;
    private float tiltVelX = 0f, tiltVelY = 0f;
    private volatile float targetTiltX = 0f, targetTiltY = 0f;

    // Reactive mood, music groove, weather atmosphere, and spring-damped selection reactions
    private float moodR = 0.26f, moodG = 0.52f, moodB = 0.96f;
    private float targetMoodR = 0.26f, targetMoodG = 0.52f, targetMoodB = 0.96f;
    private float moodMix = 0f, targetMoodMix = 0f;
    private float alertPulse = 0f, targetAlertPulse = 0f;
    private float beatLevel = 0f, targetBeatLevel = 0f;
    private int widgetMood = MOOD_CLOCK;
    private float wMedia = 0f, wCal = 0f, wWeather = 0f, wNight = 0f;
    private float weatherStyle = DockPolicy.WEATHER_SUNNY;
    private float reactSquish = 0f, reactSquishVel = 0f;
    private float reactSpin = 0f, reactSpinVel = 0f;
    private float reactY = 0f, reactYVel = 0f;

    private SensorManager sensorManager;
    private boolean tiltListening = false;
    private ValueAnimator squishAnim;
    private ValueAnimator rippleAnim;

    private final SensorEventListener tiltListener = new SensorEventListener() {
        @Override public void onSensorChanged(SensorEvent event) {
            if (event == null || event.values == null || event.values.length < 2) return;
            float gx = event.values[0];
            float gy = event.values[1];
            Display disp = getDisplay();
            int rot = disp == null ? Surface.ROTATION_0 : disp.getRotation();
            if (rot == Surface.ROTATION_90) {
                targetTiltX = clamp(-gy / 6.2f, -1f, 1f);
                targetTiltY = clamp((6.4f - gx) / 6.2f, -1f, 1f);
            } else if (rot == Surface.ROTATION_270) {
                targetTiltX = clamp(gy / 6.2f, -1f, 1f);
                targetTiltY = clamp((6.4f + gx) / 6.2f, -1f, 1f);
            } else {
                targetTiltX = clamp(-gx / 6.2f, -1f, 1f);
                targetTiltY = clamp((6.4f - gy) / 6.2f, -1f, 1f);
            }
        }
        @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}
    };

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!running) return;
            long now = SystemClock.uptimeMillis();
            float dt = Math.min(0.05f, Math.max(0f, (now - lastTickMs) / 1000f));
            lastTickMs = now;
            energy += (targetEnergy - energy) * 0.14f;
            chargeAmt += (targetCharge - chargeAmt) * 0.10f;
            moodR += (targetMoodR - moodR) * 0.10f;
            moodG += (targetMoodG - moodG) * 0.10f;
            moodB += (targetMoodB - moodB) * 0.10f;
            moodMix += (targetMoodMix - moodMix) * 0.10f;
            alertPulse += (targetAlertPulse - alertPulse) * 0.10f;
            beatLevel += (targetBeatLevel - beatLevel) * 0.09f;

            // Smooth widget-mood weight crossfades
            wMedia += ((widgetMood == MOOD_MEDIA ? 1f : 0f) - wMedia) * 0.09f;
            wCal += ((widgetMood == MOOD_CALENDAR ? 1f : 0f) - wCal) * 0.09f;
            wWeather += ((widgetMood == MOOD_WEATHER ? 1f : 0f) - wWeather) * 0.09f;
            wNight += ((widgetMood == MOOD_NIGHT ? 1f : 0f) - wNight) * 0.08f;

            // Spring-damped tilt response so the floating star feels buoyant and weighty
            float ax = (targetTiltX - tiltX) * 42f - tiltVelX * 8.2f;
            float ay = (targetTiltY - tiltY) * 42f - tiltVelY * 8.2f;
            tiltVelX += ax * dt;
            tiltVelY += ay * dt;
            tiltX = clamp(tiltX + tiltVelX * dt, -1.25f, 1.25f);
            tiltY = clamp(tiltY + tiltVelY * dt, -1.25f, 1.25f);

            // Spring-damped playful selection/widget reaction (squish pop, directional twirl, nod)
            float sqA = -reactSquish * 145f - reactSquishVel * 11.5f;
            reactSquishVel += sqA * dt;
            reactSquish = clamp(reactSquish + reactSquishVel * dt, -0.35f, 0.75f);
            if (Math.abs(reactSquish) < 0.001f && Math.abs(reactSquishVel) < 0.005f) {
                reactSquish = 0f; reactSquishVel = 0f;
            }
            float spA = -reactSpin * 92f - reactSpinVel * 9.5f;
            reactSpinVel += spA * dt;
            reactSpin = clamp(reactSpin + reactSpinVel * dt, -0.75f, 0.75f);
            if (Math.abs(reactSpin) < 0.001f && Math.abs(reactSpinVel) < 0.005f) {
                reactSpin = 0f; reactSpinVel = 0f;
            }
            float ryA = -reactY * 115f - reactYVel * 11.0f;
            reactYVel += ryA * dt;
            reactY = clamp(reactY + reactYVel * dt, -0.18f, 0.18f);
            if (Math.abs(reactY) < 0.001f && Math.abs(reactYVel) < 0.005f) {
                reactY = 0f; reactYVel = 0f;
            }

            if (state == State.CONNECTING) {
                spinAccum = (spinAccum + dt * 0.85f) % (float) (Math.PI * 2.0);
                rippleAmt = (rippleAmt + 0.028f) % 1.0f;
            } else if (spinAccum > 0.001f) {
                // Smoothly ease spinAccum to the nearest 90-degree symmetry axis (zero snap!)
                float q = (float) (Math.PI * 0.5);
                float nearest = Math.round(spinAccum / q) * q;
                spinAccum += (nearest - spinAccum) * 0.12f;
                if (Math.abs(nearest - spinAccum) < 0.002f) spinAccum = 0f;
            }
            if (Math.abs(squishAmt) < 0.02f) {
                touchX *= 0.85f;
                touchY *= 0.85f;
            }
            invalidate();
            postDelayed(this, FRAME_MS);
        }
    };

    OrbView(Context c, float coreRadiusPx) {
        super(c);
        this.coreRadiusPx = coreRadiusPx;
        this.sensorManager = c.getSystemService(SensorManager.class);
        try {
            shader = new RuntimeShader(AGSL_SRC);
            shaderPaint.setShader(shader);
        } catch (Throwable t) {
            Log.w(TAG, "AGSL RuntimeShader unavailable, falling back to Canvas", t);
            shader = null;
        }
    }

    void setState(State next) {
        if (next == null) next = State.IDLE;
        state = next;
        targetEnergy = state == State.CONNECTING ? 1.0f : 0.0f;
        targetCharge = state == State.CHARGING ? 1.0f : 0.0f;
        if (state == State.CONNECTING) {
            if (rippleAnim != null) { rippleAnim.cancel(); rippleAnim = null; }
            setRippleColor(Ui.G_BLUE);
            if (rippleAmt <= 0.01f) rippleAmt = 0.05f;
        }
        invalidate();
    }

    void setActive(boolean on) {
        active = on;
        updateLoop();
    }

    /** Smoothly shifts the floating star's rim harmony and ambient aura to match music, weather, or nightstand mode. */
    void setMoodTint(int argb, float mix) {
        targetMoodR = Color.red(argb) / 255f;
        targetMoodG = Color.green(argb) / 255f;
        targetMoodB = Color.blue(argb) / 255f;
        targetMoodMix = clamp(mix, 0f, 0.85f);
    }

    /** Sets the rhythmic music groove intensity (0 = still, 0.5 = background groove, 1.0 = full Now Playing groove). */
    void setMusicGroove(float level) {
        targetBeatLevel = clamp(level, 0f, 1f);
    }

    /** Crossfades the orb's subtle personality & ambient aura to match the currently visible widget. */
    void setWidgetMood(int mood) {
        widgetMood = mood;
    }

    /** Sets the live weather atmosphere bucket (DockPolicy.WEATHER_*). */
    void setWeatherStyle(int style) {
        weatherStyle = style;
    }

    /** Adds a subtle playful sparkle/bob while a Gemini notification speech bubble is waiting. */
    void setAlertPulse(boolean waiting) {
        targetAlertPulse = waiting ? 1.0f : 0.0f;
    }

    /** Immediate playful reaction (elastic bounce + directional twirl + color-matched shimmer ripple) on switches & selections. */
    void react(int dir, int accentArgb) {
        reactSquish = Math.min(0.62f, reactSquish + 0.42f);
        reactSquishVel = 1.6f;
        float spinDir = dir == 0 ? 1f : Math.signum(dir);
        reactSpinVel += spinDir * 3.8f;
        if (dir != 0) reactYVel += Math.signum(dir) * 1.15f;
        energy = Math.max(energy, 0.34f);
        setRippleColor(accentArgb);
        fireRipple();
    }

    /** Subtle tactile directional nudge (e.g. physical wheel volume ticks) without spamming full ripples. */
    void nudge(int dir) {
        float d = dir == 0 ? 1f : Math.signum(dir);
        reactSquish = Math.min(0.28f, reactSquish + 0.14f);
        reactSpinVel = clamp(reactSpinVel + d * 1.4f, -3.0f, 3.0f);
        reactYVel = clamp(reactYVel + d * 0.55f, -1.2f, 1.2f);
    }

    /** Gentle wake ripple + brief energy lift. */
    void pulseOnWake() {
        energy = Math.max(energy, 0.45f);
        setRippleColor(Ui.G_BLUE);
        fireRipple();
    }

    private void setRippleColor(int argb) {
        rippleR = Color.red(argb) / 255f;
        rippleG = Color.green(argb) / 255f;
        rippleB = Color.blue(argb) / 255f;
    }

    private void fireRipple() {
        if (rippleAnim != null) rippleAnim.cancel();
        rippleAnim = ValueAnimator.ofFloat(0.01f, 1.0f).setDuration(880L);
        rippleAnim.setInterpolator(Ui.EMPHASIZED);
        rippleAnim.addUpdateListener(a -> {
            rippleAmt = (float) a.getAnimatedValue();
            if (rippleAmt >= 0.99f && state != State.CONNECTING) rippleAmt = 0f;
            invalidate();
        });
        rippleAnim.start();
    }

    private void startTiltSensor() {
        if (tiltListening || sensorManager == null) return;
        Sensor s = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY);
        if (s == null) s = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        if (s == null) return;
        tiltListening = sensorManager.registerListener(tiltListener, s, SensorManager.SENSOR_DELAY_UI);
    }

    private void stopTiltSensor() {
        if (!tiltListening || sensorManager == null) return;
        sensorManager.unregisterListener(tiltListener);
        tiltListening = false;
        targetTiltX = 0f;
        targetTiltY = 0f;
        tiltVelX = 0f;
        tiltVelY = 0f;
    }

    private void updateLoop() {
        boolean shouldRun = active && isAttachedToWindow() && getVisibility() == VISIBLE && shader != null;
        if (shouldRun == running) return;
        running = shouldRun;
        removeCallbacks(tick);
        if (running) {
            startTiltSensor();
            lastTickMs = SystemClock.uptimeMillis();
            post(tick);
        } else {
            stopTiltSensor();
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        updateLoop();
    }

    @Override
    protected void onDetachedFromWindow() {
        running = false;
        stopTiltSensor();
        removeCallbacks(tick);
        if (squishAnim != null) { squishAnim.cancel(); squishAnim = null; }
        if (rippleAnim != null) { rippleAnim.cancel(); rippleAnim = null; }
        super.onDetachedFromWindow();
    }

    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        updateLoop();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        if (shader == null && w > 0 && h > 0) {
            float cx = w / 2f, cy = h / 2f, r = Math.min(cx, cy);
            fallbackPaint.setShader(new RadialGradient(cx, cy, r,
                    new int[]{0xFFFFFFFF, Ui.PRIMARY, Ui.G_BLUE, 0x00000000},
                    new float[]{0f, 0.35f, 0.65f, 1f}, Shader.TileMode.CLAMP));
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (shader == null || !c.isHardwareAccelerated()) {
            c.drawCircle(w / 2f, h / 2f, Math.min(w, h) / 2f, fallbackPaint);
            return;
        }
        float t = (SystemClock.uptimeMillis() - startMs) / 1000f;
        float r = Math.min(coreRadiusPx * 1.24f, Math.min(w, h) * 0.42f);
        shader.setFloatUniform("uRes", w, h);
        shader.setFloatUniform("uTime", t);
        shader.setFloatUniform("uRadius", r);
        shader.setFloatUniform("uEnergy", energy);
        shader.setFloatUniform("uCharge", chargeAmt);
        shader.setFloatUniform("uSquish", squishAmt + reactSquish);
        shader.setFloatUniform("uRipple", rippleAmt);
        shader.setFloatUniform("uRippleColor", rippleR, rippleG, rippleB);
        shader.setFloatUniform("uSpin", spinAccum + reactSpin);
        shader.setFloatUniform("uTouch", touchX, touchY);
        shader.setFloatUniform("uTilt", tiltX, tiltY);
        shader.setFloatUniform("uMoodTint", moodR, moodG, moodB);
        shader.setFloatUniform("uMoodMix", moodMix);
        shader.setFloatUniform("uAlertPulse", alertPulse);
        shader.setFloatUniform("uBeat", beatLevel);
        shader.setFloatUniform("uMoodWeights", wMedia, wCal, wWeather, wNight);
        shader.setFloatUniform("uWeatherStyle", weatherStyle);
        shader.setFloatUniform("uReactY", reactY);
        c.drawRect(0f, 0f, w, h, shaderPaint);
    }

    private void animateSquish(float target, boolean bounce) {
        if (squishAnim != null) squishAnim.cancel();
        squishAnim = ValueAnimator.ofFloat(squishAmt, target);
        squishAnim.setDuration(bounce ? 360L : 100L);
        squishAnim.setInterpolator(bounce ? JELLY_SPRING : Ui.EMPHASIZED);
        squishAnim.addUpdateListener(a -> {
            squishAmt = (float) a.getAnimatedValue();
            invalidate();
        });
        squishAnim.start();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float norm = Math.max(1f, coreRadiusPx * 1.4f);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                touchX = Math.max(-1f, Math.min(1f, (e.getX() - cx) / norm));
                touchY = Math.max(-1f, Math.min(1f, (e.getY() - cy) / norm));
                animateSquish(1f, false);
                setRippleColor(Ui.G_BLUE);
                fireRipple();
                break;
            case MotionEvent.ACTION_MOVE:
                touchX = Math.max(-1f, Math.min(1f, (e.getX() - cx) / norm));
                touchY = Math.max(-1f, Math.min(1f, (e.getY() - cy) / norm));
                invalidate();
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                animateSquish(0f, true);
                break;
        }
        return super.onTouchEvent(e);
    }
}

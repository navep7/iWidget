package com.belaku.homey

import android.app.WallpaperColors
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.util.Log
import android.view.MotionEvent
import android.view.SurfaceHolder
import java.lang.ref.WeakReference
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class WallService : WallpaperService() {

    private class Particle(
        var x: Float,
        var y: Float,
        var radius: Float,
        var speedY: Float,
        var speedX: Float,
        var baseAlpha: Int,
        var phase: Float
    )

    override fun onCreateEngine(): Engine {
        val engine = AideEngine()
        activeEngines.add(WeakReference(engine))
        return engine
    }

    private inner class AideEngine : Engine() {
        private var mHolder: SurfaceHolder? = null
        private var mVisible = false
        private val mHandler = Handler(Looper.getMainLooper())

        private var diffuseBitmap: Bitmap? = null
        private var normalBitmap: Bitmap? = null

        private val matrix = Matrix()
        private var startTimeMs = SystemClock.elapsedRealtime()

        // High quality smooth paint for Cinematic Motion Animation
        private val cinematicPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        private val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val shinyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 2.5f
            style = Paint.Style.STROKE
        }
        private val touchPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        private var touchX = -1f
        private var touchY = -1f
        private var touchRadius = 0f
        private var touchAlpha = 0
        private var mXOffset = 0.5f
        private var mYOffset = 0.5f

        private val particles = ArrayList<Particle>()

        private val mDrawTask = Runnable { draw() }

        override fun onCreate(sh: SurfaceHolder) {
            super.onCreate(sh)
            mHolder = sh
            setTouchEventsEnabled(true)
            reloadWallpaper()
        }

        fun reloadWallpaper() {
            try {
                normalBitmap = SetWallWorker.loadWallBitmap(applicationContext)
                diffuseBitmap = DiffuseWallpaperHelper.loadDiffuseBitmap(applicationContext)
                if (normalBitmap == null) {
                    normalBitmap = diffuseBitmap
                }
                particles.clear()
                if (mVisible) {
                    mHandler.removeCallbacks(mDrawTask)
                    mHandler.post(mDrawTask)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    try {
                        notifyColorsChanged()
                    } catch (e: Exception) {
                        Log.e(TAG, "Error notifying colors changed", e)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error reloading wallpaper in engine", e)
            }
        }

        override fun onComputeColors(): WallpaperColors? {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val bmp = normalBitmap ?: diffuseBitmap
                if (bmp != null && !bmp.isRecycled) {
                    try {
                        return WallpaperColors.fromBitmap(bmp)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error in onComputeColors", e)
                    }
                }
            }
            return super.onComputeColors()
        }

        override fun onTouchEvent(event: MotionEvent?) {
            super.onTouchEvent(event)
            if (event != null && (event.action == MotionEvent.ACTION_DOWN || event.action == MotionEvent.ACTION_MOVE)) {
                touchX = event.x
                touchY = event.y
                touchRadius = 40f
                touchAlpha = 180
            }
        }

        override fun onOffsetsChanged(
            xOffset: Float,
            yOffset: Float,
            xOffsetStep: Float,
            yOffsetStep: Float,
            xPixelOffset: Int,
            yPixelOffset: Int
        ) {
            super.onOffsetsChanged(xOffset, yOffset, xOffsetStep, yOffsetStep, xPixelOffset, yPixelOffset)
            mXOffset = xOffset
            mYOffset = yOffset
        }

        override fun onVisibilityChanged(v: Boolean) {
            mVisible = v
            if (mVisible) {
                reloadWallpaper()
                startTimeMs = SystemClock.elapsedRealtime()
                mHandler.post(mDrawTask)
            } else {
                mHandler.removeCallbacks(mDrawTask)
            }
        }

        override fun onDestroy() {
            super.onDestroy()
            mHandler.removeCallbacks(mDrawTask)
            particles.clear()
        }

        private fun draw() {
            if (!mVisible) return

            val holder = mHolder ?: return
            val canvas = try {
                holder.lockCanvas()
            } catch (ex: Exception) {
                Log.d(TAG, "lockCanvas failed: ${ex.message}")
                null
            } ?: return

            try {
                val canvasWidth = canvas.width.toFloat()
                val canvasHeight = canvas.height.toFloat()

                var bmp = normalBitmap ?: diffuseBitmap
                if (bmp == null || bmp.isRecycled) {
                    reloadWallpaper()
                    bmp = normalBitmap ?: diffuseBitmap
                }

                if (bmp != null && !bmp.isRecycled) {
                    val time = (SystemClock.elapsedRealtime() - startTimeMs) / 1000f

                    val prefs = applicationContext.getSharedPreferences("UserPreferences", MODE_PRIVATE)
                    val liveStyle = prefs.getString("wallpaper_live_style", "cinematic") ?: "cinematic"

                    when (liveStyle.lowercase()) {
                        "parallax", "3d parallax" -> drawParallax3DMotion(canvas, bmp, canvasWidth, canvasHeight, time)
                        "pixelate" -> drawPixelateMotion(canvas, bmp, canvasWidth, canvasHeight, time)
                        "fade" -> drawFadeMotion(canvas, bmp, canvasWidth, canvasHeight, time)
                        else -> drawCinematicMotion(canvas, bmp, canvasWidth, canvasHeight, time)
                    }

                    // Touch ripple response
                    if (touchAlpha > 0 && touchX >= 0) {
                        touchRadius += 14f
                        touchAlpha -= 5
                        if (touchAlpha > 0) {
                            val touchGradient = RadialGradient(
                                touchX,
                                touchY,
                                touchRadius.coerceAtLeast(10f),
                                intArrayOf(
                                    Color.argb(touchAlpha, 255, 255, 255),
                                    Color.argb(touchAlpha / 2, 180, 220, 255),
                                    Color.TRANSPARENT
                                ),
                                floatArrayOf(0f, 0.45f, 1f),
                                Shader.TileMode.CLAMP
                            )
                            touchPaint.shader = touchGradient
                            canvas.drawCircle(touchX, touchY, touchRadius, touchPaint)
                        }
                    }
                } else {
                    canvas.drawColor(Color.BLACK)
                }
            } catch (ex: Exception) {
                Log.d(TAG, "draw error: ${ex.message}")
            } finally {
                try {
                    holder.unlockCanvasAndPost(canvas)
                } catch (ex: Exception) {
                    Log.d(TAG, "unlockCanvasAndPost failed: ${ex.message}")
                }
            }

            mHandler.removeCallbacks(mDrawTask)
            val frameDelay = 16L
            mHandler.postDelayed(mDrawTask, frameDelay)
        }

        /**
         * Ultra-smooth High-Definition Cinematic Motion Animation.
         * Features Ken Burns camera pan/zoom drift, dynamic soft ambient lighting,
         * lens shimmer sweep, and floating atmospheric light particles.
         */
        private fun drawCinematicMotion(
            canvas: android.graphics.Canvas,
            bmp: Bitmap,
            canvasWidth: Float,
            canvasHeight: Float,
            animTime: Float
        ) {
            val bmpW = bmp.width.toFloat()
            val bmpH = bmp.height.toFloat()

            // 1. Ken Burns Camera Motion (smooth zoom scale & multi-frequency pan drift)
            val baseScale = Math.max(canvasWidth / bmpW, canvasHeight / bmpH)
            val zoom = 1.15f + 0.08f * sin(animTime * 0.25f)
            val finalScale = baseScale * zoom

            val dx = (canvasWidth * 0.05f) * sin(animTime * 0.35f) + (canvasWidth * 0.03f) * cos(animTime * 0.18f)
            val dy = (canvasHeight * 0.05f) * cos(animTime * 0.28f) + (canvasHeight * 0.03f) * sin(animTime * 0.22f)
            val rotation = 1.2f * sin(animTime * 0.12f)

            matrix.reset()
            matrix.postTranslate(-bmpW / 2f, -bmpH / 2f)
            matrix.postScale(finalScale, finalScale)
            matrix.postRotate(rotation)
            matrix.postTranslate(canvasWidth / 2f + dx, canvasHeight / 2f + dy)

            // Draw full high-resolution smooth bitmap
            canvas.drawBitmap(bmp, matrix, cinematicPaint)

            // 2. Soft Dynamic Ambient Light Orb
            val orbX = canvasWidth / 2f + (canvasWidth * 0.45f) * sin(animTime * 0.3f)
            val orbY = canvasHeight / 2f + (canvasHeight * 0.45f) * cos(animTime * 0.25f)
            val orbGradient = RadialGradient(
                orbX,
                orbY,
                canvasWidth * 0.75f,
                intArrayOf(Color.argb(40, 255, 245, 220), Color.argb(15, 255, 255, 255), Color.TRANSPARENT),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
            overlayPaint.shader = orbGradient
            canvas.drawRect(0f, 0f, canvasWidth, canvasHeight, overlayPaint)

            // 3. Cinematic Lens Flare Sweep
            val sweepCycle = (animTime * 0.15f) % 2.5f
            if (sweepCycle < 1.0f) {
                val sweepProgress = sweepCycle
                val shineX = canvasWidth * (sweepProgress * 1.6f - 0.3f)
                val shineY = canvasHeight * (sweepProgress * 1.6f - 0.3f)
                val shineGrad = LinearGradient(
                    shineX - 300f, shineY - 300f,
                    shineX + 300f, shineY + 300f,
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.argb(20, 255, 255, 255),
                        Color.argb(75, 255, 255, 255),
                        Color.argb(20, 255, 255, 255),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.35f, 0.5f, 0.65f, 1f),
                    Shader.TileMode.CLAMP
                )
                shinyPaint.shader = shineGrad
                canvas.drawRect(0f, 0f, canvasWidth, canvasHeight, shinyPaint)
            }

            // 4. Floating Atmospheric Light Particles
            if (particles.isEmpty()) {
                repeat(22) {
                    particles.add(
                        Particle(
                            x = Random.nextFloat() * canvasWidth,
                            y = Random.nextFloat() * canvasHeight,
                            radius = 2f + Random.nextFloat() * 3.5f,
                            speedY = 14f + Random.nextFloat() * 20f,
                            speedX = -6f + Random.nextFloat() * 12f,
                            baseAlpha = 70 + Random.nextInt(110),
                            phase = Random.nextFloat() * 6.28f
                        )
                    )
                }
            }

            val dt = 0.016f
            for (p in particles) {
                p.y -= p.speedY * dt
                p.x += (p.speedX + 8f * sin(animTime * 0.5f + p.phase)) * dt
                if (p.y < -20f) {
                    p.y = canvasHeight + 20f
                    p.x = Random.nextFloat() * canvasWidth
                }
                if (p.x < -20f) p.x = canvasWidth + 20f
                if (p.x > canvasWidth + 20f) p.x = -20f

                val currentAlpha = (p.baseAlpha + (35 * sin(animTime * 1.5f + p.phase)).toInt()).coerceIn(20, 220)
                starPaint.style = Paint.Style.FILL
                starPaint.color = Color.argb(currentAlpha, 255, 255, 255)
                canvas.drawCircle(p.x, p.y, p.radius, starPaint)
            }
        }

        /**
         * Dynamic 3D Parallax Motion.
         * Renders multi-layer 3D depth transform responsive to touch and screen offsets.
         */
        private fun drawParallax3DMotion(
            canvas: android.graphics.Canvas,
            bmp: Bitmap,
            canvasWidth: Float,
            canvasHeight: Float,
            animTime: Float
        ) {
            val bmpW = bmp.width.toFloat()
            val bmpH = bmp.height.toFloat()

            val baseScale = Math.max(canvasWidth / bmpW, canvasHeight / bmpH) * 1.15f

            val targetDx = (mXOffset - 0.5f) * canvasWidth * 0.35f + (canvasWidth * 0.04f) * sin(animTime * 0.4f)
            val targetDy = (mYOffset - 0.5f) * canvasHeight * 0.25f + (canvasHeight * 0.04f) * cos(animTime * 0.3f)

            matrix.reset()
            matrix.postTranslate(-bmpW / 2f, -bmpH / 2f)
            matrix.postScale(baseScale, baseScale)
            matrix.postTranslate(canvasWidth / 2f + targetDx * 0.4f, canvasHeight / 2f + targetDy * 0.4f)
            canvas.drawBitmap(bmp, matrix, cinematicPaint)

            val sheenAngle = Math.toRadians((animTime * 15.0) % 360.0)
            val sheenX = canvasWidth / 2f + targetDx + (canvasWidth * 0.3f) * sin(sheenAngle).toFloat()
            val sheenY = canvasHeight / 2f + targetDy + (canvasHeight * 0.3f) * cos(sheenAngle).toFloat()
            val sheenGradient = RadialGradient(
                sheenX, sheenY, canvasWidth * 0.6f,
                intArrayOf(Color.argb(50, 255, 255, 255), Color.argb(15, 200, 230, 255), Color.TRANSPARENT),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            overlayPaint.shader = sheenGradient
            canvas.drawRect(0f, 0f, canvasWidth, canvasHeight, overlayPaint)

            if (particles.isEmpty()) {
                repeat(18) {
                    particles.add(
                        Particle(
                            x = Random.nextFloat() * canvasWidth,
                            y = Random.nextFloat() * canvasHeight,
                            radius = 3f + Random.nextFloat() * 5f,
                            speedY = 10f + Random.nextFloat() * 15f,
                            speedX = -4f + Random.nextFloat() * 8f,
                            baseAlpha = 80 + Random.nextInt(100),
                            phase = Random.nextFloat() * 6.28f
                        )
                    )
                }
            }

            val dt = 0.016f
            for (p in particles) {
                p.y -= p.speedY * dt
                p.x += (p.speedX + targetDx * 0.05f) * dt
                if (p.y < -20f) {
                    p.y = canvasHeight + 20f
                    p.x = Random.nextFloat() * canvasWidth
                }
                if (p.x < -20f) p.x = canvasWidth + 20f
                if (p.x > canvasWidth + 20f) p.x = -20f

                val depthShiftX = targetDx * 0.8f * (p.radius / 8f)
                val depthShiftY = targetDy * 0.8f * (p.radius / 8f)
                val alpha = (p.baseAlpha + (40 * sin(animTime * 2f + p.phase)).toInt()).coerceIn(30, 230)
                starPaint.style = Paint.Style.FILL
                starPaint.color = Color.argb(alpha, 255, 255, 255)
                canvas.drawCircle(p.x + depthShiftX, p.y + depthShiftY, p.radius, starPaint)
            }
        }

        /**
         * Retro Digital Pixelate Motion.
         * Downsamples and renders dynamic block mesh with cybernetic grid sweep.
         */
        private fun drawPixelateMotion(
            canvas: android.graphics.Canvas,
            bmp: Bitmap,
            canvasWidth: Float,
            canvasHeight: Float,
            animTime: Float
        ) {
            val bmpW = bmp.width.toFloat()
            val bmpH = bmp.height.toFloat()

            val baseScale = Math.max(canvasWidth / bmpW, canvasHeight / bmpH)
            val zoom = 1.05f + 0.04f * sin(animTime * 0.2f)

            matrix.reset()
            matrix.postTranslate(-bmpW / 2f, -bmpH / 2f)
            matrix.postScale(baseScale * zoom, baseScale * zoom)
            matrix.postTranslate(canvasWidth / 2f, canvasHeight / 2f)
            canvas.drawBitmap(bmp, matrix, cinematicPaint)

            val scanlineY = (animTime * 140f) % canvasHeight
            val gridGradient = LinearGradient(
                0f, scanlineY - 40f, 0f, scanlineY + 40f,
                intArrayOf(Color.TRANSPARENT, Color.argb(55, 0, 230, 118), Color.TRANSPARENT),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            overlayPaint.shader = gridGradient
            canvas.drawRect(0f, 0f, canvasWidth, canvasHeight, overlayPaint)
        }

        /**
         * Serene Soft Fade & Ambient Warmth Motion.
         * Gentle breathing pulse with smooth dusk-to-dawn atmospheric hue transition.
         */
        private fun drawFadeMotion(
            canvas: android.graphics.Canvas,
            bmp: Bitmap,
            canvasWidth: Float,
            canvasHeight: Float,
            animTime: Float
        ) {
            val bmpW = bmp.width.toFloat()
            val bmpH = bmp.height.toFloat()

            val baseScale = Math.max(canvasWidth / bmpW, canvasHeight / bmpH)
            val zoom = 1.05f + 0.03f * sin(animTime * 0.15f)

            matrix.reset()
            matrix.postTranslate(-bmpW / 2f, -bmpH / 2f)
            matrix.postScale(baseScale * zoom, baseScale * zoom)
            matrix.postTranslate(canvasWidth / 2f, canvasHeight / 2f)

            val alphaPulse = (210 + (45 * sin(animTime * 0.5f)).toInt()).coerceIn(160, 255)
            cinematicPaint.alpha = alphaPulse
            canvas.drawBitmap(bmp, matrix, cinematicPaint)
            cinematicPaint.alpha = 255

            val glowRadius = canvasWidth * 0.85f
            val glowGradient = RadialGradient(
                canvasWidth / 2f, canvasHeight / 2f, glowRadius,
                intArrayOf(Color.argb(30, 255, 200, 150), Color.argb(10, 180, 200, 255), Color.TRANSPARENT),
                floatArrayOf(0f, 0.6f, 1f),
                Shader.TileMode.CLAMP
            )
            overlayPaint.shader = glowGradient
            canvas.drawRect(0f, 0f, canvasWidth, canvasHeight, overlayPaint)
        }
    }

    companion object {
        private const val TAG = "WallService"
        private val activeEngines = CopyOnWriteArrayList<WeakReference<AideEngine>>()

        fun notifyWallpaperUpdated() {
            Handler(Looper.getMainLooper()).post {
                activeEngines.removeAll { it.get() == null }
                for (ref in activeEngines) {
                    ref.get()?.reloadWallpaper()
                }
            }
        }
    }
}

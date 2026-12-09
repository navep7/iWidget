package com.belaku.homey

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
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

class WallService : WallpaperService() {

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
        private var lowResBitmap: Bitmap? = null
        private var lastPixelSize = -1

        private val matrix = Matrix()
        private var startTimeMs = SystemClock.elapsedRealtime()

        // Crispy nearest-neighbor paint (isFilterBitmap = false) for sharp pixel blocks
        private val pixelPaint = Paint().apply {
            isAntiAlias = false
            isFilterBitmap = false
        }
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

        private val mDrawTask = Runnable { draw() }

        override fun onCreate(sh: SurfaceHolder) {
            super.onCreate(sh)
            mHolder = sh
            setTouchEventsEnabled(true)
            reloadWallpaper()
        }

        fun reloadWallpaper() {
            try {
                diffuseBitmap = DiffuseWallpaperHelper.loadDiffuseBitmap(applicationContext)
                normalBitmap = SetWallWorker.loadWallBitmap(applicationContext)
                if (diffuseBitmap == null) {
                    diffuseBitmap = normalBitmap
                }
                lowResBitmap = null
                lastPixelSize = -1
                if (mVisible) {
                    mHandler.removeCallbacks(mDrawTask)
                    mHandler.post(mDrawTask)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error reloading wallpaper in engine", e)
            }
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
            lowResBitmap = null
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

                var bmp = diffuseBitmap ?: normalBitmap
                if (bmp == null || bmp.isRecycled) {
                    reloadWallpaper()
                    bmp = diffuseBitmap ?: normalBitmap
                }

                if (bmp != null && !bmp.isRecycled) {
                    val time = (SystemClock.elapsedRealtime() - startTimeMs) / 1000f
                    val animTime = time * 0.9f

                    // 1. Dynamic Crispy Pixelation Block Size
                    val pixelSize = (16 + (8 * sin(animTime * 1.2f)).toInt()).coerceAtLeast(6)
                    val smallW = (canvasWidth / pixelSize).toInt().coerceAtLeast(1)
                    val smallH = (canvasHeight / pixelSize).toInt().coerceAtLeast(1)

                    if (lowResBitmap == null || lowResBitmap?.isRecycled == true || lastPixelSize != pixelSize) {
                        lowResBitmap = Bitmap.createScaledBitmap(bmp, smallW, smallH, false)
                        lastPixelSize = pixelSize
                    }

                    val currentLowRes = lowResBitmap ?: bmp
                    val bmpW = currentLowRes.width.toFloat()
                    val bmpH = currentLowRes.height.toFloat()

                    // 2. Pan & Breathing Movements (75% motion range, 90% speed)
                    val baseScale = Math.max(canvasWidth / bmpW, canvasHeight / bmpH) * 2.2f
                    val scale = 1.25f + 0.35f * sin(animTime * 0.9f)
                    val dx = (canvasWidth * 0.45f) * sin(animTime * 0.8f) + (canvasWidth * 0.30f) * cos(animTime * 0.5f)
                    val dy = (canvasHeight * 0.45f) * cos(animTime * 0.7f) + (canvasHeight * 0.30f) * sin(animTime * 1.0f)

                    val finalScale = baseScale * scale
                    val srcCenterX = bmpW / 2f
                    val srcCenterY = bmpH / 2f
                    val dstCenterX = canvasWidth / 2f + dx
                    val dstCenterY = canvasHeight / 2f + dy

                    matrix.reset()
                    matrix.postScale(finalScale, finalScale, srcCenterX, srcCenterY)
                    matrix.postTranslate(dstCenterX - srcCenterX, dstCenterY - srcCenterY)

                    // Draw pixelated bitmap with nearest-neighbor crispness (isFilterBitmap = false) & pan movements
                    canvas.drawBitmap(currentLowRes, matrix, pixelPaint)

                    // 3. Sweeping Ambient Light & Shiny Glare
                    val orbX = canvasWidth / 2f + (canvasWidth * 0.75f) * sin(animTime * 1.1f)
                    val orbY = canvasHeight / 2f + (canvasHeight * 0.75f) * cos(animTime * 0.9f)
                    val orbGradient = RadialGradient(
                        orbX,
                        orbY,
                        canvasWidth * 0.65f,
                        intArrayOf(Color.argb(40, 255, 255, 255), Color.TRANSPARENT),
                        floatArrayOf(0f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    overlayPaint.shader = orbGradient
                    canvas.drawRect(0f, 0f, canvasWidth, canvasHeight, overlayPaint)

                    // Shiny Metallic Glare Sweep
                    val sweepProgress = ((animTime * 0.35f) % 1.8f) - 0.4f
                    val shineX = canvasWidth * sweepProgress
                    val shineY = canvasHeight * sweepProgress
                    val shineGrad = LinearGradient(
                        shineX - 250f, shineY - 250f,
                        shineX + 250f, shineY + 250f,
                        intArrayOf(
                            Color.TRANSPARENT,
                            Color.argb(60, 255, 255, 255),
                            Color.argb(160, 255, 255, 255),
                            Color.argb(60, 255, 255, 255),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 0.35f, 0.5f, 0.65f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    shinyPaint.shader = shineGrad
                    canvas.drawRect(0f, 0f, canvasWidth, canvasHeight, shinyPaint)

                    // Twinkling Specular Crosses
                    val numStars = 10
                    for (i in 0 until numStars) {
                        val phase = animTime * 2.5f + i * 1.3f
                        val starAlpha = (100 + 130 * sin(phase)).toInt().coerceIn(0, 255)
                        if (starAlpha > 30) {
                            val sx = ((i * 147.3f + 50f) % canvasWidth)
                            val sy = ((i * 223.7f + 90f) % canvasHeight)
                            starPaint.color = Color.argb(starAlpha, 255, 255, 255)
                            canvas.drawCircle(sx, sy, 3f, starPaint)
                            canvas.drawLine(sx - 10f, sy, sx + 10f, sy, starPaint)
                            canvas.drawLine(sx, sy - 10f, sx, sy + 10f, starPaint)
                        }
                    }

                    // Shiny Touch Ripple Effect
                    if (touchAlpha > 0 && touchX >= 0) {
                        touchRadius += 16f
                        touchAlpha -= 5
                        if (touchAlpha > 0) {
                            val touchGradient = RadialGradient(
                                touchX,
                                touchY,
                                touchRadius.coerceAtLeast(10f),
                                intArrayOf(Color.argb(touchAlpha, 255, 255, 255), Color.argb(touchAlpha / 2, 200, 240, 255), Color.TRANSPARENT),
                                floatArrayOf(0f, 0.5f, 1f),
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

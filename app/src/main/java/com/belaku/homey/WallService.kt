package com.belaku.homey

import android.graphics.Bitmap
import android.graphics.Color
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
        private val matrix = Matrix()
        private var startTimeMs = SystemClock.elapsedRealtime()

        private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG)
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
                var loaded = DiffuseWallpaperHelper.loadDiffuseBitmap(applicationContext)
                if (loaded == null) {
                    if (SetWallWorker.isWallBitmapInitialized(applicationContext)) {
                        loaded = SetWallWorker.scaledBitmap
                    } else {
                        loaded = SetWallWorker.loadWallBitmap(applicationContext)
                    }
                }
                diffuseBitmap = loaded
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
                touchAlpha = 160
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

                var bmp = diffuseBitmap
                if (bmp == null || bmp.isRecycled) {
                    reloadWallpaper()
                    bmp = diffuseBitmap
                }

                if (bmp != null && !bmp.isRecycled) {
                    // Time in seconds relative to engine start
                    val time = (SystemClock.elapsedRealtime() - startTimeMs) / 1000f

                    val bmpW = bmp.width.toFloat()
                    val bmpH = bmp.height.toFloat()
                    val baseScale = Math.max(canvasWidth / bmpW, canvasHeight / bmpH)

                    // Subtle breathing zoom (reduced to 10% of previous motion)
                    val scale = 1.015f + 0.006f * sin(time * 0.9f)

                    // Subtle figure-8 floating path (reduced to 10% of previous motion)
                    val dx = (canvasWidth * 0.009f) * sin(time * 0.8f) + (canvasWidth * 0.00375f) * cos(time * 0.5f)
                    val dy = (canvasHeight * 0.00975f) * cos(time * 0.7f) + (canvasHeight * 0.003f) * sin(time * 1.0f)

                    val finalScale = baseScale * scale
                    val srcCenterX = bmpW / 2f
                    val srcCenterY = bmpH / 2f
                    val dstCenterX = canvasWidth / 2f + dx
                    val dstCenterY = canvasHeight / 2f + dy

                    matrix.reset()
                    matrix.postScale(finalScale, finalScale, srcCenterX, srcCenterY)
                    matrix.postTranslate(dstCenterX - srcCenterX, dstCenterY - srcCenterY)

                    // Draw bitmap with bilinear filtering
                    canvas.drawBitmap(bmp, matrix, bitmapPaint)

                    // Subtle sweeping ambient light highlight (reduced to 10% of previous motion)
                    val orbX = canvasWidth / 2f + (canvasWidth * 0.035f) * sin(time * 1.1f)
                    val orbY = canvasHeight / 2f + (canvasHeight * 0.035f) * cos(time * 0.9f)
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

                    // Touch Ripple Effect
                    if (touchAlpha > 0 && touchX >= 0) {
                        touchRadius += 14f
                        touchAlpha -= 6
                        if (touchAlpha > 0) {
                            val touchGradient = RadialGradient(
                                touchX,
                                touchY,
                                touchRadius.coerceAtLeast(10f),
                                intArrayOf(Color.argb(touchAlpha, 255, 255, 255), Color.TRANSPARENT),
                                floatArrayOf(0f, 1f),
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
            // Save battery: 60 FPS (16ms) during active touch ripple, 30 FPS (33ms) during ambient motion
            val frameDelay = if (touchAlpha > 0) 16L else 33L
            mHandler.postDelayed(mDrawTask, frameDelay)
        }
    }

    companion object {
        private const val TAG = "WallService"
        private val activeEngines = CopyOnWriteArrayList<WeakReference<AideEngine>>()

        fun notifyWallpaperUpdated() {
            activeEngines.removeAll { it.get() == null }
            for (ref in activeEngines) {
                ref.get()?.reloadWallpaper()
            }
        }
    }
}

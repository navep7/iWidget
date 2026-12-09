package com.belaku.homey

import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.renderscript.Allocation
import android.renderscript.Element
import android.renderscript.RenderScript
import android.renderscript.ScriptIntrinsicBlur
import android.util.Log
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream

object DiffuseWallpaperHelper {

    private const val TAG = "DiffuseWallpaperHelper"
    private const val DIFFUSE_FILENAME = "diffuse_wallpaper.png"

    /**
     * Converts a source bitmap into a 75% blurred Diffuse Wallpaper bitmap for Lock Screen.
     */
    fun createDiffuseBitmap(context: Context, sourceBitmap: Bitmap): Bitmap {
        val width = sourceBitmap.width
        val height = sourceBitmap.height

        // 1. Scale down (0.25x) for 75% diffuse blur
        val scaleFactor = 0.25f
        val scaledWidth = (width * scaleFactor).toInt().coerceAtLeast(1)
        val scaledHeight = (height * scaleFactor).toInt().coerceAtLeast(1)
        val scaledBitmap = Bitmap.createScaledBitmap(sourceBitmap, scaledWidth, scaledHeight, true)

        // 2. Vibrant color matrix enhancement
        val colorMatrix = ColorMatrix().apply {
            setSaturation(1.35f)
        }
        val vibrantBitmap = Bitmap.createBitmap(scaledWidth, scaledHeight, Bitmap.Config.ARGB_8888)
        val canvasVibrant = Canvas(vibrantBitmap)
        val paintVibrant = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(colorMatrix)
        }
        canvasVibrant.drawBitmap(scaledBitmap, 0f, 0f, paintVibrant)
        if (scaledBitmap != sourceBitmap && !scaledBitmap.isRecycled) {
            scaledBitmap.recycle()
        }

        // 3. 75% Blur radius (18.75f out of max 25f)
        val blurredBitmap = blurBitmap(context, vibrantBitmap, 18.75f)
        if (vibrantBitmap != blurredBitmap && !vibrantBitmap.isRecycled) {
            vibrantBitmap.recycle()
        }

        // 4. Scale up to original dimensions
        val diffuseBitmap = Bitmap.createScaledBitmap(blurredBitmap, width, height, true)
        if (blurredBitmap != diffuseBitmap && !blurredBitmap.isRecycled) {
            blurredBitmap.recycle()
        }

        // 5. Subtle ambient lighting vignette
        val finalCanvas = Canvas(diffuseBitmap)
        val centerX = width / 2f
        val centerY = height / 2f
        val radius = Math.max(width, height).toFloat()

        val radialGradient = RadialGradient(
            centerX,
            centerY,
            radius,
            intArrayOf(Color.argb(25, 255, 255, 255), Color.argb(60, 0, 0, 0)),
            floatArrayOf(0.0f, 1.0f),
            Shader.TileMode.CLAMP
        )

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = radialGradient
        }
        finalCanvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), glowPaint)

        return diffuseBitmap
    }

    private fun blurBitmap(context: Context, bitmap: Bitmap, radius: Float): Bitmap {
        return try {
            val rs = RenderScript.create(context)
            val input = Allocation.createFromBitmap(rs, bitmap)
            val output = Allocation.createTyped(rs, input.type)
            val script = ScriptIntrinsicBlur.create(rs, Element.U8_4(rs)).apply {
                setRadius(radius.coerceIn(1f, 25f))
                setInput(input)
            }
            script.forEach(output)
            val result = Bitmap.createBitmap(bitmap.width, bitmap.height, bitmap.config ?: Bitmap.Config.ARGB_8888)
            output.copyTo(result)
            rs.destroy()
            result
        } catch (e: Exception) {
            Log.e(TAG, "RenderScript blur error", e)
            bitmap
        }
    }

    /**
     * Processes source bitmap into a Diffuse Wallpaper and saves it to internal storage.
     */
    fun processAndSaveDiffuseWallpaper(context: Context, sourceBitmap: Bitmap): Bitmap? {
        return try {
            val diffuseBmp = createDiffuseBitmap(context, sourceBitmap)
            val file = getDiffuseFile(context)
            FileOutputStream(file).use { out ->
                diffuseBmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            WallService.notifyWallpaperUpdated()
            diffuseBmp
        } catch (e: Exception) {
            Log.e(TAG, "Error processing/saving diffuse wallpaper", e)
            null
        }
    }

    fun getDiffuseFile(context: Context): File {
        return File(context.filesDir, DIFFUSE_FILENAME)
    }

    fun loadDiffuseBitmap(context: Context): Bitmap? {
        val file = getDiffuseFile(context)
        return if (file.exists() && file.length() > 0) {
            try {
                BitmapFactory.decodeFile(file.absolutePath)
            } catch (e: Exception) {
                null
            }
        } else {
            null
        }
    }

    fun isLiveWallpaperSet(context: Context): Boolean {
        return try {
            val wm = WallpaperManager.getInstance(context)
            val info = wm.wallpaperInfo
            info != null && info.packageName == context.packageName && info.serviceName == WallService::class.java.name
        } catch (e: Exception) {
            false
        }
    }

    fun ensureLiveWallpaper(context: Context) {
        if (isLiveWallpaperSet(context)) {
            WallService.notifyWallpaperUpdated()
        } else {
            applyLiveWallpaperIntent(context)
        }
    }

    /**
     * Launches system Live Wallpaper chooser for WallService.
     */
    fun applyLiveWallpaperIntent(context: Context) {
        try {
            val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
                putExtra(
                    WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                    ComponentName(context, WallService::class.java)
                )
                if (context !is Activity) {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Error opening live wallpaper picker", e)
            try {
                val chooserIntent = Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).apply {
                    if (context !is Activity) {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                }
                context.startActivity(chooserIntent)
            } catch (e2: Exception) {
                Log.e(TAG, "Error opening live wallpaper chooser fallback", e2)
                Toast.makeText(context, "Live wallpaper chooser not available", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

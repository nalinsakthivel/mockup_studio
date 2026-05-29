package com.example

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import java.io.InputStream
import kotlin.math.min

object BitmapUtils {

    /**
     * Loads a bitmap from a content Uri.
     */
    fun loadBitmapFromUri(context: Context, uriString: String): Bitmap? {
        return try {
            val uri = Uri.parse(uriString)
            val resolver = context.contentResolver
            resolver.openInputStream(uri)?.use { inputStream ->
                BitmapFactory.decodeStream(inputStream)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Composites the logo onto the high-resolution device mockup background.
     * Generates a brand-new complete bitmap.
     */
    fun createCompositeMockup(
        context: Context,
        product: ProductInfo,
        logoSource: LogoSource,
        offsetX: Float, // relative offset (-0.5f to 0.5f)
        offsetY: Float,
        scale: Float,
        rotation: Float,
        opacity: Float,
        logoTint: Color?,
        strokes: List<DrawingStroke>, // drawing segments if Sketch source
        customText: String,
        customFont: FontOption,
        customTextColor: Color
    ): Bitmap? {
        return try {
            // 1. Load background resource
            val options = BitmapFactory.Options().apply {
                inMutable = true // Load as mutable if possible, or we create a copy
            }
            val bgBitmap = BitmapFactory.decodeResource(context.resources, product.drawableResId, options) ?: return null

            // 2. Create high-resolution output canvas
            val baseW = bgBitmap.width
            val baseH = bgBitmap.height
            val compositeBitmap = Bitmap.createBitmap(baseW, baseH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(compositeBitmap)

            // 3. Paint original background photo
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(bgBitmap, 0f, 0f, paint)

            // 4. Calculate reference sizing for logo (logo width is proportional to minor axis)
            val minorAxis = min(baseW, baseH)
            val baseLogoSize = minorAxis * 0.35f
            val finalLogoSize = baseLogoSize * scale

            // 5. Compute logo coordinates
            // offsetX and offsetY are relative percentage offsets from center (-0.5f to 0.5f)
            val logoCx = baseW * (0.5f + offsetX)
            val logoCy = baseH * (0.5f + offsetY)

            // 6. Draw the custom logo with transformations
            canvas.save()
            canvas.translate(logoCx, logoCy)
            canvas.rotate(rotation)

            // Apply opacity
            paint.alpha = (opacity.coerceIn(0f, 1f) * 255).toInt()

            when (logoSource) {
                is LogoSource.Template -> {
                    // Match template and draw
                    val template = MockupDetails.Templates.firstOrNull { it.id == logoSource.logoId }
                        ?: MockupDetails.Templates[0]
                    
                    // Setup branding colors inside template drawing
                    if (logoTint != null) {
                        paint.color = logoTint.toArgb()
                    } else {
                        // default elegant brand color
                        paint.color = if (product.id == "hoodie") AndroidColor.WHITE else AndroidColor.BLACK
                    }

                    // Pivot to top-left of template canvas
                    canvas.translate(-finalLogoSize / 2f, -finalLogoSize / 2f)
                    template.drawLogo(canvas, paint, finalLogoSize)
                }

                is LogoSource.TextBrand -> {
                    paint.typeface = customFont.typeface
                    val textToDraw = customText.ifEmpty { "MY BRAND" }
                    paint.color = customTextColor.toArgb()
                    paint.style = Paint.Style.FILL
                    
                    // Auto scale text size based on final logo dimension
                    val textLength = textToDraw.length.coerceAtLeast(3)
                    paint.textSize = finalLogoSize / (textLength * 0.45f)

                    val textBounds = Rect()
                    paint.getTextBounds(textToDraw, 0, textToDraw.length, textBounds)
                    val w = textBounds.width().toFloat()
                    val h = textBounds.height().toFloat()

                    // Draw centered
                    canvas.drawText(textToDraw, -w / 2f, h / 2f, paint)
                }

                is LogoSource.Sketch -> {
                    // Draw strokes
                    paint.style = Paint.Style.STROKE
                    paint.strokeCap = Paint.Cap.ROUND
                    paint.strokeJoin = Paint.Join.ROUND

                    // If zero strokes, draw a placeholder smiley to guide user
                    if (strokes.isEmpty()) {
                        paint.color = Color.White.toArgb()
                        paint.strokeWidth = finalLogoSize * 0.04f
                        paint.style = Paint.Style.STROKE
                        canvas.drawCircle(0f, 0f, finalLogoSize * 0.3f, paint)
                        canvas.drawCircle(-finalLogoSize * 0.1f, -finalLogoSize * 0.1f, finalLogoSize * 0.02f, paint)
                        canvas.drawCircle(finalLogoSize * 0.1f, -finalLogoSize * 0.1f, finalLogoSize * 0.02f, paint)
                        // smile curve
                        val mouthPath = Path()
                        mouthPath.arcTo(
                            -finalLogoSize * 0.15f, -finalLogoSize * 0.1f,
                            finalLogoSize * 0.15f, finalLogoSize * 0.15f,
                            0f, 180f, false
                        )
                        canvas.drawPath(mouthPath, paint)
                    } else {
                        // Drawing strokes mapped to (-0.5f..0.5f) system in sketch pad, scale to final logo boundaries
                        strokes.forEach { stroke ->
                            if (stroke.points.isNotEmpty()) {
                                paint.color = stroke.color.toArgb()
                                // scale visual stroke thickness on composite
                                paint.strokeWidth = stroke.thickness * (finalLogoSize / 300f) // 300f is standard sketch pad width
                                
                                val sketchPath = Path()
                                val startP = stroke.points[0]
                                // Normalized points are mapped around (0,0) from (-150f to 150f)
                                sketchPath.moveTo(startP.x * (finalLogoSize / 300f), startP.y * (finalLogoSize / 300f))
                                for (i in 1 until stroke.points.size) {
                                    val p = stroke.points[i]
                                    sketchPath.lineTo(p.x * (finalLogoSize / 300f), p.y * (finalLogoSize / 300f))
                                }
                                canvas.drawPath(sketchPath, paint)
                            }
                        }
                    }
                }

                is LogoSource.Uploaded -> {
                    // Load and overlay custom image
                    val uploadedUri = logoSource.fileUriString
                    if (uploadedUri != null) {
                        val clientLogo = loadBitmapFromUri(context, uploadedUri)
                        if (clientLogo != null) {
                            val originalW = clientLogo.width.toFloat()
                            val originalH = clientLogo.height.toFloat()
                            val maxDim = Math.max(originalW, originalH)
                            
                            val scaleFactor = finalLogoSize / maxDim
                            val drawW = originalW * scaleFactor
                            val drawH = originalH * scaleFactor

                            val destRect = Rect(
                                (-drawW / 2f).toInt(),
                                (-drawH / 2f).toInt(),
                                (drawW / 2f).toInt(),
                                (drawH / 2f).toInt()
                            )
                            
                            canvas.drawBitmap(clientLogo, null, destRect, paint)
                        } else {
                            // Uri failed, draw placeholder outline
                            drawErrorPlaceholder(canvas, paint, finalLogoSize)
                        }
                    } else {
                        drawErrorPlaceholder(canvas, paint, finalLogoSize)
                    }
                }
            }

            canvas.restore()
            return compositeBitmap
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun drawErrorPlaceholder(canvas: Canvas, paint: Paint, size: Float) {
        paint.color = AndroidColor.RED
        paint.strokeWidth = size * 0.05f
        paint.style = Paint.Style.STROKE
        canvas.drawCircle(0f, 0f, size * 0.4f, paint)
        canvas.drawLine(-size * 0.2f, -size * 0.2f, size * 0.2f, size * 0.2f, paint)
        canvas.drawLine(-size * 0.2f, size * 0.2f, size * 0.2f, -size * 0.2f, paint)
    }

    /**
     * Saves the generated composite Bitmap to the Android device photo gallery safely.
     */
    fun saveBitmapToGallery(context: Context, bitmap: Bitmap, filename: String): Uri? {
        val resolver = context.contentResolver
        val timestamp = System.currentTimeMillis()
        val displayName = "${filename}_$timestamp.png"

        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/MockupStudio")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }

        val imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
        if (imageUri != null) {
            try {
                resolver.openOutputStream(imageUri).use { out ->
                    if (out != null) {
                        val success = bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                        if (!success) return null
                    } else {
                        return null
                    }
                }
                
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(imageUri, contentValues, null, null)
                }
                return imageUri
            } catch (e: Exception) {
                e.printStackTrace()
                // delete corrupt uri if insert failed midway
                try {
                    resolver.delete(imageUri, null, null)
                } catch (ignored: Exception) {}
            }
        }
        return null
    }
}

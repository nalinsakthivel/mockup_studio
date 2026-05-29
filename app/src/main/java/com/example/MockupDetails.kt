package com.example

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.Typeface
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R

// Data structures and assets definitions for the Mockup Studio application.

data class ProductInfo(
    val id: String,
    val name: String,
    val description: String,
    @DrawableRes val drawableResId: Int,
    val defaultScale: Float = 0.5f,
    val defaultOffsetX: Float = 0.0f,
    val defaultOffsetY: Float = -0.1f, // default placement relative to center (-0.5f to 0.5f)
    val maxScale: Float = 2.0f,
    val minScale: Float = 0.1f
)

sealed class LogoSource {
    data class Template(val logoId: String) : LogoSource()
    data class TextBrand(val text: String, val fontId: String, val color: Color) : LogoSource()
    data class Sketch(val strokeId: Long = System.currentTimeMillis()) : LogoSource() // reference to user drawing
    data class Uploaded(val fileUriString: String?) : LogoSource()
}

data class FontOption(
    val id: String,
    val name: String,
    val typeface: Typeface
)

data class DrawingStroke(
    val points: List<android.graphics.PointF> = emptyList(),
    val color: Color = Color.White,
    val thickness: Float = 8f
)

// Define templates that can draw vector shapes dynamically on standard android Canvas
class ProductTemplate(
    val id: String,
    val name: String,
    val quote: String,
    val drawLogo: (Canvas, Paint, Float) -> Unit
)

object MockupDetails {

    val Products = listOf(
        ProductInfo(
            id = "t_shirt",
            name = "Classic White Tee",
            description = "100% Organic Canvas Flatlay",
            drawableResId = R.drawable.img_mockup_t_shirt,
            defaultScale = 0.55f,
            defaultOffsetX = 0.0f,
            defaultOffsetY = -0.15f // centered on chest
        ),
        ProductInfo(
            id = "mug",
            name = "Cozy Ceramic Mug",
            description = "11oz White Mug in Warm Sunset Lighting",
            drawableResId = R.drawable.img_mockup_mug,
            defaultScale = 0.38f,
            defaultOffsetX = 0.0f,
            defaultOffsetY = 0.05f // centered on mug body
        ),
        ProductInfo(
            id = "hoodie",
            name = "Heavyweight Black Hoodie",
            description = "Folded Premium Heavy Cotton Streetwear",
            drawableResId = R.drawable.img_mockup_hoodie,
            defaultScale = 0.48f,
            defaultOffsetX = -0.01f,
            defaultOffsetY = -0.05f // chest area on flatlay
        ),
        ProductInfo(
            id = "tote",
            name = "Organic Canvas Tote",
            description = "Eco Canvas Tote Hanging on Wooden Peg",
            drawableResId = R.drawable.img_mockup_tote,
            defaultScale = 0.52f,
            defaultOffsetX = 0.0f,
            defaultOffsetY = 0.12f // centered on the bag face
        )
    )

    val Fonts = listOf(
        FontOption("serif_bold", "Elegant Serif", Typeface.create("serif", Typeface.BOLD)),
        FontOption("sans_bold", "Bold Modular", Typeface.create("sans-serif", Typeface.BOLD)),
        FontOption("mono_clean", "Tech Monospace", Typeface.create("monospace", Typeface.NORMAL)),
        FontOption("script_italic", "Sleek Script", Typeface.create("sans-serif-condensed", Typeface.BOLD_ITALIC))
    )

    val Templates = listOf(
        ProductTemplate(
            id = "aura",
            name = "AURA STUDIO",
            quote = "Minimalist Balance",
            drawLogo = { canvas, paint, size ->
                val cx = size / 2f
                val cy = size / 2f
                
                // Draw Geometric Ring
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = size * 0.04f
                canvas.drawCircle(cx, cy - size * 0.12f, size * 0.18f, paint)

                paint.style = Paint.Style.FILL
                canvas.drawCircle(cx - size * 0.1f, cy - size * 0.12f, size * 0.03f, paint)
                canvas.drawCircle(cx + size * 0.1f, cy - size * 0.12f, size * 0.03f, paint)

                // Render clean "A U R A" title
                paint.typeface = Typeface.create("serif", Typeface.NORMAL)
                paint.textSize = size * 0.12f
                paint.textAlign = Paint.Align.CENTER
                paint.style = Paint.Style.FILL
                
                canvas.drawText("A U R A", cx, cy + size * 0.22f, paint)

                // Subtitle
                paint.typeface = Typeface.create("sans-serif", Typeface.NORMAL)
                paint.textSize = size * 0.045f
                paint.letterSpacing = 0.15f
                canvas.drawText("DESIGN LAB", cx, cy + size * 0.32f, paint)
                paint.letterSpacing = 0f // reset
            }
        ),
        ProductTemplate(
            id = "elevate",
            name = "ELEVATE LABS",
            quote = "Tech Streetwear",
            drawLogo = { canvas, paint, size ->
                val cx = size / 2f
                val cy = size / 2f

                // Draw Hexagonal emblem
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = size * 0.04f
                
                val path = Path()
                val radius = size * 0.18f
                val centerHexY = cy - size * 0.12f
                for (i in 0..5) {
                    val angle = Math.toRadians((60 * i - 30).toDouble())
                    val x = cx + radius * Math.cos(angle).toFloat()
                    val y = centerHexY + radius * Math.sin(angle).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                canvas.drawPath(path, paint)

                // Upward Arrow in Center of Hexagon
                paint.style = Paint.Style.FILL
                val arrowPath = Path()
                val topY = centerHexY - size * 0.08f
                val bottomY = centerHexY + size * 0.08f
                val widthHalf = size * 0.05f
                arrowPath.moveTo(cx, topY)
                arrowPath.lineTo(cx + widthHalf * 1.5f, centerHexY)
                arrowPath.lineTo(cx + widthHalf, centerHexY)
                arrowPath.lineTo(cx + widthHalf, bottomY)
                arrowPath.lineTo(cx - widthHalf, bottomY)
                arrowPath.lineTo(cx - widthHalf, centerHexY)
                arrowPath.lineTo(cx - widthHalf * 1.5f, centerHexY)
                arrowPath.close()
                canvas.drawPath(arrowPath, paint)

                // Wordmark
                paint.typeface = Typeface.create("sans-serif", Typeface.BOLD)
                paint.textSize = size * 0.12f
                paint.textAlign = Paint.Align.CENTER
                canvas.drawText("ELEVATE", cx, cy + size * 0.22f, paint)

                // Subtitle
                paint.typeface = Typeface.create("monospace", Typeface.NORMAL)
                paint.textSize = size * 0.045f
                canvas.drawText("// TOKYO.MILAN", cx, cy + size * 0.32f, paint)
            }
        ),
        ProductTemplate(
            id = "cosmic",
            name = "COSMIC BREW",
            quote = "Artisanal Coffee & Tea",
            drawLogo = { canvas, paint, size ->
                val cx = size / 2f
                val cy = size / 2f

                // Circular outer ring
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = size * 0.03f
                canvas.drawCircle(cx, cy - size * 0.12f, size * 0.18f, paint)
                
                // Outer dotted ring
                paint.strokeWidth = size * 0.015f
                val dashPath = Path()
                canvas.drawCircle(cx, cy - size * 0.12f, size * 0.22f, paint)

                // Star polygon in center
                paint.style = Paint.Style.FILL
                val starPath = Path()
                val starCenterY = cy - size * 0.12f
                val outerR = size * 0.09f
                val innerR = size * 0.04f
                for (i in 0..9) {
                    val angle = Math.toRadians((36 * i - 90).toDouble())
                    val r = if (i % 2 == 0) outerR else innerR
                    val x = cx + r * Math.cos(angle).toFloat()
                    val y = starCenterY + r * Math.sin(angle).toFloat()
                    if (i == 0) starPath.moveTo(x, y) else starPath.lineTo(x, y)
                }
                starPath.close()
                canvas.drawPath(starPath, paint)

                // Title
                paint.typeface = Typeface.create("monospace", Typeface.BOLD)
                paint.textSize = size * 0.10f
                paint.textAlign = Paint.Align.CENTER
                canvas.drawText("COSMIC", cx, cy + size * 0.22f, paint)

                // Subtitle
                paint.typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
                paint.textSize = size * 0.045f
                canvas.drawText("• BREW CO. •", cx, cy + size * 0.32f, paint)
            }
        ),
        ProductTemplate(
            id = "terra",
            name = "TERRA",
            quote = "Organic Botanicals",
            drawLogo = { canvas, paint, size ->
                val cx = size / 2f
                val cy = size / 2f

                // Leaf Drawing (Monstera style) using Bezier curves
                paint.style = Paint.Style.FILL
                val leafY = cy - size * 0.12f
                val leafPath = Path()
                
                // Draw a beautiful organic teardrop abstract leaf
                leafPath.moveTo(cx, leafY - size * 0.18f)
                leafPath.quadTo(cx + size * 0.16f, leafY - size * 0.08f, cx + size * 0.04f, leafY + size * 0.14f)
                leafPath.lineTo(cx, leafY + size * 0.18f)
                leafPath.lineTo(cx - size * 0.04f, leafY + size * 0.14f)
                leafPath.quadTo(cx - size * 0.16f, leafY - size * 0.08f, cx, leafY - size * 0.18f)
                leafPath.close()
                canvas.drawPath(leafPath, paint)

                // Vein cutouts
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = size * 0.02f
                
                // Let's create high-contrast color blend or erasement. We will just draw clean line cuts if paint is white.
                // We draw lines of the stem
                canvas.drawLine(cx, leafY - size * 0.14f, cx, leafY + size * 0.16f, paint)

                // Wordmark lower-case clean natural
                paint.style = Paint.Style.FILL
                paint.typeface = Typeface.create("serif", Typeface.BOLD)
                paint.textSize = size * 0.13f
                paint.textAlign = Paint.Align.CENTER
                canvas.drawText("terra", cx, cy + size * 0.22f, paint)

                // Subtitle
                paint.typeface = Typeface.create("sans-serif", Typeface.NORMAL)
                paint.textSize = size * 0.04f
                paint.letterSpacing = 0.2f
                canvas.drawText("ORGANIC LIVING", cx, cy + size * 0.32f, paint)
                paint.letterSpacing = 0f
            }
        )
    )
}

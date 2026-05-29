package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PointF
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ExportState {
    object Idle : ExportState
    object Exporting : ExportState
    data class Success(val fileUriString: String) : ExportState
    data class Error(val message: String) : ExportState
}

class MockupViewModel : ViewModel() {

    // 1. Core Selection State
    var selectedProduct by mutableStateOf(MockupDetails.Products[0])
        private set

    var logoSource by mutableStateOf<LogoSource>(LogoSource.Template(MockupDetails.Templates[0].id))
        private set

    // 2. Transformed Placement Properties
    var offsetX by mutableStateOf(0.0f) // -0.5f to 0.5f local container offset
    var offsetY by mutableStateOf(-0.15f) // matched to default
    var logoScale by mutableStateOf(0.55f)
    var logoRotation by mutableStateOf(0.0f)
    var logoOpacity by mutableStateOf(1.0f)
    var logoTint by mutableStateOf<Color?>(null) // null means template's styled paint

    // 3. Typographical Customizer State
    var customText by mutableStateOf("BRAND")
    var selectedFont by mutableStateOf(MockupDetails.Fonts[0])
    var customTextColor by mutableStateOf(Color.White)

    // 4. Sketchpad State
    var completedStrokes by mutableStateOf<List<DrawingStroke>>(emptyList())
    var currentStrokePoints = mutableListOf<PointF>()
    var brushColor by mutableStateOf(Color.White)
    var brushThickness by mutableStateOf(8f)

    // 5. Gallery Upload State
    var uploadedUriString by mutableStateOf<String?>(null)
        private set

    // 6. Export State Flow
    private val _exportState = MutableStateFlow<ExportState>(ExportState.Idle)
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

    init {
        resetToProductDefault(MockupDetails.Products[0])
    }

    fun selectProduct(product: ProductInfo) {
        selectedProduct = product
        resetToProductDefault(product)
    }

    fun selectLogoSource(source: LogoSource) {
        logoSource = source
        // Adjust default palette depending on selection
        if (source is LogoSource.Template) {
            // hoodie is black, white outlines are best. Others light, black outlines are best.
            logoTint = null
        }
    }

    fun updateLogoText(text: String) {
        customText = text
    }

    fun updateSelectedFont(font: FontOption) {
        selectedFont = font
    }

    fun updateCustomTextColor(color: Color) {
        customTextColor = color
    }

    fun setUploadedLogo(uri: Uri?) {
        uploadedUriString = uri?.toString()
        if (uri != null) {
            selectLogoSource(LogoSource.Uploaded(uri.toString()))
        }
    }

    // Sketching engine input
    fun startNewStroke(x: Float, y: Float) {
        currentStrokePoints = mutableListOf(PointF(x, y))
    }

    fun addPointToStroke(x: Float, y: Float) {
        currentStrokePoints.add(PointF(x, y))
        // Trigger re-composition by updating state
        val updatedStrokes = completedStrokes.toMutableList()
        // If sketching, update temporary visual display
    }

    fun finishCurrentStroke() {
        if (currentStrokePoints.size > 0) {
            val newStroke = DrawingStroke(
                points = currentStrokePoints.toList(),
                color = brushColor,
                thickness = brushThickness
            )
            completedStrokes = completedStrokes + newStroke
            currentStrokePoints = mutableListOf()
            selectLogoSource(LogoSource.Sketch())
        }
    }

    fun clearSketchPad() {
        completedStrokes = emptyList()
        currentStrokePoints = mutableListOf()
        if (logoSource is LogoSource.Sketch) {
            selectLogoSource(LogoSource.Template(MockupDetails.Templates[0].id))
        }
    }

    fun undoLastStroke() {
        if (completedStrokes.isNotEmpty()) {
            completedStrokes = completedStrokes.dropLast(1)
            if (completedStrokes.isEmpty()) {
                clearSketchPad()
            }
        }
    }

    fun resetToProductDefault(product: ProductInfo) {
        offsetX = product.defaultOffsetX
        offsetY = product.defaultOffsetY
        logoScale = product.defaultScale
        logoRotation = 0.0f
        logoOpacity = 1.0f
    }

    fun updateBrushColor(color: Color) {
        brushColor = color
    }

    fun updateBrushThickness(thickness: Float) {
        brushThickness = thickness
    }

    fun clearExportState() {
        _exportState.value = ExportState.Idle
    }

    /**
     * Composites and exports the mockup bitmap on a background IO thread
     */
    fun exportMockupToGallery(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            _exportState.value = ExportState.Exporting
            
            val compositeBitmap = BitmapUtils.createCompositeMockup(
                context = context,
                product = selectedProduct,
                logoSource = logoSource,
                offsetX = offsetX,
                offsetY = offsetY,
                scale = logoScale,
                rotation = logoRotation,
                opacity = logoOpacity,
                logoTint = logoTint,
                strokes = completedStrokes,
                customText = customText,
                customFont = selectedFont,
                customTextColor = customTextColor
            )

            if (compositeBitmap != null) {
                val savedUri = BitmapUtils.saveBitmapToGallery(
                    context, 
                    compositeBitmap, 
                    "Mockup_${selectedProduct.id}"
                )

                if (savedUri != null) {
                    _exportState.value = ExportState.Success(savedUri.toString())
                } else {
                    _exportState.value = ExportState.Error("Could not save to gallery storage.")
                }
            } else {
                _exportState.value = ExportState.Error("Failed to render composite mockup bitmap.")
            }
        }
    }
}

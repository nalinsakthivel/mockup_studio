package com.example

import android.content.Context
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.verticalScroll
import com.example.ui.theme.MyApplicationTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.NativeCanvas
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.io.File
import kotlin.math.min

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MockupStudioApp(
    viewModel: MockupViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()

    // Intent file selector
    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.setUploadedLogo(uri)
            Toast.makeText(context, "Logo loaded successfully!", Toast.LENGTH_SHORT).show()
        }
    }

    // Active Tab tracker inside controls
    var activeTab by remember { mutableStateOf("products") }

    // Dynamic self-contained theme switcher for the Bento Grid demo to switch Light / Dark instantly
    var isDarkMode by remember { mutableStateOf(false) }
    val systemDarkMode = isSystemInDarkTheme()
    var hasInitializedTheme by remember { mutableStateOf(false) }
    LaunchedEffect(systemDarkMode) {
        if (!hasInitializedTheme) {
            isDarkMode = systemDarkMode
            hasInitializedTheme = true
        }
    }

    MyApplicationTheme(darkTheme = isDarkMode, dynamicColor = false) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "MOCKUP STUDIO",
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 2.sp,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Bento Grid Creative Suite",
                                fontSize = 10.sp,
                                letterSpacing = 1.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                viewModel.resetToProductDefault(viewModel.selectedProduct)
                                Toast.makeText(context, "Layout reset to ideal parameters", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.testTag("reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reset",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    actions = {
                        // Theme Switcher for testing both Light Bento vs Dark Bento modes!
                        IconButton(
                            onClick = { isDarkMode = !isDarkMode }
                        ) {
                            Icon(
                                imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "Toggle Bento Theme",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = {
                                // Quick info tips
                                Toast.makeText(
                                    context,
                                    "Drag the brand on the preview image, or use sliders below to size and rotate!",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Help Info",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = { viewModel.exportMockupToGallery(context) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("export_button"),
                        shape = RoundedCornerShape(28.dp), // Bento styling match 28dp
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "SAVE PRODUCT MOCKUP",
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.background,
            modifier = modifier.fillMaxSize()
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .verticalScroll(scrollState),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                // ==================== 1. HERO PREVIEW CANVAS (Featured Bento Tile Layout) ====================
                Box(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(28.dp)
                            )
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(28.dp)
                            )
                            .padding(12.dp)
                    ) {
                        MockupCanvasContainer(viewModel = viewModel)
                        Spacer(modifier = Modifier.height(10.dp))
                        
                        // Active canvas details badge inside the bento tile
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Checkroom,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${viewModel.selectedProduct.name} Active",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Helper text guiding direct gestures inside a clean Bento chip
                Card(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "⚡ Drag directly on the mockup to reposition the logo free-form",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ==================== 2. TAB CONTROL SYSTEM ====================
                TabSelectionHeader(
                    activeTab = activeTab,
                    onTabSelected = { activeTab = it }
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Active tab panels
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .background(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(28.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(28.dp)
                        )
                        .padding(16.dp)
                ) {
                    when (activeTab) {
                        "products" -> ProductCatalogTab(viewModel = viewModel)
                        "logo" -> LogoSourceTab(
                            viewModel = viewModel,
                            onRequestUpload = { logoPickerLauncher.launch("image/*") }
                        )
                        "adjust" -> PlacementAdjustmentTab(viewModel = viewModel)
                    }
                }

                Spacer(modifier = Modifier.height(30.dp))
            }
        }
    }

    // ==================== 3. EXPORT SUCCESS / LOADING DIALOG ====================
    ExportStatusHandler(
        exportState = exportState,
        onDismiss = { viewModel.clearExportState() }
    )
}

/**
 * Renders the responsive real-time layout canvas displaying product photos and logo translations.
 */
@Composable
fun MockupCanvasContainer(
    viewModel: MockupViewModel,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var containerWidthPx by remember { mutableStateOf(1f) }
    var containerHeightPx by remember { mutableStateOf(1f) }

    val selectedProduct = viewModel.selectedProduct
    val logoSource = viewModel.logoSource
    val offsetX = viewModel.offsetX
    val offsetY = viewModel.offsetY
    val logoScale = viewModel.logoScale
    val logoRotation = viewModel.logoRotation
    val logoOpacity = viewModel.logoOpacity
    val logoTint = viewModel.logoTint
    val strokes = viewModel.completedStrokes
    val customText = viewModel.customText
    val selectedFont = viewModel.selectedFont
    val customTextColor = viewModel.customTextColor
    val uploadedUriString = viewModel.uploadedUriString

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f) // Square design canvas format
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF161618))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f),
                shape = RoundedCornerShape(24.dp)
            )
            .testTag("mockup_container"),
        contentAlignment = Alignment.Center
    ) {
        val containerWidth = maxWidth
        val containerHeight = maxHeight

        val measuredW = with(density) { containerWidth.toPx() }
        val measuredH = with(density) { containerHeight.toPx() }
        
        LaunchedEffect(measuredW, measuredH) {
            containerWidthPx = if (measuredW > 0f) measuredW else 1f
            containerHeightPx = if (measuredH > 0f) measuredH else 1f
        }

        // 1. Draw Mockup Background Photo
        Image(
            painter = painterResource(id = selectedProduct.drawableResId),
            contentDescription = selectedProduct.name,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // 2. Drag-To-Reposition Logo overlay
        val minorAxis = minOf(containerWidth, containerHeight)
        val baseLogoSize = minorAxis * 0.35f
        val logoSize = baseLogoSize * logoScale

        // Map fractional offset to local offsets
        val absoluteX = containerWidth * offsetX
        val absoluteY = containerHeight * offsetY

        Box(
            modifier = Modifier
                .offset(x = absoluteX, y = absoluteY)
                .graphicsLayer {
                    rotationZ = logoRotation
                    alpha = logoOpacity
                }
                .pointerInput(selectedProduct.id) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        // Normalize pixel change to relative percentage system
                        val rx = dragAmount.x / containerWidthPx
                        val ry = dragAmount.y / containerHeightPx
                        viewModel.offsetX = (viewModel.offsetX + rx).coerceIn(-0.5f, 0.5f)
                        viewModel.offsetY = (viewModel.offsetY + ry).coerceIn(-0.5f, 0.5f)
                    }
                }
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(4.dp)
                )
                .padding(4.dp)
                .testTag("logo_overlay_container"),
            contentAlignment = Alignment.Center
        ) {
            when (logoSource) {
                is LogoSource.Template -> {
                    val template = MockupDetails.Templates.firstOrNull { it.id == logoSource.logoId }
                        ?: MockupDetails.Templates[0]

                    Canvas(
                        modifier = Modifier
                            .size(logoSize)
                            .testTag("template_logo")
                    ) {
                        drawIntoCanvas { canvas ->
                            val nativeCanvas = canvas.nativeCanvas
                            val paint = Paint().apply {
                                isAntiAlias = true
                                color = (logoTint ?: if (selectedProduct.id == "hoodie") Color.White else Color.Black).toArgb()
                            }
                            // scale and render vector onto Compose native Canvas
                            template.drawLogo(nativeCanvas, paint, size.width)
                        }
                    }
                }

                is LogoSource.TextBrand -> {
                    Canvas(
                        modifier = Modifier
                            .size(logoSize)
                            .testTag("text_logo")
                    ) {
                        drawIntoCanvas { canvas ->
                            val nativeCanvas = canvas.nativeCanvas
                            val textToDraw = customText.ifEmpty { "BRAND" }
                            val textLength = textToDraw.length.coerceAtLeast(3)
                            
                            val paint = Paint().apply {
                                isAntiAlias = true
                                typeface = selectedFont.typeface
                                color = customTextColor.toArgb()
                                style = Paint.Style.FILL
                                textSize = size.width / (textLength * 0.45f)
                                textAlign = Paint.Align.CENTER
                            }

                            val textBounds = Rect()
                            paint.getTextBounds(textToDraw, 0, textToDraw.length, textBounds)
                            val h = textBounds.height().toFloat()

                            // Draw text horizontally and vertically centered
                            nativeCanvas.drawText(textToDraw, size.width / 2f, size.height / 2f + h / 2f, paint)
                        }
                    }
                }

                is LogoSource.Sketch -> {
                    Canvas(
                        modifier = Modifier
                            .size(logoSize)
                            .testTag("sketch_logo")
                    ) {
                        val scaleFactor = size.width / 300f
                        val cx = size.width / 2f
                        val cy = size.height / 2f

                        if (strokes.isEmpty()) {
                            // Smile help guide
                            drawIntoCanvas { canvas ->
                                val nCanvas = canvas.nativeCanvas
                                val paint = Paint().apply {
                                    isAntiAlias = true
                                    color = Color.White.toArgb()
                                    strokeWidth = size.width * 0.04f
                                    style = Paint.Style.STROKE
                                }
                                nCanvas.drawCircle(cx, cy, size.width * 0.3f, paint)
                                nCanvas.drawCircle(cx - size.width * 0.1f, cy - size.width * 0.1f, size.width * 0.02f, paint)
                                nCanvas.drawCircle(cx + size.width * 0.1f, cy - size.width * 0.1f, size.width * 0.02f, paint)
                                
                                val mouthPath = Path()
                                mouthPath.arcTo(
                                    cx - size.width * 0.15f, cy - size.width * 0.1f,
                                    cx + size.width * 0.15f, cy + size.width * 0.15f,
                                    0f, 180f, false
                                )
                                nCanvas.drawPath(mouthPath, paint)
                            }
                        } else {
                            strokes.forEach { stroke ->
                                if (stroke.points.isNotEmpty()) {
                                    val path = androidx.compose.ui.graphics.Path().apply {
                                        val first = stroke.points[0]
                                        moveTo(cx + first.x * scaleFactor, cy + first.y * scaleFactor)
                                        for (i in 1 until stroke.points.size) {
                                            val p = stroke.points[i]
                                            lineTo(cx + p.x * scaleFactor, cy + p.y * scaleFactor)
                                        }
                                    }
                                    drawPath(
                                        path = path,
                                        color = stroke.color,
                                        style = Stroke(
                                            width = stroke.thickness * scaleFactor,
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                is LogoSource.Uploaded -> {
                    if (uploadedUriString != null) {
                        val context = LocalContext.current
                        val bitmapState = remember(uploadedUriString) {
                            mutableStateOf<android.graphics.Bitmap?>(null)
                        }
                        LaunchedEffect(uploadedUriString) {
                            bitmapState.value = BitmapUtils.loadBitmapFromUri(context, uploadedUriString)
                        }

                        val loadedBmp = bitmapState.value
                        if (loadedBmp != null) {
                            Image(
                                bitmap = loadedBmp.asImageBitmap(),
                                contentDescription = "Uploaded Brand Logo",
                                modifier = Modifier
                                    .size(logoSize)
                                    .testTag("uploaded_logo_bitmap"),
                                contentScale = ContentScale.Fit
                            )
                        } else {
                            Box(
                                modifier = Modifier.size(logoSize),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    } else {
                        IconButton(onClick = { /* handled externally */ }) {
                            Icon(
                                imageVector = Icons.Default.CloudUpload,
                                contentDescription = "Upload failure placeholder",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Top Tab selection header.
 */
@Composable
fun TabSelectionHeader(
    activeTab: String,
    onTabSelected: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(24.dp))
            .padding(6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        val tabs = listOf(
            Triple("products", "Products", Icons.Default.Checkroom),
            Triple("logo", "Brand Logo", Icons.Default.Brush),
            Triple("adjust", "Placement", Icons.Default.Tune)
        )

        tabs.forEach { (id, label, icon) ->
            val isActive = activeTab == id
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isActive) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { onTabSelected(id) }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = label,
                        color = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Tab Content: Products Picker
 */
@Composable
fun ProductCatalogTab(viewModel: MockupViewModel) {
    val selectedProduct = viewModel.selectedProduct

    Column {
        Text(
            text = "CHOOSE PRODUCT CANVAS",
            fontWeight = FontWeight.Black,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.primary,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(12.dp))
        
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val chunked = MockupDetails.Products.chunked(2)
            chunked.forEach { rowProducts ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowProducts.forEach { product ->
                        val isSelected = selectedProduct.id == product.id
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.9f)
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer 
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                )
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .clickable { viewModel.selectProduct(product) }
                                .padding(12.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                // Mini mockup icon container
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = product.drawableResId),
                                        contentDescription = product.name,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                
                                Spacer(modifier = Modifier.height(10.dp))
                                
                                // Clean descriptive layout underneath
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = product.name.replace("Classic ", "").replace("Heavyweight ", "").replace("Cozy ", "").replace("Organic ", ""),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = when(product.id) {
                                                "t_shirt" -> "Canvas Tee"
                                                "mug" -> "Ceramic Mug"
                                                "hoodie" -> "Heavy Cotton"
                                                else -> "Eco Canvas"
                                            },
                                            fontSize = 10.sp,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tab Content: Custom Designing Logo Picker
 */
@Composable
fun LogoSourceTab(
    viewModel: MockupViewModel,
    onRequestUpload: () -> Unit
) {
    val logoSource = viewModel.logoSource
    var brandingMode by remember { mutableStateOf("template") }

    Column {
        // Branding Options Subtab
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val modes = listOf(
                Pair("template", "Templates"),
                Pair("text", "Text Spec"),
                Pair("sketch", "Sketchpad"),
                Pair("upload", "Upload")
            )
            modes.forEach { (mode, label) ->
                val isSelected = brandingMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent)
                        .clickable { brandingMode = mode }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Context Sub-Views
        when (brandingMode) {
            "template" -> TemplateModeView(viewModel = viewModel)
            "text" -> TextModeView(viewModel = viewModel)
            "sketch" -> SketchModeView(viewModel = viewModel)
            "upload" -> UploadModeView(viewModel = viewModel, onRequestUpload = onRequestUpload)
        }
    }
}

@Composable
fun TemplateModeView(viewModel: MockupViewModel) {
    val currentSource = viewModel.logoSource
    val activeTemplateId = if (currentSource is LogoSource.Template) currentSource.logoId else ""

    Column {
        Text(
            text = "SELECT EMBLEM TEMPLATE",
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(10.dp))
        
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            items(MockupDetails.Templates) { template ->
                val isSelected = activeTemplateId == template.id
                Card(
                    modifier = Modifier
                        .size(width = 115.dp, height = 125.dp)
                        .clickable { viewModel.selectLogoSource(LogoSource.Template(template.id)) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    border = BorderStroke(
                        1.dp, 
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(38.dp)) {
                                drawIntoCanvas { canvas ->
                                    val nativeCanvas = canvas.nativeCanvas
                                    val paint = Paint().apply {
                                        isAntiAlias = true
                                        color = AndroidColor.BLACK
                                    }
                                    template.drawLogo(nativeCanvas, paint, size.width)
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Text(
                            text = template.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Color selector tinting the template logo
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "LOGO INK TINT",
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val colors = listOf(
                Pair(null, "Mockup Style"), // automatic
                Pair(Color.White, "White Ink"),
                Pair(Color(0xFF212121), "Black Ink"),
                Pair(Color(0xFFFA9B3A), "Electric Amber"),
                Pair(Color(0xFFE53935), "Studio Red"),
                Pair(Color(0xFF00E676), "Mint Eco")
            )
            colors.forEach { (color, name) ->
                val isSelected = viewModel.logoTint == color
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(color ?: Color.DarkGray)
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.LightGray.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { viewModel.logoTint = color }
                )
            }
        }
    }
}

@Composable
fun TextModeView(viewModel: MockupViewModel) {
    val selectedFont = viewModel.selectedFont
    val customTextColor = viewModel.customTextColor

    Column {
        Text(
            text = "ENTER BRAND TYPEFACE",
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        
        OutlinedTextField(
            value = viewModel.customText,
            onValueChange = { 
                viewModel.updateLogoText(it)
                viewModel.selectLogoSource(LogoSource.TextBrand(it, selectedFont.id, customTextColor))
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("text_logo_input"),
            placeholder = { Text("e.g. AURA LABS") },
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                focusedBorderColor = MaterialTheme.colorScheme.primary
            ),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "SELECT FONT STYLE (2x2 Bento Matrix)",
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        // Re-engineered as a gorgeous 2x2 Bento Grid for font cells!
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val chunkedFonts = MockupDetails.Fonts.chunked(2)
            chunkedFonts.forEach { rowFonts ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowFonts.forEach { font ->
                        val isSelected = selectedFont.id == font.id
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer 
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                )
                                .border(
                                    width = 1.dp, 
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), 
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    viewModel.updateSelectedFont(font)
                                    viewModel.selectLogoSource(LogoSource.TextBrand(viewModel.customText, font.id, customTextColor))
                                }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = font.name,
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "BRAND TEXT COLOR",
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val palette = listOf(
                Color.White,
                Color(0xFF212121),
                Color(0xFFFFB300),
                Color(0xFFE53935),
                Color(0xFF1E88E5),
                Color(0xFF43A047),
                Color(0xFF8E24AA)
            )
            palette.forEach { clr ->
                val isSelected = customTextColor == clr
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(clr)
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.LightGray.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable {
                            viewModel.updateCustomTextColor(clr)
                            viewModel.selectLogoSource(LogoSource.TextBrand(viewModel.customText, selectedFont.id, clr))
                        }
                )
            }
        }
    }
}

@Composable
fun SketchModeView(viewModel: MockupViewModel) {
    val completedStrokes = viewModel.completedStrokes
    var containerWidthPx by remember { mutableStateOf(1f) }
    var containerHeightPx by remember { mutableStateOf(1f) }
    val gridLineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SKETCH BRAND DOODLE",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Gray
            )
            
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Button(
                    onClick = { viewModel.undoLastStroke() },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2C32)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Undo",
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Undo", fontSize = 10.sp)
                }

                Button(
                    onClick = { viewModel.clearSketchPad() },
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Clear",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Clear", fontSize = 10.sp, color = MaterialTheme.colorScheme.error)
                }
            }
        }
        
        Spacer(modifier = Modifier.height(8.dp))

        // Drawing workspace card with blueprint grid pattern!
        Box(
            modifier = Modifier
                .size(height = 200.dp, width = 300.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(18.dp)
                )
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            val rx = offset.x - 150f
                            val ry = offset.y - 100f
                            viewModel.startNewStroke(rx, ry)
                        },
                        onDragEnd = {
                            viewModel.finishCurrentStroke()
                        },
                        onDragCancel = {
                            viewModel.finishCurrentStroke()
                        }
                    ) { change, dragAmount ->
                        change.consume()
                        val rx = change.position.x - 150f
                        val ry = change.position.y - 100f
                        viewModel.addPointToStroke(rx, ry)
                    }
                }
                .testTag("sketch_drawing_pad"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f

                // Technical drawing board lines - Dynamic to fit Light / Dark
                val step = 25f
                for (x in 1..(size.width / step).toInt()) {
                    drawLine(
                        color = gridLineColor,
                        start = Offset(x * step, 0f),
                        end = Offset(x * step, size.height),
                        strokeWidth = 1f
                    )
                }
                for (y in 1..(size.height / step).toInt()) {
                    drawLine(
                        color = gridLineColor,
                        start = Offset(0f, y * step),
                        end = Offset(size.width, y * step),
                        strokeWidth = 1f
                    )
                }

                // Render strokes
                completedStrokes.forEach { stroke ->
                    if (stroke.points.isNotEmpty()) {
                        val path = androidx.compose.ui.graphics.Path().apply {
                            val first = stroke.points[0]
                            moveTo(cx + first.x, cy + first.y)
                            for (i in 1 until stroke.points.size) {
                                val p = stroke.points[i]
                                lineTo(cx + p.x, cy + p.y)
                            }
                        }
                        drawPath(
                            path = path,
                            color = stroke.color,
                            style = Stroke(
                                width = stroke.thickness,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }

                // Draw active stroke
                val activeStrokePoints = viewModel.currentStrokePoints
                if (activeStrokePoints.isNotEmpty()) {
                    val path = androidx.compose.ui.graphics.Path().apply {
                        val first = activeStrokePoints[0]
                        moveTo(cx + first.x, cy + first.y)
                        for (i in 1 until activeStrokePoints.size) {
                            val p = activeStrokePoints[i]
                            lineTo(cx + p.x, cy + p.y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = viewModel.brushColor,
                        style = Stroke(
                            width = viewModel.brushThickness,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }
        }

        // Color and thickness sliders details
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Brush thickness (${viewModel.brushThickness.toInt()}px)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Slider(
                value = viewModel.brushThickness,
                onValueChange = { viewModel.updateBrushThickness(it) },
                valueRange = 2f..30f,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            val brushes = listOf(
                Color.White,
                Color(0xFFFA9B3A),
                Color(0xFF00E676),
                Color(0xFF00B0FF),
                Color(0xFFFF1744),
                Color(0xFFD500F9)
            )
            brushes.forEach { clr ->
                val isSelected = viewModel.brushColor == clr
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(clr)
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.LightGray.copy(alpha = 0.5f),
                            shape = CircleShape
                        )
                        .clickable { viewModel.updateBrushColor(clr) }
                )
            }
        }
    }
}

@Composable
fun UploadModeView(
    viewModel: MockupViewModel,
    onRequestUpload: () -> Unit
) {
    val uploaded = viewModel.uploadedUriString

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("upload_mode_container"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "UPLOAD BRAND LOGO FILE",
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            letterSpacing = 1.sp,
            modifier = Modifier.align(Alignment.Start)
        )
        
        Spacer(modifier = Modifier.height(10.dp))

        // Dotted lavender/slate featured Bento Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                .border(
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(20.dp)
                )
                .clickable { onRequestUpload() },
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(16.dp)
            ) {
                if (uploaded != null) {
                    Icon(
                        imageVector = Icons.Default.CloudDone,
                        contentDescription = "Uploaded completed",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Logo File Active",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Tap to replace with another image",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = "Upload trigger",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Upload PNG / SVG / JPG logo",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Supports transparent backgrounds",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}

/**
 * Tab Content: Position, scale, and rotate sliders
 */
@Composable
fun PlacementAdjustmentTab(viewModel: MockupViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "PRECISION LOGO COMPOSITION",
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.primary,
            letterSpacing = 1.sp
        )

        // 1. Scale Bento Micro-Tile
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.ZoomIn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Logo Scale Size", 
                            fontSize = 12.sp, 
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "%.2fx".format(viewModel.logoScale), 
                        fontSize = 12.sp, 
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Slider(
                    value = viewModel.logoScale,
                    onValueChange = { viewModel.logoScale = it },
                    valueRange = viewModel.selectedProduct.minScale..viewModel.selectedProduct.maxScale,
                    modifier = Modifier.testTag("scale_slider")
                )
            }
        }

        // 2. Rotation Bento Micro-Tile
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Autorenew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Rotation Angle", 
                            fontSize = 12.sp, 
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "${viewModel.logoRotation.toInt()}°", 
                        fontSize = 12.sp, 
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Slider(
                    value = viewModel.logoRotation,
                    onValueChange = { viewModel.logoRotation = it },
                    valueRange = 0f..360f,
                    modifier = Modifier.testTag("rotation_slider")
                )
            }
        }

        // 3. Opacity Bento Micro-Tile
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Opacity,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Opacity Transparency", 
                            fontSize = 12.sp, 
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "${(viewModel.logoOpacity * 100).toInt()}%", 
                        fontSize = 12.sp, 
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Slider(
                    value = viewModel.logoOpacity,
                    onValueChange = { viewModel.logoOpacity = it },
                    valueRange = 0.1f..1.0f,
                    modifier = Modifier.testTag("opacity_slider")
                )
            }
        }

        // 4. Move Coordinates Precision Handles (Featured Mint Blue Bento Controller Bloc)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.ControlCamera,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Fine Coordinates Pad", 
                        fontSize = 13.sp, 
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val controllerButtons = listOf(
                        Triple("← Left", Icons.Default.ArrowBack) {
                            viewModel.offsetX = (viewModel.offsetX - 0.02f).coerceIn(-0.5f, 0.5f)
                        },
                        Triple("Right →", Icons.Default.ArrowForward) {
                            viewModel.offsetX = (viewModel.offsetX + 0.02f).coerceIn(-0.5f, 0.5f)
                        },
                        Triple("↑ Up", Icons.Default.ArrowUpward) {
                            viewModel.offsetY = (viewModel.offsetY - 0.02f).coerceIn(-0.5f, 0.5f)
                        },
                        Triple("Down ↓", Icons.Default.ArrowDownward) {
                            viewModel.offsetY = (viewModel.offsetY + 0.02f).coerceIn(-0.5f, 0.5f)
                        }
                    )

                    controllerButtons.forEach { (label, icon, action) ->
                        Button(
                            onClick = action,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 10.dp, horizontal = 4.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = label.replace("← ", "").replace(" →", "").replace("↑ ", "").replace(" ↓", ""), 
                                    fontSize = 10.sp, 
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Overlay Dialog reporting composite results
 */
@Composable
fun ExportStatusHandler(
    exportState: ExportState,
    onDismiss: () -> Unit
) {
    if (exportState is ExportState.Idle) return

    Dialog(onDismissRequest = { if (exportState is ExportState.Success) onDismiss() }) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E22)),
            border = BorderStroke(1.dp, Color(0xFF33333A))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                when (exportState) {
                    is ExportState.Exporting -> {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(50.dp)
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "COMPOSITING HIGH-RES RENDER...",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color.LightGray,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Combining graphics layers into gallery format",
                            fontSize = 11.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    }

                    is ExportState.Success -> {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Success",
                            tint = Color(0xFF00E676),
                            modifier = Modifier.size(60.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "SAVED TO PHOTOS!",
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                            color = Color.White,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Your custom product mockup has been rendered and added to the Pictures/MockupStudio directory of your gallery.",
                            fontSize = 11.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("DONE", fontWeight = FontWeight.Bold)
                        }
                    }

                    is ExportState.Error -> {
                        Icon(
                            imageVector = Icons.Default.Error,
                            contentDescription = "Error",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(60.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "EXPORT FAILED",
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.error,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = exportState.message,
                            fontSize = 12.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray)
                        ) {
                            Text("CLOSE", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                    else -> {}
                }
            }
        }
    }
}

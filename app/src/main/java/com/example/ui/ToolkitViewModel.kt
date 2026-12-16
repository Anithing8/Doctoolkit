package com.example.ui

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ToolkitPreferences
import com.example.model.AspectRatioOption
import com.example.model.BgBackdropOption
import com.example.model.DocScanMode
import com.example.model.DpiOption
import com.example.model.GovtDocumentSpec
import com.example.model.IdMergeLayout
import com.example.model.ImageFormatOption
import com.example.model.PassportSheetLayout
import com.example.model.PdfCompressionLevel
import com.example.model.PdfPageSizeOption
import com.example.model.PdfRotationOption
import com.example.model.PdfToImageDpi
import com.example.model.ProcessedOutput
import com.example.model.ProcessingState
import com.example.model.RotationOption
import com.example.model.ToolCategory
import com.example.model.ToolId
import com.example.model.WatermarkColorOption
import com.example.model.WatermarkPlacement
import com.example.processing.BackgroundRemover
import com.example.processing.ImageProcessor
import com.example.processing.PdfProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class PickedFile(
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long? = null,
    val detailHint: String? = null,
    val thumbnail: Bitmap? = null
)

data class WorkspaceFormState(
    val primaryFile: PickedFile? = null,
    val secondaryFile: PickedFile? = null,
    val multiFiles: List<PickedFile> = emptyList(),
    val detectedPdfPages: Int? = null,
    val detectedImageWidth: Int? = null,
    val detectedImageHeight: Int? = null,

    // Human Portrait Background Remover
    val bgBackdrop: BgBackdropOption = BgBackdropOption.TRANSPARENT,
    val bgSensitivity: Float = 0.55f,
    val bgEdgeFeather: Float = 0.35f,
    val bgDecontaminateEdges: Boolean = true,

    // Govt Photo & Sig Resizer
    val govtSpec: GovtDocumentSpec = GovtDocumentSpec.PAN_PHOTO,
    val govtEnforceMaxKb: Boolean = false,
    val govtMaxKbText: String = "50",

    // Passport Photo Maker
    val passportLayout: PassportSheetLayout = PassportSheetLayout.SINGLE,
    val passportWhiteBackdrop: Boolean = false,

    // Merge ID Cards
    val idMergeLayout: IdMergeLayout = IdMergeLayout.VERTICAL,

    // Photo Date Stamp
    val dopName: String = "",
    val dopDate: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
    val dopDividerLine: Boolean = true,

    // Signature Clean-up
    val sigThreshold: Float = 135f,
    val sigTransparentPng: Boolean = false,

    // Compress Image (KB)
    val compressTargetKbText: String = "50",

    // Exact Pixel Resize
    val resizeWidthText: String = "800",
    val resizeHeightText: String = "800",
    val resizeLockAspect: Boolean = true,

    // Smart Crop
    val cropRatio: AspectRatioOption = AspectRatioOption.SQUARE,

    // Rotate & Flip
    val imageRotation: RotationOption = RotationOption.CW_90,

    // Photo Enhancer
    val enhanceBrightness: Float = 1.10f,
    val enhanceContrast: Float = 1.15f,
    val enhanceSaturation: Float = 1.10f,

    // Document Scanner
    val docScanMode: DocScanMode = DocScanMode.CRISP_BW,
    val docScanContrast: Float = 1.45f,

    // Watermark Studio
    val watermarkText: String = "FOR VERIFICATION ONLY",
    val watermarkOpacity: Float = 38f,
    val watermarkPlacement: WatermarkPlacement = WatermarkPlacement.DIAGONAL_TILE,
    val watermarkColor: WatermarkColorOption = WatermarkColorOption.SPRUCE_INK,

    // Format Converter
    val targetFormat: ImageFormatOption = ImageFormatOption.JPG,

    // DPI Modifier
    val targetDpi: DpiOption = DpiOption.DPI_300,

    // PDF Tools
    val pdfCompressionLevel: PdfCompressionLevel = PdfCompressionLevel.BALANCED,
    val pdfSplitStartText: String = "1",
    val pdfSplitEndText: String = "1",
    val pdfPageSize: PdfPageSizeOption = PdfPageSizeOption.A4,
    val pdfWithMargins: Boolean = true,
    val pdfToImgPageText: String = "1",
    val pdfToImgDpi: PdfToImageDpi = PdfToImageDpi.SHARP,
    val pdfToImgFormat: ImageFormatOption = ImageFormatOption.JPG,
    val pdfRotation: PdfRotationOption = PdfRotationOption.CW_90,
    val pdfRemovePageText: String = "1"
)

class ToolkitViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = ToolkitPreferences(application)
    private val backgroundRemover = BackgroundRemover()
    private val imageProcessor = ImageProcessor(application, backgroundRemover)
    private val pdfProcessor = PdfProcessor(application, imageProcessor)

    val isDarkMode: StateFlow<Boolean> = preferences.isDarkMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = false
    )

    val favoriteToolIds: StateFlow<Set<String>> = preferences.favoriteToolIds.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptySet()
    )

    val recentToolIds: StateFlow<List<String>> = preferences.recentToolIds.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _selectedCategory = MutableStateFlow(ToolCategory.IDENTITY)
    val selectedCategory: StateFlow<ToolCategory> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _formState = MutableStateFlow(WorkspaceFormState())
    val formState: StateFlow<WorkspaceFormState> = _formState.asStateFlow()

    private val _processingState = MutableStateFlow<ProcessingState>(ProcessingState.Idle)
    val processingState: StateFlow<ProcessingState> = _processingState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    fun toggleTheme() {
        viewModelScope.launch {
            preferences.setDarkMode(!isDarkMode.value)
        }
    }

    fun toggleFavorite(toolId: ToolId) {
        viewModelScope.launch {
            preferences.toggleFavorite(toolId.name)
        }
    }

    fun selectCategory(category: ToolCategory) {
        _selectedCategory.value = category
        _searchQuery.value = ""
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun openToolWorkspace(toolId: ToolId) {
        _formState.value = WorkspaceFormState()
        _processingState.value = ProcessingState.Idle
        viewModelScope.launch {
            preferences.recordRecentTool(toolId.name)
        }
    }

    fun updateForm(transform: (WorkspaceFormState) -> WorkspaceFormState) {
        _formState.update(transform)
        if (_processingState.value is ProcessingState.Error) {
            _processingState.value = ProcessingState.Idle
        }
    }

    fun setPrimaryImage(uri: Uri) {
        viewModelScope.launch {
            val file = resolvePickedFile(uri)
            val (dims, thumb) = withContext(Dispatchers.IO) {
                imageProcessor.getImageDimensions(uri) to imageProcessor.decodeThumbnailFromUri(uri)
            }
            val hint = dims?.let { "${it.first}×${it.second} px" }
            _formState.update { state ->
                state.copy(
                    primaryFile = file.copy(detailHint = hint, thumbnail = thumb),
                    detectedImageWidth = dims?.first,
                    detectedImageHeight = dims?.second,
                    resizeWidthText = dims?.first?.toString() ?: state.resizeWidthText,
                    resizeHeightText = dims?.second?.toString() ?: state.resizeHeightText
                )
            }
            _processingState.value = ProcessingState.Idle
        }
    }

    fun setSecondaryImage(uri: Uri) {
        viewModelScope.launch {
            val file = resolvePickedFile(uri)
            val (dims, thumb) = withContext(Dispatchers.IO) {
                imageProcessor.getImageDimensions(uri) to imageProcessor.decodeThumbnailFromUri(uri)
            }
            _formState.update {
                it.copy(
                    secondaryFile = file.copy(
                        detailHint = dims?.let { d -> "${d.first}×${d.second} px" },
                        thumbnail = thumb
                    )
                )
            }
            _processingState.value = ProcessingState.Idle
        }
    }

    fun setPrimaryPdf(uri: Uri) {
        viewModelScope.launch {
            val file = resolvePickedFile(uri)
            val pageCount = try {
                pdfProcessor.getPdfPageCount(uri)
            } catch (_: Exception) {
                null
            }
            val hint = pageCount?.let { if (it == 1) "1 page" else "$it pages" }
            _formState.update { state ->
                state.copy(
                    primaryFile = file.copy(detailHint = hint),
                    detectedPdfPages = pageCount,
                    pdfSplitStartText = "1",
                    pdfSplitEndText = (pageCount ?: 1).toString(),
                    pdfToImgPageText = "1",
                    pdfRemovePageText = "1"
                )
            }
            _processingState.value = ProcessingState.Idle
        }
    }

    fun addMultiFiles(uris: List<Uri>, replace: Boolean = false) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val resolved = uris.map { resolvePickedFile(it) }
            _formState.update { state ->
                val list = if (replace) resolved else state.multiFiles + resolved
                state.copy(multiFiles = list)
            }
            _processingState.value = ProcessingState.Idle
        }
    }

    fun moveMultiFile(index: Int, delta: Int) {
        _formState.update { state ->
            val target = index + delta
            if (index !in state.multiFiles.indices || target !in state.multiFiles.indices) {
                return@update state
            }
            val mutable = state.multiFiles.toMutableList()
            val item = mutable.removeAt(index)
            mutable.add(target, item)
            state.copy(multiFiles = mutable)
        }
    }

    fun removeMultiFile(index: Int) {
        _formState.update { state ->
            if (index !in state.multiFiles.indices) return@update state
            val mutable = state.multiFiles.toMutableList()
            mutable.removeAt(index)
            state.copy(multiFiles = mutable)
        }
    }

    fun updateResizeWidth(newText: String) {
        val clean = newText.filter { it.isDigit() }.take(4)
        _formState.update { state ->
            if (state.resizeLockAspect && state.detectedImageWidth != null && state.detectedImageHeight != null) {
                val w = clean.toIntOrNull()
                val computedH = if (w != null && w > 0) {
                    ((w.toFloat() / state.detectedImageWidth) * state.detectedImageHeight).roundToInt().coerceAtLeast(1).toString()
                } else state.resizeHeightText
                state.copy(resizeWidthText = clean, resizeHeightText = computedH)
            } else {
                state.copy(resizeWidthText = clean)
            }
        }
    }

    fun updateResizeHeight(newText: String) {
        val clean = newText.filter { it.isDigit() }.take(4)
        _formState.update { state ->
            if (state.resizeLockAspect && state.detectedImageWidth != null && state.detectedImageHeight != null) {
                val h = clean.toIntOrNull()
                val computedW = if (h != null && h > 0) {
                    ((h.toFloat() / state.detectedImageHeight) * state.detectedImageWidth).roundToInt().coerceAtLeast(1).toString()
                } else state.resizeWidthText
                state.copy(resizeHeightText = clean, resizeWidthText = computedW)
            } else {
                state.copy(resizeHeightText = clean)
            }
        }
    }

    fun runTool(toolId: ToolId) {
        val state = _formState.value
        viewModelScope.launch {
            _processingState.value = ProcessingState.Running(runningStatusFor(toolId))
            try {
                val output: ProcessedOutput = when (toolId) {
                    ToolId.BG_REMOVE -> {
                        val file = state.primaryFile ?: throw IllegalArgumentException("Select a portrait or human photo first.")
                        imageProcessor.processBackgroundRemove(
                            uri = file.uri,
                            backdrop = state.bgBackdrop,
                            sensitivity = state.bgSensitivity,
                            edgeFeather = state.bgEdgeFeather,
                            decontaminateEdges = state.bgDecontaminateEdges
                        )
                    }
                    ToolId.UNIVERSAL_RESIZER -> {
                        val file = state.primaryFile ?: throw IllegalArgumentException("Select an image first.")
                        val maxKb = if (state.govtEnforceMaxKb) state.govtMaxKbText.toIntOrNull() else null
                        imageProcessor.processUniversal(file.uri, state.govtSpec, maxKb)
                    }
                    ToolId.PASSPORT_PHOTO -> {
                        val file = state.primaryFile ?: throw IllegalArgumentException("Select a portrait photo first.")
                        imageProcessor.processPassport(
                            uri = file.uri,
                            layout = state.passportLayout,
                            applyWhiteBackdrop = state.passportWhiteBackdrop
                        )
                    }
                    ToolId.AADHAAR_MERGE -> {
                        val front = state.primaryFile ?: throw IllegalArgumentException("Select the front image of the ID card.")
                        val back = state.secondaryFile ?: throw IllegalArgumentException("Select the back image of the ID card.")
                        imageProcessor.processMergeIdCards(front.uri, back.uri, state.idMergeLayout)
                    }
                    ToolId.DOP_STAMP -> {
                        val file = state.primaryFile ?: throw IllegalArgumentException("Select a photo first.")
                        imageProcessor.processDateStamp(
                            uri = file.uri,
                            applicantName = state.dopName,
                            dateText = state.dopDate,
                            includeDividerLine = state.dopDividerLine
                        )
                    }
                    ToolId.SIGNATURE_CLEAN -> {
                        val file = state.primaryFile ?: throw IllegalArgumentException("Select a signature photo first.")
                        imageProcessor.processSignatureClean(
                            uri = file.uri,
                            threshold = state.sigThreshold.roundToInt(),
                            transparentOutput = state.sigTransparentPng
                        )
                    }
                    ToolId.COMPRESS_KB -> {
                        val file = state.primaryFile ?: throw IllegalArgumentException("Select an image first.")
                        val target = state.compressTargetKbText.toIntOrNull()
                            ?: throw IllegalArgumentException("Enter a valid target size in KB.")
                        imageProcessor.processCompressKb(file.uri, target)
                    }
                    ToolId.RESIZE_EXACT -> {
                        val file = state.primaryFile ?: throw IllegalArgumentException("Select an image first.")
                        val w = state.resizeWidthText.toIntOrNull()
                            ?: throw IllegalArgumentException("Enter a valid width in pixels.")
                        val h = state.resizeHeightText.toIntOrNull()
                            ?: throw IllegalArgumentException("Enter a valid height in pixels.")
                        imageProcessor.processExactResize(file.uri, w, h)
                    }
                    ToolId.CROP_IMAGE -> {
                        val file = state.primaryFile ?: throw IllegalArgumentException("Select an image first.")
                        imageProcessor.processSmartCrop(file.uri, state.cropRatio)
                    }
                    ToolId.ROTATE_IMAGE -> {
                        val file = state.primaryFile ?: throw IllegalArgumentException("Select an image first.")
                        imageProcessor.processRotate(file.uri, state.imageRotation)
                    }
                    ToolId.PHOTO_ENHANCER -> {
                        val file = state.primaryFile ?: throw IllegalArgumentException("Select a photo first.")
                        imageProcessor.processEnhance(
                            uri = file.uri,
                            brightness = state.enhanceBrightness,
                            contrast = state.enhanceContrast,
                            saturation = state.enhanceSaturation
                        )
                    }
                    ToolId.DOC_SCAN -> {
                        val file = state.primaryFile ?: throw IllegalArgumentException("Select a document photo first.")
                        imageProcessor.processDocScan(file.uri, state.docScanMode, state.docScanContrast)
                    }
                    ToolId.WATERMARK_IMAGE -> {
                        val file = state.primaryFile ?: throw IllegalArgumentException("Select an image first.")
                        imageProcessor.processWatermark(
                            uri = file.uri,
                            text = state.watermarkText,
                            opacityPercent = state.watermarkOpacity.roundToInt(),
                            placement = state.watermarkPlacement,
                            colorOption = state.watermarkColor
                        )
                    }
                    ToolId.FORMAT_CONVERT -> {
                        val file = state.primaryFile ?: throw IllegalArgumentException("Select an image first.")
                        imageProcessor.processFormatConvert(file.uri, state.targetFormat)
                    }
                    ToolId.CONVERT_DPI -> {
                        val file = state.primaryFile ?: throw IllegalArgumentException("Select an image first.")
                        imageProcessor.processDpiModify(file.uri, state.targetDpi)
                    }
                    ToolId.PDF_COMPRESS -> {
                        val file = state.primaryFile ?: throw IllegalArgumentException("Select a PDF file first.")
                        pdfProcessor.compressPdf(file.uri, state.pdfCompressionLevel)
                    }
                    ToolId.PDF_MERGE -> {
                        if (state.multiFiles.size < 2) {
                            throw IllegalArgumentException("Select at least 2 PDF files to merge.")
                        }
                        pdfProcessor.mergePdfs(state.multiFiles.map { it.uri })
                    }
                    ToolId.PDF_SPLIT -> {
                        val file = state.primaryFile ?: throw IllegalArgumentException("Select a PDF file first.")
                        val start = state.pdfSplitStartText.toIntOrNull()
                            ?: throw IllegalArgumentException("Enter a valid start page.")
                        val end = state.pdfSplitEndText.toIntOrNull()
                            ?: throw IllegalArgumentException("Enter a valid end page.")
                        pdfProcessor.extractPages(file.uri, start, end)
                    }
                    ToolId.IMG_TO_PDF -> {
                        if (state.multiFiles.isEmpty()) {
                            throw IllegalArgumentException("Select at least one image.")
                        }
                        pdfProcessor.imagesToPdf(
                            uris = state.multiFiles.map { it.uri },
                            pageSize = state.pdfPageSize,
                            withMargins = state.pdfWithMargins
                        )
                    }
                    ToolId.PDF_TO_IMG -> {
                        val file = state.primaryFile ?: throw IllegalArgumentException("Select a PDF file first.")
                        val pageNum = state.pdfToImgPageText.toIntOrNull()
                            ?: throw IllegalArgumentException("Enter a valid page number.")
                        pdfProcessor.pdfPageToImage(
                            uri = file.uri,
                            pageNumber = pageNum,
                            dpi = state.pdfToImgDpi,
                            format = state.pdfToImgFormat
                        )
                    }
                    ToolId.PDF_ROTATE -> {
                        val file = state.primaryFile ?: throw IllegalArgumentException("Select a PDF file first.")
                        pdfProcessor.rotatePdf(file.uri, state.pdfRotation)
                    }
                    ToolId.PDF_REMOVE -> {
                        val file = state.primaryFile ?: throw IllegalArgumentException("Select a PDF file first.")
                        val pageNum = state.pdfRemovePageText.toIntOrNull()
                            ?: throw IllegalArgumentException("Enter a valid page number.")
                        pdfProcessor.removePage(file.uri, pageNum)
                    }
                }
                _processingState.value = ProcessingState.Success(output)
            } catch (e: Exception) {
                _processingState.value = ProcessingState.Error(
                    e.message ?: "Processing failed. Please check your selected file and try again."
                )
            }
        }
    }

    fun saveOutputToUri(destinationUri: Uri) {
        val current = (_processingState.value as? ProcessingState.Success)?.output ?: return
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(destinationUri)?.use { out ->
                        FileInputStream(current.file).use { input ->
                            input.copyTo(out)
                        }
                    } ?: throw IllegalStateException("Could not open save destination.")
                }
                _snackbarMessage.value = "Saved ${current.fileName}"
            } catch (e: Exception) {
                _snackbarMessage.value = "Save failed: ${e.message ?: "Unknown error"}"
            }
        }
    }

    fun createShareIntent(): Intent? {
        val current = (_processingState.value as? ProcessingState.Success)?.output ?: return null
        val app = getApplication<Application>()
        val contentUri = FileProvider.getUriForFile(
            app,
            "${app.packageName}.fileprovider",
            current.file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = current.mimeType
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_SUBJECT, current.fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private suspend fun resolvePickedFile(uri: Uri): PickedFile = withContext(Dispatchers.IO) {
        var name = "Selected file"
        var size: Long? = null
        try {
            getApplication<Application>().contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        name = cursor.getString(nameIdx)
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        size = cursor.getLong(sizeIdx)
                    }
                }
            }
        } catch (_: Exception) {
            name = uri.lastPathSegment ?: "Selected file"
        }
        // Copy the pick into app-private storage right away. Gallery / picker
        // grants are temporary and can be revoked before the user taps "run",
        // which surfaced as "Unable to open selected image."
        val local = copyToLocalCache(uri, name)
        PickedFile(uri = local ?: uri, displayName = name, sizeBytes = size ?: local?.path?.let { File(it).length() })
    }

    private fun copyToLocalCache(uri: Uri, displayName: String): Uri? {
        return try {
            val app = getApplication<Application>()
            val dir = File(app.cacheDir, "inputs").apply { mkdirs() }
            val safe = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_").takeLast(80)
            val dest = File(dir, "${System.nanoTime()}_$safe")
            val copied = app.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { out -> input.copyTo(out) }
                true
            } ?: false
            if (copied && dest.length() > 0L) Uri.fromFile(dest) else {
                dest.delete()
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun clearLocalInputs() {
        try {
            File(getApplication<Application>().cacheDir, "inputs").deleteRecursively()
        } catch (_: Exception) {
        }
    }


    private fun runningStatusFor(toolId: ToolId): String = when (toolId) {
        ToolId.BG_REMOVE -> "Isolating subject on device…"
        ToolId.PASSPORT_PHOTO -> "Composing passport layout…"
        ToolId.COMPRESS_KB -> "Optimizing image size…"
        ToolId.PDF_COMPRESS -> "Compressing PDF pages…"
        ToolId.PDF_MERGE -> "Merging PDF documents…"
        ToolId.IMG_TO_PDF -> "Assembling PDF pages…"
        ToolId.PDF_TO_IMG -> "Rendering high-DPI page…"
        ToolId.DOC_SCAN -> "Enhancing document contrast…"
        else -> "Processing locally…"
    }

    init {
        clearLocalInputs()
    }

    override fun onCleared() {
        super.onCleared()
        backgroundRemover.close()
        clearLocalInputs()
    }
}

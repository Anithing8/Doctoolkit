package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.BrandingWatermark
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class ToolCategory(
    val id: String,
    val shortLabel: String,
    val heading: String,
    val subtitle: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
) {
    IDENTITY(
        id = "identity",
        shortLabel = "Portraits",
        heading = "Portraits & Identity",
        subtitle = "Human background cutouts, passport sheets & official IDs",
        activeIcon = Icons.Rounded.Badge,
        inactiveIcon = Icons.Outlined.Badge
    ),
    IMAGES(
        id = "images",
        shortLabel = "Images",
        heading = "Image Studio",
        subtitle = "Compress, resize, scan, watermark & convert",
        activeIcon = Icons.Rounded.Image,
        inactiveIcon = Icons.Outlined.Collections
    ),
    PDFS(
        id = "pdfs",
        shortLabel = "PDFs",
        heading = "PDF Workbench",
        subtitle = "Compress, merge, extract, rotate & render pages",
        activeIcon = Icons.Rounded.PictureAsPdf,
        inactiveIcon = Icons.Outlined.PictureAsPdf
    )
}

enum class ToolId {
    BG_REMOVE,
    UNIVERSAL_RESIZER,
    PASSPORT_PHOTO,
    AADHAAR_MERGE,
    DOP_STAMP,
    SIGNATURE_CLEAN,
    COMPRESS_KB,
    RESIZE_EXACT,
    CROP_IMAGE,
    ROTATE_IMAGE,
    PHOTO_ENHANCER,
    DOC_SCAN,
    WATERMARK_IMAGE,
    FORMAT_CONVERT,
    CONVERT_DPI,
    PDF_COMPRESS,
    PDF_MERGE,
    PDF_SPLIT,
    IMG_TO_PDF,
    PDF_TO_IMG,
    PDF_ROTATE,
    PDF_REMOVE
}

data class DocTool(
    val id: ToolId,
    val category: ToolCategory,
    val name: String,
    val description: String,
    val badge: String,
    val icon: ImageVector
)

enum class BgBackdropOption(
    val label: String,
    val shortLabel: String,
    val colorInt: Int?,
    val swatchColor: Color?,
    val isBlur: Boolean = false
) {
    TRANSPARENT("Transparent PNG", "Transparent", null, null),
    WHITE("Studio White", "White", android.graphics.Color.WHITE, Color(0xFFFFFFFF)),
    EXECUTIVE_SLATE("Executive Slate", "Slate", android.graphics.Color.parseColor("#243042"), Color(0xFF243042)),
    VISA_BLUE("Passport Blue", "Sky Blue", android.graphics.Color.parseColor("#DCEBF7"), Color(0xFFDCEBF7)),
    WARM_STONE("Warm Stone", "Stone", android.graphics.Color.parseColor("#EFECE6"), Color(0xFFEFECE6)),
    PORTRAIT_BLUR("Soft Background Blur", "Soft Blur", null, null, isBlur = true)
}

enum class GovtDocumentSpec(val key: String, val label: String, val widthPx: Int, val heightPx: Int) {
    PAN_PHOTO("pan_photo", "PAN Card Photo (213×213 px)", 213, 213),
    PAN_SIG("pan_sig", "PAN Card Signature (400×200 px)", 400, 200),
    AADHAAR_PHOTO("aadhaar_photo", "Aadhaar Update Photo (200×230 px)", 200, 230),
    DL_PHOTO("dl_photo", "Driving Licence Photo (420×525 px)", 420, 525),
    DL_SIG("dl_sig", "Driving Licence Signature (256×64 px)", 256, 64),
    VOTER_PHOTO("voter_photo", "Voter ID Photo (240×320 px)", 240, 320),
    VOTER_SIG("voter_sig", "Voter ID Signature (300×100 px)", 300, 100),
    EXAM_PHOTO("exam_photo", "Govt Exam / SSC Photo (350×450 px)", 350, 450),
    EXAM_SIG("exam_sig", "Govt Exam / SSC Signature (300×120 px)", 300, 120),
    US_PASSPORT("us_passport", "US Passport / Visa (600×600 px)", 600, 600),
    UK_EU_PASSPORT("uk_eu_passport", "UK / Schengen Visa (413×531 px)", 413, 531)
}

enum class PassportSheetLayout(val label: String, val subtitle: String) {
    SINGLE("Single Portrait", "35×45mm (413×531 px)"),
    SHEET_4("4-Copy Sheet", "2×2 grid on 4×6\" paper"),
    SHEET_6("6-Copy Sheet", "2×3 grid on 4×6\" paper"),
    SHEET_8("8-Copy Sheet", "2×4 grid on 4×6\" paper")
}

enum class IdMergeLayout(val label: String) {
    VERTICAL("Vertical Stack"),
    HORIZONTAL("Side by Side")
}

enum class AspectRatioOption(val label: String, val rw: Int, val rh: Int) {
    SQUARE("1:1 Square", 1, 1),
    PORTRAIT("3:4 Portrait", 3, 4),
    LANDSCAPE("4:3 Landscape", 4, 3),
    PASSPORT_RATIO("35:45 Passport", 35, 45),
    WIDE("16:9 Wide", 16, 9)
}

enum class RotationOption(val label: String, val degrees: Int, val flipH: Boolean = false, val flipV: Boolean = false) {
    CW_90("90° Clockwise", 90),
    FLIP_180("180° Turn", 180),
    CCW_270("270° Counter-clockwise", 270),
    MIRROR_H("Flip Horizontal", 0, flipH = true),
    MIRROR_V("Flip Vertical", 0, flipV = true)
}

enum class PdfRotationOption(val label: String, val degrees: Int) {
    CW_90("90° Clockwise", 90),
    FLIP_180("180° Upside Down", 180),
    CCW_270("270° Counter-clockwise", 270)
}

enum class ImageFormatOption(val label: String, val extension: String, val mimeType: String) {
    JPG("JPG", "jpg", "image/jpeg"),
    PNG("PNG", "png", "image/png"),
    WEBP("WebP", "webp", "image/webp")
}

enum class DpiOption(val label: String, val dpi: Int) {
    DPI_200("200 DPI", 200),
    DPI_300("300 DPI", 300),
    DPI_600("600 DPI", 600)
}

enum class DocScanMode(val label: String, val subtitle: String) {
    CRISP_BW("Crisp B&W Scan", "Pure white paper with sharp dark ink"),
    GRAYSCALE("Clean Grayscale", "Balanced tonal grays for receipts & forms"),
    COLOR_DOC("Vivid Document", "Enhances legibility while preserving color stamps")
}

enum class WatermarkPlacement(val label: String) {
    DIAGONAL_TILE("Diagonal Pattern"),
    CENTER("Centered Stamp"),
    BOTTOM_RIGHT("Bottom Right")
}

enum class WatermarkColorOption(val label: String, val colorInt: Int) {
    CLARET_INK("Deep Claret", android.graphics.Color.parseColor("#7A1F3D")),
    CHARCOAL("Charcoal", android.graphics.Color.parseColor("#1C1819")),
    WHITE("Pure White", android.graphics.Color.WHITE),
    CRIMSON("Stamp Red", android.graphics.Color.parseColor("#B42318"))
}

enum class PdfCompressionLevel(
    val key: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val scale: Float,
    val jpegQuality: Int
) {
    MAX(
        key = "max",
        title = "Maximum Compression",
        subtitle = "Smallest file size for strict upload limits",
        badge = "~70%",
        scale = 1.0f,
        jpegQuality = 40
    ),
    BALANCED(
        key = "bal",
        title = "Balanced",
        subtitle = "Clear text and photos with major savings",
        badge = "~50%",
        scale = 1.5f,
        jpegQuality = 60
    ),
    HIGH_QUALITY(
        key = "hq",
        title = "High Quality",
        subtitle = "Crisp print fidelity, moderate reduction",
        badge = "~30%",
        scale = 2.0f,
        jpegQuality = 80
    )
}

enum class PdfPageSizeOption(val label: String, val widthPt: Float, val heightPt: Float) {
    A4("A4 Standard", 595.28f, 841.89f),
    LETTER("US Letter", 612f, 792f),
    FIT_IMAGE("Match Image Size", 0f, 0f)
}

enum class PdfToImageDpi(val label: String, val scale: Float) {
    STANDARD("Standard (150 DPI)", 2.0f),
    SHARP("Sharp (220 DPI)", 3.0f),
    PRINT("Print (300 DPI)", 4.0f)
}

object ToolCatalog {
    val allTools: List<DocTool> = listOf(
        // Portraits & Identity (6)
        DocTool(
            id = ToolId.BG_REMOVE,
            category = ToolCategory.IDENTITY,
            name = "Portrait Background Remover",
            description = "Isolate people cleanly with hair edge smoothing & studio backdrops",
            badge = "HUMAN CUTOUT",
            icon = Icons.Outlined.PersonOutline
        ),
        DocTool(
            id = ToolId.UNIVERSAL_RESIZER,
            category = ToolCategory.IDENTITY,
            name = "Govt Photo & Sig Resizer",
            description = "Preset sizes & KB limits for PAN, Aadhaar, DL, Voter & Exams",
            badge = "11 PRESETS",
            icon = Icons.Outlined.Badge
        ),
        DocTool(
            id = ToolId.PASSPORT_PHOTO,
            category = ToolCategory.IDENTITY,
            name = "Passport Photo Maker",
            description = "35×45mm portraits, studio white backdrop & printable sheets",
            badge = "35×45MM",
            icon = Icons.Outlined.CameraAlt
        ),
        DocTool(
            id = ToolId.AADHAAR_MERGE,
            category = ToolCategory.IDENTITY,
            name = "Merge ID Cards",
            description = "Combine front & back of any ID card into one clean sheet",
            badge = "2-SIDED",
            icon = Icons.Outlined.CreditCard
        ),
        DocTool(
            id = ToolId.DOP_STAMP,
            category = ToolCategory.IDENTITY,
            name = "Photo Date Stamp",
            description = "Add applicant name & date of photograph banner to portraits",
            badge = "DOP",
            icon = Icons.Outlined.EventNote
        ),
        DocTool(
            id = ToolId.SIGNATURE_CLEAN,
            category = ToolCategory.IDENTITY,
            name = "Signature Clean-up",
            description = "Turn paper signatures into pure black ink or transparent PNG",
            badge = "B&W / PNG",
            icon = Icons.Outlined.Draw
        ),

        // Image Studio (9)
        DocTool(
            id = ToolId.COMPRESS_KB,
            category = ToolCategory.IMAGES,
            name = "Compress Image (KB)",
            description = "Shrink image file size strictly below a target KB limit",
            badge = "TARGET KB",
            icon = Icons.Outlined.Compress
        ),
        DocTool(
            id = ToolId.RESIZE_EXACT,
            category = ToolCategory.IMAGES,
            name = "Exact Pixel Resize",
            description = "Resize to exact pixel dimensions with optional aspect lock",
            badge = "PX",
            icon = Icons.Outlined.AspectRatio
        ),
        DocTool(
            id = ToolId.CROP_IMAGE,
            category = ToolCategory.IMAGES,
            name = "Smart Crop",
            description = "Center-crop to square, portrait, passport, or widescreen ratios",
            badge = "RATIO",
            icon = Icons.Outlined.Crop
        ),
        DocTool(
            id = ToolId.ROTATE_IMAGE,
            category = ToolCategory.IMAGES,
            name = "Rotate & Flip",
            description = "Rotate 90°, 180°, 270° or mirror horizontally and vertically",
            badge = "ORIENT",
            icon = Icons.Outlined.RotateRight
        ),
        DocTool(
            id = ToolId.PHOTO_ENHANCER,
            category = ToolCategory.IMAGES,
            name = "Photo Enhancer",
            description = "Fine-tune brightness, contrast, and color clarity",
            badge = "TONE",
            icon = Icons.Outlined.AutoFixHigh
        ),
        DocTool(
            id = ToolId.DOC_SCAN,
            category = ToolCategory.IMAGES,
            name = "Document Scanner",
            description = "Clean up photos of receipts, forms, and notes into crisp scans",
            badge = "SCAN",
            icon = Icons.Outlined.DocumentScanner
        ),
        DocTool(
            id = ToolId.WATERMARK_IMAGE,
            category = ToolCategory.IMAGES,
            name = "Watermark Studio",
            description = "Stamp custom verification or copyright text across documents",
            badge = "STAMP",
            icon = Icons.Outlined.BrandingWatermark
        ),
        DocTool(
            id = ToolId.FORMAT_CONVERT,
            category = ToolCategory.IMAGES,
            name = "Format Converter",
            description = "Convert images cleanly between JPG, PNG, and WebP",
            badge = "JPG / PNG",
            icon = Icons.Outlined.SwapHoriz
        ),
        DocTool(
            id = ToolId.CONVERT_DPI,
            category = ToolCategory.IMAGES,
            name = "DPI Modifier",
            description = "Write 200, 300, or 600 DPI print metadata into JPEGs",
            badge = "DPI",
            icon = Icons.Outlined.HighQuality
        ),

        // PDF Workbench (7)
        DocTool(
            id = ToolId.PDF_COMPRESS,
            category = ToolCategory.PDFS,
            name = "Compress PDF",
            description = "Optimize embedded pages to drastically shrink PDF size",
            badge = "SHRINK",
            icon = Icons.Outlined.FolderZip
        ),
        DocTool(
            id = ToolId.PDF_MERGE,
            category = ToolCategory.PDFS,
            name = "Merge PDFs",
            description = "Combine and reorder multiple PDF files into one document",
            badge = "COMBINE",
            icon = Icons.Outlined.LibraryBooks
        ),
        DocTool(
            id = ToolId.PDF_SPLIT,
            category = ToolCategory.PDFS,
            name = "Extract Pages",
            description = "Pull a specific page range out into a new PDF",
            badge = "RANGE",
            icon = Icons.Outlined.ContentCut
        ),
        DocTool(
            id = ToolId.IMG_TO_PDF,
            category = ToolCategory.PDFS,
            name = "Images to PDF",
            description = "Assemble photos into A4, Letter, or full-bleed PDF pages",
            badge = "A4 / PDF",
            icon = Icons.Outlined.Collections
        ),
        DocTool(
            id = ToolId.PDF_TO_IMG,
            category = ToolCategory.PDFS,
            name = "PDF to Image",
            description = "Render any PDF page to a sharp high-DPI JPG or PNG",
            badge = "EXPORT",
            icon = Icons.Outlined.Image
        ),
        DocTool(
            id = ToolId.PDF_ROTATE,
            category = ToolCategory.PDFS,
            name = "Rotate Document",
            description = "Rotate all PDF pages by 90°, 180°, or 270°",
            badge = "ROTATE",
            icon = Icons.Outlined.RotateRight
        ),
        DocTool(
            id = ToolId.PDF_REMOVE,
            category = ToolCategory.PDFS,
            name = "Remove Page",
            description = "Delete an unwanted page from your PDF cleanly",
            badge = "DELETE",
            icon = Icons.Outlined.DeleteOutline
        )
    )

    fun toolsForCategory(category: ToolCategory): List<DocTool> =
        allTools.filter { it.category == category }

    fun findById(id: ToolId): DocTool =
        allTools.first { it.id == id }

    fun findByName(name: String): DocTool? =
        ToolId.entries.firstOrNull { it.name == name }?.let { findById(it) }
}

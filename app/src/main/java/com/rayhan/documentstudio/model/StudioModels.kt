package com.rayhan.documentstudio.model

import android.graphics.Bitmap
import android.graphics.PointF
import android.graphics.PorterDuff

enum class AppLanguage(val code: String, val displayName: String) {
    BENGALI("bn", "বাংলা"),
    ENGLISH("en", "English")
}

enum class CameraLensType(val labelEn: String, val labelBn: String) {
    MAIN("Main", "মেইন"),
    ULTRA_WIDE("Ultra-Wide", "আল্ট্রা-ওয়াইড"),
    TELEPHOTO("Telephoto", "টেলিফটো"),
    MACRO("Macro", "ম্যাক্রো"),
    FRONT("Front", "ফ্রন্ট")
}

data class ScannedPage(
    val id: String,
    val originalPath: String,
    val processedPath: String,
    val corners: List<PointF> = listOf(
        PointF(0f, 0f),
        PointF(1f, 0f),
        PointF(1f, 1f),
        PointF(0f, 1f)
    ),
    val rotationDegrees: Int = 0,
    val filter: DocumentFilter = DocumentFilter.ORIGINAL,
    val adjustments: AdjustmentParams = AdjustmentParams()
)

enum class DocumentFilter(val labelEn: String, val labelBn: String) {
    ORIGINAL("Original", "মূল ছবি"),
    AUTO_ENHANCE("Auto Enhance", "অটো এনহ্যান্স"),
    COLOR("Color", "কালার"),
    GRAYSCALE("Grayscale", "গ্রেস্কেল"),
    BLACK_AND_WHITE("Black & White", "সাদা-কালো"),
    DOCUMENT_CLEAN("Document Clean", "ডকুমেন্ট ক্লিন"),
    NATURAL("Natural", "ন্যাচারাল"),
    HIGH_CONTRAST("High Contrast", "হাই কন্ট্রাস্ট")
}

enum class MagicFilter(val labelEn: String, val labelBn: String) {
    NONE("None", "সাধারণ"),
    MAGIC_COLOR("Magic Color", "ম্যাজিক কালার"),
    AUTO_ENHANCE("Auto Enhance", "অটো এনহ্যান্স"),
    NATURAL("Natural", "ন্যাচারাল"),
    PORTRAIT("Portrait", "পোর্ট্রেট"),
    CINEMATIC("Cinematic", "সিনেমাটিক"),
    VINTAGE("Vintage", "ভিন্টেজ"),
    WARM("Warm", "ওয়ার্ম"),
    COOL("Cool", "কুল"),
    MATTE("Matte", "ম্যাট"),
    HDR_STYLE("HDR Style", "HDR স্টাইল"),
    BLACK_AND_WHITE("Black & White", "সাদা-কালো"),
    GRAYSCALE("Grayscale", "গ্রেস্কেল"),
    DOCUMENT_ENHANCE("Document Enhance", "ডকুমেন্ট এনহ্যান্স"),
    SKIN_TONE("Skin Tone", "স্কিন টোন")
}

data class AdjustmentParams(
    val brightness: Float = 0f,      // -100..100
    val contrast: Float = 1f,        // 0.2..2.5
    val exposure: Float = 0f,        // -2..2 EV
    val highlights: Float = 0f,      // -100..100
    val shadows: Float = 0f,         // -100..100
    val saturation: Float = 1f,      // 0..2
    val vibrance: Float = 0f,        // -100..100
    val sharpness: Float = 0f,       // 0..100
    val temperature: Float = 0f,     // -100..100
    val tint: Float = 0f,            // -100..100
    val noiseReduction: Float = 0f,  // 0..100
    val shadowRemoval: Float = 0f,   // 0..100
    val textClarity: Float = 0f,     // 0..100
    val filterIntensity: Float = 1f, // 0..1
    val redBalance: Float = 0f,      // -100..100
    val greenBalance: Float = 0f,    // -100..100
    val blueBalance: Float = 0f,     // -100..100
    val hueShift: Float = 0f,        // -180..180
    val levelsBlack: Int = 0,        // 0..255
    val levelsMid: Float = 1.0f,     // 0.2..3.0 gamma
    val levelsWhite: Int = 255       // 0..255
)

data class FilterPreset(
    val id: String,
    val name: String,
    val magicFilter: MagicFilter,
    val adjustments: AdjustmentParams
)

enum class EditorTool(val labelEn: String, val labelBn: String) {
    MOVE("Move", "মুভ"),
    RECT_MARQUEE("Rect Marquee", "আয়তাকার সিলেক্ট"),
    ELLIPSE_MARQUEE("Ellipse Marquee", "বৃত্তাকার সিলেক্ট"),
    LASSO("Lasso", "ল্যাসো"),
    POLY_LASSO("Poly Lasso", "পলিগন ল্যাসো"),
    MAGNETIC_LASSO("Magnetic Lasso", "ম্যাগনেটিক ল্যাসো"),
    QUICK_SELECT("Quick Select", "কুইক সিলেক্ট"),
    MAGIC_WAND("Magic Wand", "ম্যাজিক ওয়ান্ড"),
    CROP("Crop", "ক্রপ"),
    ROTATE("Rotate", "রোটেট"),
    TRANSFORM("Transform", "ট্রান্সফর্ম"),
    BRUSH("Brush", "ব্রাশ"),
    PENCIL("Pencil", "পেন্সিল"),
    ERASER("Eraser", "ইরেজার"),
    GRADIENT("Gradient", "গ্রেডিয়েন্ট"),
    PAINT_BUCKET("Paint Bucket", "পেইন্ট বাকেট"),
    EYEDROPPER("Eyedropper", "আইড্রপার"),
    CLONE_STAMP("Clone Stamp", "ক্লোন স্ট্যাম্প"),
    HEALING("Healing", "হিলিং"),
    BLUR("Blur", "ব্লার"),
    SHARPEN("Sharpen", "শার্পেন"),
    SMUDGE("Smudge", "স্মাজ"),
    TEXT("Text", "টেক্সট"),
    SHAPE("Shape", "শেপ"),
    PEN("Pen", "পেন"),
    SIGNATURE("Signature", "স্বাক্ষর")
}

enum class LayerBlendMode(val label: String, val porterDuff: PorterDuff.Mode) {
    NORMAL("Normal", PorterDuff.Mode.SRC_OVER),
    MULTIPLY("Multiply", PorterDuff.Mode.MULTIPLY),
    SCREEN("Screen", PorterDuff.Mode.SCREEN),
    OVERLAY("Overlay", PorterDuff.Mode.OVERLAY),
    DARKEN("Darken", PorterDuff.Mode.DARKEN),
    LIGHTEN("Lighten", PorterDuff.Mode.LIGHTEN),
    ADD("Add", PorterDuff.Mode.ADD)
}

data class EditorLayer(
    val id: String,
    val name: String,
    val bitmap: Bitmap,
    val visible: Boolean = true,
    val opacity: Float = 1f,
    val blendMode: LayerBlendMode = LayerBlendMode.NORMAL,
    val maskBitmap: Bitmap? = null,
    val groupName: String? = null,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val scale: Float = 1f,
    val rotation: Float = 0f
)

enum class PaperUnit(val label: String) {
    MM("mm"), CM("cm"), INCH("in")
}

enum class PaperPreset(
    val label: String,
    val widthMm: Float,
    val heightMm: Float
) {
    A3("A3", 297f, 420f),
    A4("A4", 210f, 297f),
    A5("A5", 148f, 210f),
    LETTER("Letter", 215.9f, 279.4f),
    LEGAL("Legal", 215.9f, 355.6f),
    CUSTOM("Custom", 210f, 297f)
}

data class PaperLayoutConfig(
    val preset: PaperPreset = PaperPreset.A4,
    val customWidthMm: Float = 210f,
    val customHeightMm: Float = 297f,
    val landscape: Boolean = false,
    val dpi: Int = 300, // 150, 200, 300
    val marginMm: Float = 10f,
    val paddingMm: Float = 4f,
    val fitModeFill: Boolean = false,
    val multiPhotoColumns: Int = 1,
    val multiPhotoRows: Int = 1,
    val showCuttingLines: Boolean = false
)

enum class PassportPreset(
    val labelEn: String,
    val labelBn: String,
    val widthMm: Float,
    val heightMm: Float
) {
    ONE_BY_ONE("1×1 Inch", "১×১ ইঞ্চি", 25.4f, 25.4f),
    TWO_BY_TWO("2×2 Inch", "২×২ ইঞ্চি", 50.8f, 50.8f),
    STANDARD_35_45("35×45 mm", "৩৫×৪৫ মিমি", 35f, 45f),
    CUSTOM("Custom Size", "কাস্টম সাইজ", 35f, 45f)
}

data class ProjectRecord(
    val id: String,
    val name: String,
    val type: String, // "SCAN", "EDITOR", "PASSPORT", "PDF"
    val previewPath: String,
    val originalPath: String,
    val updatedAtMillis: Long
)

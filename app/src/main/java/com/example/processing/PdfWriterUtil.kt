package com.example.processing

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.Locale

data class PdfJpegPage(
    val jpegBytes: ByteArray,
    val imagePixelWidth: Int,
    val imagePixelHeight: Int,
    val pageWidthPt: Float,
    val pageHeightPt: Float,
    val drawX: Float = 0f,
    val drawY: Float = 0f,
    val drawWidthPt: Float = pageWidthPt,
    val drawHeightPt: Float = pageHeightPt
)

/**
 * Pure-Kotlin standards-compliant PDF 1.4 writer embedding JPEG streams directly via /DCTDecode.
 * Keeps compressed PDFs and image-to-PDF documents genuinely compact without bitmap re-inflation.
 */
object PdfWriterUtil {

    fun writeJpegPagesToFile(pages: List<PdfJpegPage>, outputFile: File) {
        require(pages.isNotEmpty()) { "PDF must contain at least one page." }

        val buffer = ByteArrayOutputStream()
        fun writeAscii(text: String) {
            buffer.write(text.toByteArray(StandardCharsets.US_ASCII))
        }

        // PDF 1.4 header + binary hint comment
        writeAscii("%PDF-1.4\n")
        buffer.write(byteArrayOf('%'.code.toByte(), 0xE2.toByte(), 0xE3.toByte(), 0xCF.toByte(), 0xD3.toByte(), '\n'.code.toByte()))

        val totalObjects = 2 + pages.size * 3
        val offsets = LongArray(totalObjects + 1)

        // Object 1: Catalog
        offsets[1] = buffer.size().toLong()
        writeAscii("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")

        // Object 2: Pages dictionary
        val kids = (pages.indices).joinToString(" ") { idx -> "${3 + idx * 3} 0 R" }
        offsets[2] = buffer.size().toLong()
        writeAscii("2 0 obj\n<< /Type /Pages /Kids [ $kids ] /Count ${pages.size} >>\nendobj\n")

        pages.forEachIndexed { index, page ->
            val pageObjId = 3 + index * 3
            val imgObjId = pageObjId + 1
            val contentObjId = pageObjId + 2

            val pw = formatNumber(page.pageWidthPt)
            val ph = formatNumber(page.pageHeightPt)
            val dx = formatNumber(page.drawX)
            val dy = formatNumber(page.drawY)
            val dw = formatNumber(page.drawWidthPt)
            val dh = formatNumber(page.drawHeightPt)

            // Page object
            offsets[pageObjId] = buffer.size().toLong()
            writeAscii(
                "$pageObjId 0 obj\n" +
                    "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $pw $ph] " +
                    "/Resources << /XObject << /Im0 $imgObjId 0 R >> >> " +
                    "/Contents $contentObjId 0 R >>\n" +
                    "endobj\n"
            )

            // Image XObject with raw /DCTDecode JPEG stream
            offsets[imgObjId] = buffer.size().toLong()
            writeAscii(
                "$imgObjId 0 obj\n" +
                    "<< /Type /XObject /Subtype /Image " +
                    "/Width ${page.imagePixelWidth} /Height ${page.imagePixelHeight} " +
                    "/ColorSpace /DeviceRGB /BitsPerComponent 8 " +
                    "/Filter /DCTDecode /Length ${page.jpegBytes.size} >>\n" +
                    "stream\n"
            )
            buffer.write(page.jpegBytes)
            writeAscii("\nendstream\nendobj\n")

            // Page content stream drawing the image at exact coordinates
            val streamContent = "q\n$dw 0 0 $dh $dx $dy cm\n/Im0 Do\nQ\n"
            val streamBytes = streamContent.toByteArray(StandardCharsets.US_ASCII)
            offsets[contentObjId] = buffer.size().toLong()
            writeAscii(
                "$contentObjId 0 obj\n" +
                    "<< /Length ${streamBytes.size} >>\n" +
                    "stream\n"
            )
            buffer.write(streamBytes)
            writeAscii("endstream\nendobj\n")
        }

        // Cross-reference table
        val xrefOffset = buffer.size().toLong()
        writeAscii("xref\n0 ${totalObjects + 1}\n")
        writeAscii("0000000000 65535 f \n")
        for (objId in 1..totalObjects) {
            writeAscii(String.format(Locale.US, "%010d 00000 n \n", offsets[objId]))
        }

        // Trailer
        writeAscii(
            "trailer\n<< /Size ${totalObjects + 1} /Root 1 0 R >>\n" +
                "startxref\n$xrefOffset\n%%EOF\n"
        )

        FileOutputStream(outputFile).use { it.write(buffer.toByteArray()) }
    }

    private fun formatNumber(value: Float): String =
        String.format(Locale.US, "%.2f", value)
}

package server

import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.text.PDFTextStripper
import java.io.File

/** Извлекает текст из PDF и кэширует результат рядом с файлом (materials/.cache/{id}.txt). */
object TextExtractor {

    fun extractText(pdf: File, cacheFile: File): String? {
        val cached = readIfFresh(pdf, cacheFile)
        if (cached != null) return cached

        return try {
            val text = PDDocument.load(pdf).use { doc ->
                PDFTextStripper().getText(doc)
            }
            cacheFile.parentFile?.mkdirs()
            cacheFile.writeText(text, Charsets.UTF_8)
            text
        } catch (e: Exception) {
            // повреждённый PDF или не-текстовый (скан) документ — просто не даём контекст ИИ
            System.err.println("[server] Не удалось извлечь текст из ${pdf.name}: ${e.message}")
            null
        }
    }

    private fun readIfFresh(pdf: File, cacheFile: File): String? {
        if (!cacheFile.exists()) return null
        if (cacheFile.lastModified() < pdf.lastModified()) return null
        return try {
            cacheFile.readText(Charsets.UTF_8)
        } catch (e: Exception) {
            null
        }
    }
}

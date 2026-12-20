package server

import com.google.gson.Gson
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.awt.image.BufferedImage
import java.io.File
import java.net.InetSocketAddress
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/**
 * Мини-сервер методических указаний (без внешних веб-фреймворков, только JDK + PDFBox + ZXing).
 *
 * Запуск:  ./gradlew :server:run
 * Папка с методичками (PDF):  server/materials/ (файлы .pdf)
 *
 * Эндпоинты:
 *   GET /               — рабочая страница: список PDF, тексты для ИИ, генератор QR
 *   GET /api/catalog    — каталог лабораторных (id, название, версии файлов)
 *   GET /files/{id}     — PDF-файл методички
 *   GET /files/{id}/text— текст методички (контекст для ИИ)
 *   GET /qr.png?url=... — QR-код для прямой ссылки на PDF в хранилище
 *   GET /qr/{id}.png    — QR-код со ссылкой qrtpu://lab/{id} (отладочный)
 *
 * Роль инструмента: готовит файлы для загрузки в университетское хранилище
 * (PDF + .txt с текстом) и генерирует QR-коды для печати. Приложение качает
 * методички напрямую по HTTPS, сервер при работе не нужен.
 */

data class Lab(
    val id: String,
    val title: String,
    val fileName: String,
    val version: String,
    val size: Long,
    val hasText: Boolean,
    val textVersion: String?
)

private val gson = Gson()
private lateinit var materialsDir: File
private val versionCache = ConcurrentHashMap<String, Pair<Long, String>>() // fileName → (lastModified+size, version)

fun main(args: Array<String>) {
    val port = args.getOrNull(0)?.toIntOrNull() ?: 8080
    materialsDir = File(args.getOrNull(1) ?: "materials").absoluteFile
    if (!materialsDir.isDirectory) {
        materialsDir.mkdirs()
        println("[server] Создана папка с методичками: $materialsDir")
        println("[server] Положите туда PDF-файлы методичек и перезапустите сервер.")
    }

    val server = HttpServer.create(InetSocketAddress("0.0.0.0", port), 0)
    server.executor = Executors.newFixedThreadPool(4)

    server.createContext("/") { exchange ->
        try {
            handle(exchange)
        } catch (e: Exception) {
            System.err.println("[server] Ошибка: ${e.message}")
            respond(exchange, 500, "text/plain; charset=utf-8", "Internal error".toByteArray())
        } finally {
            exchange.close()
        }
    }

    server.start()
    println("============================================")
    println("  Сервер методичек запущен")
    println("  Порт:      $port")
    println("  Методички: $materialsDir")
    println("  Страница:  http://localhost:$port/")
    println("  (для телефона используйте IP этого ПК в локальной сети)")
    println("============================================")
}

private fun handle(exchange: HttpExchange) {
    val path = exchange.requestURI.path
    when {
        exchange.requestMethod == "OPTIONS" -> {
            exchange.responseHeaders.add("Access-Control-Allow-Origin", "*")
            exchange.sendResponseHeaders(204, -1)
        }
        path == "/" || path == "/index.html" -> {
            val html = object {}.javaClass.getResourceAsStream("/index.html")?.readBytes()
                ?: "index.html not found".toByteArray()
            respond(exchange, 200, "text/html; charset=utf-8", html)
        }
        path == "/api/catalog" -> {
            val catalog = scanCatalog()
            respond(exchange, 200, "application/json; charset=utf-8",
                gson.toJson(mapOf("labs" to catalog)).toByteArray(Charsets.UTF_8))
        }
        path == "/qr.png" -> {
            // QR для прямой ссылки на PDF в хранилище: /qr.png?url=https://.../file.pdf
            val query = exchange.requestURI.query
            val url = query
                ?.takeIf { it.contains("url=") }
                ?.substringAfter("url=")
                ?.substringBefore('&')
                ?.let { java.net.URLDecoder.decode(it, Charsets.UTF_8.name()) }
            if (url == null || !(url.startsWith("https://") || url.startsWith("http://"))) {
                return respond(exchange, 400, "text/plain; charset=utf-8",
                    "Нужен параметр ?url=https://.../file.pdf".toByteArray(Charsets.UTF_8))
            }
            respond(exchange, 200, "image/png", renderQr(url))
        }
        path.startsWith("/qr/") && path.endsWith(".png") -> {
            val id = path.removePrefix("/qr/").removeSuffix(".png")
            if (!isValidId(id)) return respond(exchange, 400, "text/plain", "bad id".toByteArray())
            respond(exchange, 200, "image/png", renderQr("qrtpu://lab/$id"))
        }
        path.startsWith("/files/") -> handleFile(exchange, path.removePrefix("/files/"))
        else -> respond(exchange, 404, "text/plain; charset=utf-8", "Not found".toByteArray())
    }
}

private fun handleFile(exchange: HttpExchange, rest: String) {
    val textMode = rest.endsWith("/text")
    val id = if (textMode) rest.removeSuffix("/text") else rest
    if (!isValidId(id)) return respond(exchange, 400, "text/plain", "bad id".toByteArray())

    val pdf = scanCatalog().firstOrNull { it.id == id }
        ?: return respond(exchange, 404, "text/plain; charset=utf-8", "Lab not found".toByteArray())

    val file = File(materialsDir, pdf.fileName)
    if (!file.isFile) return respond(exchange, 404, "text/plain; charset=utf-8", "File not found".toByteArray())

    if (textMode) {
        val cache = File(materialsDir, ".cache/${pdf.id}.txt")
        val text = TextExtractor.extractText(file, cache)
            ?: return respond(exchange, 404, "text/plain; charset=utf-8", "No text".toByteArray())
        respond(exchange, 200, "text/plain; charset=utf-8", text.toByteArray(Charsets.UTF_8))
    } else {
        exchange.responseHeaders.add("Content-Disposition", "attachment; filename*=UTF-8''${encodeRfc5987(pdf.fileName)}")
        respond(exchange, 200, "application/pdf", file.readBytes())
    }
}

/** Сканирует папку с PDF, для каждой методички считает id и версию содержимого. */
private fun scanCatalog(): List<Lab> {
    val files = materialsDir.listFiles { f -> f.isFile && f.name.endsWith(".pdf", ignoreCase = true) }
        ?.sortedBy { it.name.lowercase() }
        ?: emptyList()

    return files.map { file ->
        val version = fileVersion(file)
        val id = sha1(file.name).take(8)
        val cache = File(materialsDir, ".cache/$id.txt")
        val text = TextExtractor.extractText(file, cache)
        Lab(
            id = id,
            title = file.name.removeSuffix(".pdf").removeSuffix(".PDF"),
            fileName = file.name,
            version = version,
            size = file.length(),
            hasText = !text.isNullOrBlank(),
            textVersion = if (text.isNullOrBlank()) null else sha1(text).take(16)
        )
    }
}

private fun fileVersion(file: File): String {
    val stamp = file.lastModified() + file.length()
    versionCache[file.name]?.let { (cachedStamp, cachedVersion) ->
        if (cachedStamp == stamp) return cachedVersion
    }
    val version = sha1(file.readBytes()).take(16)
    versionCache[file.name] = stamp to version
    return version
}

private fun sha1(data: ByteArray): String =
    MessageDigest.getInstance("SHA-1").digest(data).joinToString("") { "%02x".format(it) }

private fun isValidId(id: String) = id.matches(Regex("[0-9a-f]{8}"))

private fun encodeRfc5987(name: String): String =
    java.net.URLEncoder.encode(name, Charsets.UTF_8.name()).replace("+", "%20")

private fun renderQr(content: String): ByteArray {
    val hints = mapOf(
        EncodeHintType.CHARACTER_SET to "UTF-8",
        EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
        EncodeHintType.MARGIN to 1
    )
    val matrix: BitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 320, 320, hints)
    val image = BufferedImage(matrix.width, matrix.height, BufferedImage.TYPE_INT_RGB)
    val black = 0xFF000000.toInt()
    val white = 0xFFFFFFFF.toInt()
    for (y in 0 until matrix.height) {
        for (x in 0 until matrix.width) {
            image.setRGB(x, y, if (matrix.get(x, y)) black else white)
        }
    }
    val out = java.io.ByteArrayOutputStream()
    javax.imageio.ImageIO.write(image, "PNG", out)
    return out.toByteArray()
}

private fun respond(exchange: HttpExchange, code: Int, contentType: String, body: ByteArray) {
    exchange.responseHeaders.add("Access-Control-Allow-Origin", "*")
    exchange.responseHeaders.set("Content-Type", contentType)
    exchange.sendResponseHeaders(code, body.size.toLong())
    exchange.responseBody.use { it.write(body) }
}

package com.mipad6pro.wallpaper

import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

// ==============================================================================
// 1. MÔ HÌNH DỮ LIỆU & CHỦ ĐỀ CON DRAGON BALL 4K
// ==============================================================================

private val DbAccentGold = ComposeColor(0xFFF59E0B)
private val DbAccentOrange = ComposeColor(0xFFEA580C)
private val DbAccentDeep = ComposeColor(0xFF3B1A08)

data class DragonBallTopic(
    val id: String,
    val label: String,
    val query: String
)

val dragonBallTopics = listOf(
    DragonBallTopic("all", "Tất cả DB", "dragon ball"),
    DragonBallTopic("goku", "Goku", "dragon ball goku"),
    DragonBallTopic("ui", "Ultra Instinct", "ultra instinct goku"),
    DragonBallTopic("vegeta", "Vegeta", "dragon ball vegeta"),
    DragonBallTopic("gohan", "Gohan", "dragon ball gohan"),
    DragonBallTopic("broly", "Broly", "dragon ball broly"),
    DragonBallTopic("gogeta", "Gogeta", "gogeta"),
    DragonBallTopic("vegito", "Vegito", "vegito"),
    DragonBallTopic("trunks", "Trunks", "dragon ball trunks"),
    DragonBallTopic("frieza", "Frieza", "dragon ball frieza"),
    DragonBallTopic("piccolo", "Piccolo", "dragon ball piccolo"),
    DragonBallTopic("beerus", "Beerus", "dragon ball beerus"),
    DragonBallTopic("shenron", "Shenron", "shenron"),
    DragonBallTopic("goku_black", "Goku Black", "goku black"),
    DragonBallTopic("dbz", "DBZ", "dragon ball z"),
    DragonBallTopic("dbs", "DB Super", "dragon ball super"),
    DragonBallTopic("daima", "DB Daima", "dragon ball daima")
)

enum class DragonBallQuality(val label: String, val shortLabel: String, val atleast: String) {
    UHD_4K("4K (3840×2160+)", "4K+", "3840x2160"),
    QHD_2880("2.8K+ (2880×1800+)", "2.8K+", "2880x1800"),
    FHD_PLUS("Full HD+ (1920+)", "FHD+", "1920x1080")
}

enum class DragonBallRatioFilter(val label: String, val param: String) {
    LANDSCAPE("Ngang 16:10/16:9", "16x10,16x9"),
    ALL("Mọi tỷ lệ", ""),
    PORTRAIT("Dọc", "10x16,9x16")
}

enum class DragonBallSort(val label: String, val param: String, val topRange: String) {
    FAVORITES("Yêu thích", "favorites", ""),
    TOPLIST("Top năm", "toplist", "1y"),
    VIEWS("Xem nhiều", "views", ""),
    NEWEST("Mới nhất", "date_added", ""),
    RANDOM("Ngẫu nhiên", "random", "")
}

enum class DragonBallCategoryFilter(val label: String, val param: String) {
    ANIME_AND_ART("Anime + Art", "110"),
    ANIME_ONLY("Chỉ Anime", "010")
}

data class DragonBallWallpaperItem(
    val id: String,
    val fullUrl: String,
    val thumbUrl: String,
    val resolution: String,
    val width: Int,
    val height: Int,
    val fileSizeBytes: Long,
    val fileType: String,
    val favorites: Int,
    val queryLabel: String,
    val sourceUrl: String
) {
    val is4K: Boolean
        get() = max(width, height) >= 3840 || min(width, height) >= 2160

    val is28K: Boolean
        get() = !is4K && (max(width, height) >= 2560 || min(width, height) >= 1600)

    val safeId: String
        get() = id.filter { it.isLetterOrDigit() }.ifBlank { fullUrl.hashCode().toString() }

    val extension: String
        get() = when {
            fileType.contains("png", ignoreCase = true) || fullUrl.endsWith(".png", ignoreCase = true) -> "png"
            fileType.contains("webp", ignoreCase = true) || fullUrl.endsWith(".webp", ignoreCase = true) -> "webp"
            else -> "jpg"
        }

    val orientationLabel: String
        get() = when {
            width <= 0 || height <= 0 -> "Tự do"
            width.toFloat() / height.toFloat() in 1.50f..1.85f -> "Chuẩn ngang Mi Pad"
            width > height -> "Ảnh ngang"
            height > width -> "Ảnh dọc"
            else -> "Ảnh vuông"
        }
}

data class DragonBallPageResult(
    val items: List<DragonBallWallpaperItem>,
    val currentPage: Int,
    val lastPage: Int,
    val total: Int,
    val usedFallbackNote: String = "",
    val errorMessage: String = ""
)

// ==============================================================================
// 2. LƯU TRỮ YÊU THÍCH (BOOKMARK) & CẤU HÌNH BỘ LỌC DRAGON BALL
// ==============================================================================

object DragonBallFavoritesStore {
    private const val PREFS = "mipad6pro_dragonball_prefs"
    private const val K_FAVS = "favorites_json"
    private const val MAX_FAVS = 200

    fun load(context: Context): List<DragonBallWallpaperItem> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(K_FAVS, "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<DragonBallWallpaperItem>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val full = o.optString("fullUrl", "")
                if (!full.startsWith("https://")) continue
                list.add(
                    DragonBallWallpaperItem(
                        id = o.optString("id", "db_$i"),
                        fullUrl = full,
                        thumbUrl = o.optString("thumbUrl", full),
                        resolution = o.optString("resolution", "4K"),
                        width = o.optInt("width", 0),
                        height = o.optInt("height", 0),
                        fileSizeBytes = o.optLong("fileSizeBytes", 0L),
                        fileType = o.optString("fileType", "image/jpeg"),
                        favorites = o.optInt("favorites", 0),
                        queryLabel = o.optString("queryLabel", "Dragon Ball"),
                        sourceUrl = o.optString("sourceUrl", "")
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun toggle(context: Context, item: DragonBallWallpaperItem): List<DragonBallWallpaperItem> {
        val current = load(context).toMutableList()
        val existingIdx = current.indexOfFirst { it.id == item.id }
        if (existingIdx >= 0) {
            current.removeAt(existingIdx)
        } else {
            current.add(0, item)
        }
        val trimmed = current.take(MAX_FAVS)
        save(context, trimmed)
        return trimmed
    }

    fun clear(context: Context) {
        save(context, emptyList())
    }

    private fun save(context: Context, items: List<DragonBallWallpaperItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("fullUrl", item.fullUrl)
                    put("thumbUrl", item.thumbUrl)
                    put("resolution", item.resolution)
                    put("width", item.width)
                    put("height", item.height)
                    put("fileSizeBytes", item.fileSizeBytes)
                    put("fileType", item.fileType)
                    put("favorites", item.favorites)
                    put("queryLabel", item.queryLabel)
                    put("sourceUrl", item.sourceUrl)
                }
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(K_FAVS, arr.toString())
            .apply()
    }
}

// ==============================================================================
// 3. KẾT NỐI NGUỒN WALLHAVEN 4K SFW (KHÔNG CẦN API KEY)
// ==============================================================================

object DragonBallApiClient {
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Mi Pad 6 Pro) MiPadWallpaperStudio/2.1"

    private val dbKeywords = listOf(
        "dragon ball", "dragonball", "dbz", "dbs", "dbgt", "daima",
        "goku", "vegeta", "gohan", "broly", "gogeta", "vegito",
        "shenron", "saiyan", "frieza", "majin", "bardock", "beerus",
        "whis", "ultra instinct", "kamehameha", "namek"
    )

    fun normalizeQuery(rawInput: String, lockToDragonBall: Boolean): String {
        val cleaned = rawInput.trim().replace(Regex("\\s+"), " ")
        if (cleaned.isBlank()) return "dragon ball"
        if (!lockToDragonBall) return cleaned
        val lower = cleaned.lowercase(Locale.ROOT)
        return if (dbKeywords.any { lower.contains(it) }) {
            cleaned
        } else {
            "dragon ball $cleaned"
        }
    }

    suspend fun searchWallpapers(
        query: String,
        quality: DragonBallQuality,
        ratio: DragonBallRatioFilter,
        sort: DragonBallSort,
        category: DragonBallCategoryFilter,
        page: Int,
        randomSeed: String
    ): DragonBallPageResult = withContext(Dispatchers.IO) {
        val safeQuery = query.trim().ifBlank { "dragon ball" }

        // Lượt 1: truy vấn đúng chuẩn người dùng chọn
        val firstAttempt = executeQuery(
            query = safeQuery,
            atleast = quality.atleast,
            ratios = ratio.param,
            sort = sort,
            category = category.param,
            page = page,
            randomSeed = randomSeed
        )

        if (firstAttempt.errorMessage.isNotBlank() || firstAttempt.items.isNotEmpty() || page > 1) {
            return@withContext firstAttempt
        }

        // Lượt 2 (tự mở rộng thông minh khi từ khóa hiếm ở độ phân giải 4K chặt)
        if (quality == DragonBallQuality.UHD_4K) {
            val second = executeQuery(
                query = safeQuery,
                atleast = "2560x1440",
                ratios = ratio.param,
                sort = sort,
                category = category.param,
                page = 1,
                randomSeed = randomSeed
            )
            if (second.items.isNotEmpty()) {
                return@withContext second.copy(
                    usedFallbackNote = "Ít ảnh đúng 4K cho \"$safeQuery\" → đã tự mở rộng xuống 2.5K+."
                )
            }
        }

        // Lượt 3: bỏ giới hạn tỷ lệ để vẫn trả về bộ ảnh Dragon Ball chất lượng cao
        if (ratio.param.isNotBlank()) {
            val third = executeQuery(
                query = safeQuery,
                atleast = "1920x1080",
                ratios = "",
                sort = sort,
                category = category.param,
                page = 1,
                randomSeed = randomSeed
            )
            if (third.items.isNotEmpty()) {
                return@withContext third.copy(
                    usedFallbackNote = "Đã mở rộng mọi tỷ lệ & 1080p+ để tìm thêm ảnh \"$safeQuery\"."
                )
            }
        }

        firstAttempt
    }

    private fun executeQuery(
        query: String,
        atleast: String,
        ratios: String,
        sort: DragonBallSort,
        category: String,
        page: Int,
        randomSeed: String
    ): DragonBallPageResult {
        val encodedQ = URLEncoder.encode(query, "UTF-8")
        val ratioPart = if (ratios.isNotBlank()) "&ratios=$ratios" else ""
        val topRangePart = if (sort == DragonBallSort.TOPLIST && sort.topRange.isNotBlank()) {
            "&topRange=${sort.topRange}"
        } else ""
        val seedPart = if (sort == DragonBallSort.RANDOM && randomSeed.isNotBlank()) {
            "&seed=$randomSeed"
        } else ""
        val url = "https://wallhaven.cc/api/v1/search" +
            "?purity=100" +
            "&categories=$category" +
            "&sorting=${sort.param}" +
            topRangePart +
            seedPart +
            "&atleast=$atleast" +
            ratioPart +
            "&q=$encodedQ" +
            "&page=${page.coerceAtLeast(1)}"

        var conn: HttpURLConnection? = null
        return try {
            conn = openConnectionWithRedirects(url, "application/json")
                ?: return DragonBallPageResult(
                    items = emptyList(),
                    currentPage = page,
                    lastPage = page,
                    total = 0,
                    errorMessage = "Không kết nối được nguồn Wallhaven 4K."
                )

            val code = conn.responseCode
            if (code == 429) {
                return DragonBallPageResult(
                    items = emptyList(),
                    currentPage = page,
                    lastPage = page,
                    total = 0,
                    errorMessage = "Tải quá nhanh (giới hạn nguồn). Chờ 5–10 giây rồi bấm Thử lại nhé!"
                )
            }
            if (code != HttpURLConnection.HTTP_OK) {
                return DragonBallPageResult(
                    items = emptyList(),
                    currentPage = page,
                    lastPage = page,
                    total = 0,
                    errorMessage = "Nguồn ảnh tạm trả lỗi HTTP $code. Hãy thử lại sau ít phút."
                )
            }

            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            parseWallhavenResponse(body, query, page)
        } catch (_: Exception) {
            DragonBallPageResult(
                items = emptyList(),
                currentPage = page,
                lastPage = page,
                total = 0,
                errorMessage = "Mất kết nối mạng hoặc nguồn tạm bận. Hãy kiểm tra Wi-Fi rồi thử lại!"
            )
        } finally {
            conn?.disconnect()
        }
    }

    private fun parseWallhavenResponse(
        jsonText: String,
        queryLabel: String,
        fallbackPage: Int
    ): DragonBallPageResult {
        return try {
            val root = JSONObject(jsonText)
            val data = root.optJSONArray("data") ?: JSONArray()
            val items = mutableListOf<DragonBallWallpaperItem>()

            for (i in 0 until data.length()) {
                val obj = data.optJSONObject(i) ?: continue
                val fullPath = obj.optString("path", "")
                if (!fullPath.startsWith("https://")) continue

                val thumbs = obj.optJSONObject("thumbs")
                val thumbUrl = listOf(
                    thumbs?.optString("large", "").orEmpty(),
                    thumbs?.optString("original", "").orEmpty(),
                    thumbs?.optString("small", "").orEmpty(),
                    fullPath
                ).firstOrNull { it.startsWith("https://") } ?: fullPath

                val dimX = obj.optInt("dimension_x", 0)
                val dimY = obj.optInt("dimension_y", 0)
                val resText = obj.optString("resolution", "").ifBlank {
                    if (dimX > 0 && dimY > 0) "${dimX}×$dimY" else "HD"
                }

                items.add(
                    DragonBallWallpaperItem(
                        id = obj.optString("id", "db_${fallbackPage}_$i"),
                        fullUrl = fullPath,
                        thumbUrl = thumbUrl,
                        resolution = resText,
                        width = dimX,
                        height = dimY,
                        fileSizeBytes = obj.optLong("file_size", 0L),
                        fileType = obj.optString("file_type", "image/jpeg"),
                        favorites = obj.optInt("favorites", 0),
                        queryLabel = queryLabel,
                        sourceUrl = obj.optString("url", "")
                    )
                )
            }

            val meta = root.optJSONObject("meta")
            val currentPage = meta?.optInt("current_page", fallbackPage) ?: fallbackPage
            val lastPage = meta?.optInt("last_page", currentPage)?.coerceAtLeast(1) ?: currentPage
            val total = meta?.optInt("total", items.size) ?: items.size

            DragonBallPageResult(
                items = items,
                currentPage = currentPage,
                lastPage = lastPage,
                total = total
            )
        } catch (_: Exception) {
            DragonBallPageResult(
                items = emptyList(),
                currentPage = fallbackPage,
                lastPage = fallbackPage,
                total = 0,
                errorMessage = "Dữ liệu trả về không hợp lệ. Vui lòng thử lại."
            )
        }
    }

    internal fun openConnectionWithRedirects(urlStr: String, acceptHeader: String): HttpURLConnection? {
        var current = urlStr
        repeat(4) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 12000
                readTimeout = 20000
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", acceptHeader)
            }
            val code = conn.responseCode
            if (code in 301..308) {
                val next = conn.getHeaderField("Location")
                conn.disconnect()
                if (next.isNullOrBlank()) return null
                current = next
            } else {
                return conn
            }
        }
        return null
    }
}

// ==============================================================================
// 4. BỘ NHỚ ĐỆM ẢNH (RAM + DISK) & GIỚI HẠN TẢI SONG SONG
// ==============================================================================

object DragonBallImageCache {
    private const val MAX_DISK_THUMBS = 160
    private const val MAX_FULL_BYTES = 30L * 1024L * 1024L

    private val maxKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt()
    private val cacheSizeKb = (maxKb / 10).coerceIn(8192, 49152)

    private val memCache = object : LruCache<String, Bitmap>(cacheSizeKb) {
        override fun sizeOf(key: String, bitmap: Bitmap): Int = bitmap.byteCount / 1024
    }

    // Giới hạn 4 kết nối song song để lướt mượt và tránh chạm giới hạn tốc độ của Wallhaven
    private val downloadSemaphore = Semaphore(4)

    suspend fun loadThumbnail(context: Context, item: DragonBallWallpaperItem): Bitmap? {
        val key = "thumb_${item.safeId}"
        memCache.get(key)?.let { return it }

        return withContext(Dispatchers.IO) {
            val thumbDir = File(context.cacheDir, "db_thumbs").apply { mkdirs() }
            val cachedFile = File(thumbDir, "$key.jpg")

            if (!cachedFile.exists() || cachedFile.length() < 1024L) {
                val ok = downloadSemaphore.withPermit {
                    downloadUrlToFile(item.thumbUrl, cachedFile, 6L * 1024L * 1024L)
                }
                if (!ok) return@withContext null
                pruneDirectory(thumbDir, MAX_DISK_THUMBS)
            }

            val decoded = decodeFileScaled(cachedFile, 540, 540, Bitmap.Config.RGB_565)
            if (decoded != null) {
                memCache.put(key, decoded)
            }
            decoded
        }
    }

    suspend fun loadCrispPreview(context: Context, item: DragonBallWallpaperItem): Bitmap? {
        return withContext(Dispatchers.IO) {
            val fullFile = DragonBallActions.ensureFullImageFile(
                context = context,
                item = item,
                persistent = false
            ) ?: return@withContext null
            decodeFileScaled(fullFile, 1600, 1600, Bitmap.Config.ARGB_8888)
        }
    }

    internal fun downloadUrlToFile(urlStr: String, destFile: File, maxBytes: Long = MAX_FULL_BYTES): Boolean {
        val parent = destFile.parentFile ?: return false
        parent.mkdirs()
        val tmpFile = File(parent, "${destFile.name}.${Thread.currentThread().id}.tmp")
        var conn: HttpURLConnection? = null
        return try {
            conn = DragonBallApiClient.openConnectionWithRedirects(urlStr, "image/*") ?: return false
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return false
            val declaredLen = conn.contentLengthLong
            if (declaredLen > maxBytes) return false

            var total = 0L
            conn.inputStream.use { input ->
                FileOutputStream(tmpFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > maxBytes) {
                            return false
                        }
                        output.write(buf, 0, read)
                    }
                    output.flush()
                }
            }
            if (total < 4096L) {
                tmpFile.delete()
                return false
            }

            if (destFile.exists()) destFile.delete()
            if (!tmpFile.renameTo(destFile)) {
                tmpFile.copyTo(destFile, overwrite = true)
                tmpFile.delete()
            }
            true
        } catch (_: Exception) {
            tmpFile.delete()
            false
        } finally {
            conn?.disconnect()
        }
    }

    internal fun decodeFileScaled(
        file: File,
        reqW: Int,
        reqH: Int,
        config: Bitmap.Config
    ): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val opts = BitmapFactory.Options().apply {
                inSampleSize = ThumbnailCache.calculateInSampleSize(
                    bounds.outWidth,
                    bounds.outHeight,
                    reqW,
                    reqH
                )
                inPreferredConfig = config
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        } catch (_: Exception) {
            null
        }
    }

    internal fun pruneDirectory(dir: File, keepCount: Int) {
        val files = dir.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") } ?: return
        if (files.size <= keepCount) return
        files.sortedByDescending { it.lastModified() }
            .drop(keepCount)
            .forEach { runCatching { it.delete() } }
    }
}

// ==============================================================================
// 5. HÀNH ĐỘNG ĐẶT HÌNH NỀN 4K / LƯU KHO / LƯU THƯ VIỆN / GẮN TỰ ĐỔI
// ==============================================================================

object DragonBallActions {
    private const val MAX_CACHE_FULL_FILES = 15

    internal fun ensureFullImageFile(
        context: Context,
        item: DragonBallWallpaperItem,
        persistent: Boolean
    ): File? {
        val savedDir = File(context.filesDir, "dragonball_saved").apply { mkdirs() }
        val savedFile = File(savedDir, "db_${item.safeId}.${item.extension}")
        if (savedFile.exists() && savedFile.length() > 8192L) {
            return savedFile
        }

        val cacheDir = File(context.filesDir, "dragonball_cache").apply { mkdirs() }
        val cacheFile = File(cacheDir, "db_${item.safeId}.${item.extension}")

        val target = if (persistent) savedFile else cacheFile
        if (!persistent && cacheFile.exists() && cacheFile.length() > 8192L) {
            return cacheFile
        }
        if (persistent && cacheFile.exists() && cacheFile.length() > 8192L) {
            return try {
                cacheFile.copyTo(savedFile, overwrite = true)
                savedFile
            } catch (_: Exception) {
                null
            }
        }

        val ok = DragonBallImageCache.downloadUrlToFile(item.fullUrl, target)
        if (!ok) {
            target.delete()
            return null
        }
        if (!persistent) {
            DragonBallImageCache.pruneDirectory(cacheDir, MAX_CACHE_FULL_FILES)
        }
        return target
    }

    suspend fun applyWallpaper(
        context: Context,
        item: DragonBallWallpaperItem,
        targetFlags: Int
    ): ChangeResult = withContext(Dispatchers.IO) {
        val file = ensureFullImageFile(context, item, persistent = false)
            ?: return@withContext ChangeResult(
                false,
                "Tải ảnh Dragon Ball 4K thất bại. Kiểm tra Wi-Fi rồi thử lại nhé!"
            )

        val appConfig = WallpaperConfigStore.load(context)
        val targetW = when (appConfig.scaleMode) {
            ScaleMode.MIPAD_PORTRAIT_CROP -> MiPad6ProProfile.PORTRAIT_WIDTH
            ScaleMode.MIPAD_SMART_BLUR_SQUARE -> MiPad6ProProfile.SQUARE_SIZE
            else -> MiPad6ProProfile.LANDSCAPE_WIDTH
        }
        val targetH = when (appConfig.scaleMode) {
            ScaleMode.MIPAD_PORTRAIT_CROP -> MiPad6ProProfile.PORTRAIT_HEIGHT
            ScaleMode.MIPAD_SMART_BLUR_SQUARE -> MiPad6ProProfile.SQUARE_SIZE
            else -> MiPad6ProProfile.LANDSCAPE_HEIGHT
        }

        var raw: Bitmap? = null
        var rendered: Bitmap? = null
        return@withContext try {
            raw = DragonBallImageCache.decodeFileScaled(file, targetW, targetH, Bitmap.Config.ARGB_8888)
                ?: return@withContext ChangeResult(false, "Không thể giải mã tệp ảnh này.")
            rendered = renderDragonBallBitmap(raw, targetW, targetH, appConfig.scaleMode)

            val ok = LiveWallpaperBridge.applyOrSyncWallpaper(
                context = context,
                rawBitmap = raw,
                processedBitmap = rendered,
                flags = targetFlags,
                targetW = targetW,
                targetH = targetH
            )
            if (!ok) {
                return@withContext ChangeResult(
                    false,
                    "Không đặt được hình nền (kiểm tra Băng chuyền hình nền trên HyperOS)."
                )
            }

            val localUri = Uri.fromFile(file).toString()
            WallpaperConfigStore.save(
                context,
                appConfig.copy(
                    currentHomeUri = if ((targetFlags and WallpaperManager.FLAG_SYSTEM) != 0) localUri else appConfig.currentHomeUri,
                    currentLockUri = if ((targetFlags and WallpaperManager.FLAG_LOCK) != 0) localUri else appConfig.currentLockUri,
                    lastChangedTimestamp = System.currentTimeMillis()
                )
            )

            val where = when (targetFlags) {
                WallpaperManager.FLAG_SYSTEM -> "Màn hình chính"
                WallpaperManager.FLAG_LOCK -> "Màn hình khóa"
                else -> "cả 2 màn hình"
            }
            ChangeResult(true, "Đã đặt ảnh Dragon Ball (${item.resolution}) cho $where!")
        } catch (_: Exception) {
            ChangeResult(false, "Có lỗi khi xử lý ảnh Dragon Ball 4K.")
        } finally {
            if (rendered != null && rendered !== raw) rendered.recycle()
            raw?.recycle()
        }
    }

    suspend fun addToAppPool(
        context: Context,
        item: DragonBallWallpaperItem,
        toLockPool: Boolean
    ): ChangeResult = withContext(Dispatchers.IO) {
        val file = ensureFullImageFile(context, item, persistent = true)
            ?: return@withContext ChangeResult(false, "Không tải được ảnh để lưu vào kho.")
        val uriStr = Uri.fromFile(file).toString()
        val cfg = WallpaperConfigStore.load(context)
        val updated = if (toLockPool) {
            cfg.copy(lockWallpapers = (cfg.lockWallpapers + uriStr).distinct())
        } else {
            cfg.copy(homeWallpapers = (cfg.homeWallpapers + uriStr).distinct())
        }
        WallpaperConfigStore.save(context, updated)
        val poolLabel = if (toLockPool) "Kho Màn hình khóa" else "Kho hình nền chính"
        ChangeResult(true, "Đã thêm ảnh ${item.resolution} vào $poolLabel (tự đổi offline)!")
    }

    suspend fun saveToDeviceGallery(
        context: Context,
        item: DragonBallWallpaperItem
    ): ChangeResult = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return@withContext ChangeResult(
                false,
                "Máy dưới Android 10 hãy dùng nút \"+ Kho tự đổi\" trong app nha!"
            )
        }
        val file = ensureFullImageFile(context, item, persistent = false)
            ?: return@withContext ChangeResult(false, "Không tải được file ảnh gốc để lưu về máy.")

        val mime = when (item.extension) {
            "png" -> "image/png"
            "webp" -> "image/webp"
            else -> "image/jpeg"
        }
        val fileName = "DragonBall_${item.safeId}_${item.resolution.replace("×", "x")}.${item.extension}"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, mime)
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/DragonBall4K")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }

        val resolver = context.contentResolver
        val insertedUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return@withContext ChangeResult(false, "Không tạo được tệp trong Thư viện ảnh.")

        return@withContext try {
            resolver.openOutputStream(insertedUri)?.use { out ->
                file.inputStream().use { input -> input.copyTo(out) }
            } ?: throw IllegalStateException("OutputStream null")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(insertedUri, values, null, null)
            ChangeResult(true, "Đã lưu vào Thư viện → Pictures/DragonBall4K!")
        } catch (_: Exception) {
            runCatching { resolver.delete(insertedUri, null, null) }
            ChangeResult(false, "Lỗi khi ghi ảnh vào Thư viện máy.")
        }
    }

    fun enableAutoRotateDragonBall(
        context: Context,
        query: String,
        quality: DragonBallQuality
    ): String {
        val online = OnlineWallpaperStore.load(context)
        val targetRes = if (quality == DragonBallQuality.UHD_4K) {
            OnlineResolution.UHD_4K
        } else {
            OnlineResolution.QHD_2880
        }
        OnlineWallpaperStore.save(
            context,
            online.copy(
                source = WallpaperSource.WALLHAVEN_4K,
                customQuery = query.trim().ifBlank { "dragon ball" },
                resolution = targetRes
            )
        )
        val appConfig = WallpaperConfigStore.load(context)
        val nextCfg = appConfig.copy(isAutoEnabled = true)
        WallpaperConfigStore.save(context, nextCfg)
        WallpaperScheduler.syncSchedule(context, nextCfg)
        return "Đã bật tự đổi nền theo \"$query\" (${targetRes.label})!"
    }

    private fun renderDragonBallBitmap(
        source: Bitmap,
        targetW: Int,
        targetH: Int,
        scaleMode: ScaleMode
    ): Bitmap {
        val output = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val srcW = source.width.toFloat()
        val srcH = source.height.toFloat()
        val matrix = Matrix()

        when (scaleMode) {
            ScaleMode.MIPAD_SMART_BLUR_SQUARE -> {
                drawBlurBg(canvas, source, targetW, targetH, paint)
                val safe = MiPad6ProProfile.SAFE_ZONE_SIZE.toFloat()
                val s = min(safe / srcW, safe / srcH)
                matrix.setScale(s, s)
                matrix.postTranslate((targetW - srcW * s) / 2f, (targetH - srcH * s) / 2f)
                canvas.drawBitmap(source, matrix, paint)
            }

            ScaleMode.MIPAD_SMART_BLUR_LANDSCAPE -> {
                val srcRatio = srcW / srcH
                val dstRatio = targetW.toFloat() / targetH.toFloat()
                val diff = max(srcRatio / dstRatio, dstRatio / srcRatio)
                if (diff <= 1.28f) {
                    val s = max(targetW / srcW, targetH / srcH)
                    matrix.setScale(s, s)
                    matrix.postTranslate((targetW - srcW * s) / 2f, (targetH - srcH * s) / 2f)
                    canvas.drawColor(Color.BLACK)
                    canvas.drawBitmap(source, matrix, paint)
                } else {
                    drawBlurBg(canvas, source, targetW, targetH, paint)
                    val s = min(targetW / srcW, targetH / srcH)
                    matrix.setScale(s, s)
                    matrix.postTranslate((targetW - srcW * s) / 2f, (targetH - srcH * s) / 2f)
                    canvas.drawBitmap(source, matrix, paint)
                }
            }

            ScaleMode.MIPAD_FIT_DARK_BG -> {
                canvas.drawColor(Color.rgb(12, 14, 18))
                val s = min(targetW / srcW, targetH / srcH)
                matrix.setScale(s, s)
                matrix.postTranslate((targetW - srcW * s) / 2f, (targetH - srcH * s) / 2f)
                canvas.drawBitmap(source, matrix, paint)
            }

            ScaleMode.MIPAD_LANDSCAPE_CROP, ScaleMode.MIPAD_PORTRAIT_CROP -> {
                val s = max(targetW / srcW, targetH / srcH)
                matrix.setScale(s, s)
                matrix.postTranslate((targetW - srcW * s) / 2f, (targetH - srcH * s) / 2f)
                canvas.drawColor(Color.BLACK)
                canvas.drawBitmap(source, matrix, paint)
            }
        }
        return output
    }

    private fun drawBlurBg(canvas: Canvas, source: Bitmap, targetW: Int, targetH: Int, paint: Paint) {
        val bw = if (targetW >= targetH) 128 else 96
        val bh = if (targetH >= targetW) 128 else 96
        val small = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        try {
            val sc = Canvas(small)
            val s = max(bw / source.width.toFloat(), bh / source.height.toFloat())
            val m = Matrix().apply {
                setScale(s, s)
                postTranslate((bw - source.width * s) / 2f, (bh - source.height * s) / 2f)
            }
            sc.drawBitmap(source, m, paint)

            val radius = 5
            val px = IntArray(bw * bh)
            val tmp = IntArray(bw * bh)
            small.getPixels(px, 0, bw, 0, 0, bw, bh)
            repeat(3) {
                for (y in 0 until bh) {
                    val off = y * bw
                    for (x in 0 until bw) {
                        var r = 0; var g = 0; var b = 0; var c = 0
                        for (nx in (x - radius).coerceAtLeast(0)..(x + radius).coerceAtMost(bw - 1)) {
                            val col = px[off + nx]
                            r += Color.red(col); g += Color.green(col); b += Color.blue(col); c++
                        }
                        tmp[off + x] = Color.rgb(r / c, g / c, b / c)
                    }
                }
                for (x in 0 until bw) {
                    for (y in 0 until bh) {
                        var r = 0; var g = 0; var b = 0; var c = 0
                        for (ny in (y - radius).coerceAtLeast(0)..(y + radius).coerceAtMost(bh - 1)) {
                            val col = tmp[ny * bw + x]
                            r += Color.red(col); g += Color.green(col); b += Color.blue(col); c++
                        }
                        px[y * bw + x] = Color.rgb(r / c, g / c, b / c)
                    }
                }
            }
            small.setPixels(px, 0, bw, 0, 0, bw, bh)
            canvas.drawBitmap(
                small,
                Matrix().apply { setScale(targetW.toFloat() / bw, targetH.toFloat() / bh) },
                paint
            )
            canvas.drawColor(Color.argb(75, 8, 12, 20))
        } finally {
            small.recycle()
        }
    }
}

// ==============================================================================
// 6. THANH CHUYỂN TRANG TRÊN CÙNG (KHO MÁY <-> DRAGON BALL 4K)
// ==============================================================================

@Composable
fun MainPageSwitcherBar(
    activePage: Int,
    onPageSelected: (Int) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val isHome = activePage == 0
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onPageSelected(0) },
                color = if (isHome) MaterialTheme.colorScheme.primaryContainer else ComposeColor.Transparent,
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Home,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = if (isHome) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Kho máy & Cài đặt",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isHome) FontWeight.Bold else FontWeight.Medium,
                        color = if (isHome) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val isDb = activePage == 1
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onPageSelected(1) },
                color = if (isDb) DbAccentDeep else ComposeColor.Transparent,
                border = if (isDb) BorderStroke(1.dp, DbAccentGold.copy(alpha = 0.7f)) else null,
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = if (isDb) DbAccentGold else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Dragon Ball 4K",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isDb) FontWeight.Bold else FontWeight.Medium,
                        color = if (isDb) ComposeColor(0xFFFDE68A) else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// ==============================================================================
// 7. GIAO DIỆN TRANG RIÊNG DRAGON BALL 4K
// ==============================================================================

@Composable
fun DragonBall4KPage(
    modifier: Modifier,
    isTabletWide: Boolean,
    onWallpaperUpdated: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val gridState = rememberLazyGridState()

    var selectedTopic by remember { mutableStateOf(dragonBallTopics.first()) }
    var searchInput by remember { mutableStateOf("") }
    var activeQuery by remember { mutableStateOf("dragon ball") }
    var lockToDragonBall by remember { mutableStateOf(true) }

    var quality by remember { mutableStateOf(DragonBallQuality.UHD_4K) }
    var ratioFilter by remember { mutableStateOf(DragonBallRatioFilter.LANDSCAPE) }
    var sortMode by remember { mutableStateOf(DragonBallSort.FAVORITES) }
    var categoryFilter by remember { mutableStateOf(DragonBallCategoryFilter.ANIME_AND_ART) }

    var showFavoritesOnly by remember { mutableStateOf(false) }
    var favorites by remember { mutableStateOf(DragonBallFavoritesStore.load(context)) }
    val favIds = remember(favorites) { favorites.map { it.id }.toSet() }

    var items by remember { mutableStateOf<List<DragonBallWallpaperItem>>(emptyList()) }
    var currentPage by remember { mutableIntStateOf(1) }
    var lastPage by remember { mutableIntStateOf(1) }
    var totalCount by remember { mutableIntStateOf(0) }
    var fallbackNote by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var requestToken by remember { mutableIntStateOf(0) }
    var randomSeed by remember { mutableStateOf(generateRandomSeed()) }

    var selectedItem by remember { mutableStateOf<DragonBallWallpaperItem?>(null) }
    var showClearFavDialog by remember { mutableStateOf(false) }

    fun loadFirstPage(queryToUse: String = activeQuery, newSeed: Boolean = false) {
        activeQuery = queryToUse
        if (newSeed) randomSeed = generateRandomSeed()
        val myToken = requestToken + 1
        requestToken = myToken
        showFavoritesOnly = false
        isLoading = true
        isLoadingMore = false
        errorMessage = ""
        fallbackNote = ""

        scope.launch {
            val res = DragonBallApiClient.searchWallpapers(
                query = queryToUse,
                quality = quality,
                ratio = ratioFilter,
                sort = sortMode,
                category = categoryFilter,
                page = 1,
                randomSeed = randomSeed
            )
            if (requestToken != myToken) return@launch
            items = res.items.distinctBy { it.id }
            currentPage = res.currentPage
            lastPage = res.lastPage
            totalCount = res.total
            fallbackNote = res.usedFallbackNote
            errorMessage = res.errorMessage
            isLoading = false
        }
    }

    fun loadNextPage() {
        if (isLoading || isLoadingMore || currentPage >= lastPage) return
        val myToken = requestToken
        val nextPage = currentPage + 1
        isLoadingMore = true

        scope.launch {
            val res = DragonBallApiClient.searchWallpapers(
                query = activeQuery,
                quality = quality,
                ratio = ratioFilter,
                sort = sortMode,
                category = categoryFilter,
                page = nextPage,
                randomSeed = randomSeed
            )
            if (requestToken != myToken) return@launch
            if (res.errorMessage.isNotBlank()) {
                onShowMessage(res.errorMessage)
            } else {
                items = (items + res.items).distinctBy { it.id }
                currentPage = res.currentPage
                lastPage = res.lastPage
                totalCount = res.total
            }
            isLoadingMore = false
        }
    }

    LaunchedEffect(Unit) {
        loadFirstPage(activeQuery)
    }

    val displayedItems = if (showFavoritesOnly) favorites else items
    val cardAspect = if (ratioFilter == DragonBallRatioFilter.PORTRAIT && !showFavoritesOnly) {
        10f / 16f
    } else {
        16f / 10f
    }

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Adaptive(minSize = if (isTabletWide) 220.dp else 160.dp),
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp, top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // PHẦN ĐẦU & BỘ LỌC CUỘN CHUNG VỚI LƯỚI ĐỂ XEM ẢNH RỘNG TỐI ĐA
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Header Card phong cách Dragon Ball
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        ComposeColor(0xFF451A03),
                                        ComposeColor(0xFF1F1625),
                                        ComposeColor(0xFF131926)
                                    )
                                )
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Star,
                                        contentDescription = null,
                                        tint = DbAccentGold,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Dragon Ball 4K",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = ComposeColor.White
                                    )
                                }
                                Text(
                                    text = "Nguồn Wallhaven 4K SFW • Tối ưu 2.8K / 16:10 Mi Pad 6 Pro",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ComposeColor(0xFFFCD34D)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = ComposeColor(0xFF78350F)
                            ) {
                                Text(
                                    text = if (showFavoritesOnly) "Đã lưu: ${favorites.size}" else quality.shortLabel,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ComposeColor(0xFFFEF3C7)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val msg = DragonBallActions.enableAutoRotateDragonBall(
                                        context = context,
                                        query = activeQuery,
                                        quality = quality
                                    )
                                    onWallpaperUpdated()
                                    onShowMessage(msg)
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DbAccentOrange,
                                    contentColor = ComposeColor.White
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Tự đổi theo \"${selectedTopicLabel(selectedTopic, searchInput)}\"", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }

                            OutlinedButton(
                                onClick = {
                                    showFavoritesOnly = !showFavoritesOnly
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (showFavoritesOnly) DbAccentGold else ComposeColor(0xFF64748B)
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    if (showFavoritesOnly) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = null,
                                    tint = if (showFavoritesOnly) DbAccentGold else ComposeColor.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Đã lưu (${favorites.size})", fontSize = 13.sp, color = ComposeColor.White)
                            }

                            OutlinedButton(
                                onClick = { loadFirstPage(activeQuery, newSeed = sortMode == DragonBallSort.RANDOM) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (sortMode == DragonBallSort.RANDOM) "Đổi loạt" else "Làm mới", fontSize = 13.sp)
                            }
                        }
                    }
                }

                // Thanh tìm kiếm nhân vật / biến hình tùy ý
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchInput,
                        onValueChange = { searchInput = it.take(50) },
                        placeholder = { Text("Tìm: ssj4, goku black, majin buu, bardock...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchInput.isNotBlank()) {
                                IconButton(onClick = {
                                    searchInput = ""
                                    selectedTopic = dragonBallTopics.first()
                                    loadFirstPage("dragon ball")
                                }) {
                                    Icon(Icons.Default.Close, contentDescription = "Xóa")
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            focusManager.clearFocus()
                            val q = DragonBallApiClient.normalizeQuery(searchInput, lockToDragonBall)
                            loadFirstPage(q, newSeed = sortMode == DragonBallSort.RANDOM)
                        }),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            val q = DragonBallApiClient.normalizeQuery(searchInput, lockToDragonBall)
                            loadFirstPage(q, newSeed = sortMode == DragonBallSort.RANDOM)
                        },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DbAccentGold,
                            contentColor = ComposeColor(0xFF1C1917)
                        )
                    ) {
                        Text("Tìm", fontWeight = FontWeight.Bold)
                    }
                }

                // Hàng chip nhân vật / series Dragon Ball
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    dragonBallTopics.forEach { topic ->
                        val isSelected = !showFavoritesOnly &&
                            searchInput.isBlank() &&
                            selectedTopic.id == topic.id
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedTopic = topic
                                searchInput = ""
                                loadFirstPage(topic.query, newSeed = sortMode == DragonBallSort.RANDOM)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DbAccentDeep,
                                selectedLabelColor = ComposeColor(0xFFFDE68A)
                            ),
                            label = { Text(topic.label, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) }
                        )
                    }
                }

                // Hàng chip lọc Chất lượng / Tỷ lệ / Sắp xếp / Phân loại
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DragonBallQuality.entries.forEach { q ->
                        FilterChip(
                            selected = quality == q,
                            onClick = {
                                quality = q
                                loadFirstPage(activeQuery, newSeed = sortMode == DragonBallSort.RANDOM)
                            },
                            label = { Text(q.shortLabel, fontSize = 12.sp) }
                        )
                    }

                    Spacer(Modifier.width(4.dp))

                    DragonBallRatioFilter.entries.forEach { r ->
                        FilterChip(
                            selected = ratioFilter == r,
                            onClick = {
                                ratioFilter = r
                                loadFirstPage(activeQuery, newSeed = sortMode == DragonBallSort.RANDOM)
                            },
                            label = { Text(r.label, fontSize = 12.sp) }
                        )
                    }

                    Spacer(Modifier.width(4.dp))

                    DragonBallSort.entries.forEach { s ->
                        FilterChip(
                            selected = sortMode == s,
                            onClick = {
                                sortMode = s
                                loadFirstPage(activeQuery, newSeed = true)
                            },
                            label = { Text(s.label, fontSize = 12.sp) }
                        )
                    }

                    Spacer(Modifier.width(4.dp))

                    DragonBallCategoryFilter.entries.forEach { c ->
                        FilterChip(
                            selected = categoryFilter == c,
                            onClick = {
                                categoryFilter = c
                                loadFirstPage(activeQuery, newSeed = sortMode == DragonBallSort.RANDOM)
                            },
                            label = { Text(c.label, fontSize = 12.sp) }
                        )
                    }

                    Spacer(Modifier.width(4.dp))

                    FilterChip(
                        selected = lockToDragonBall,
                        onClick = { lockToDragonBall = !lockToDragonBall },
                        leadingIcon = if (lockToDragonBall) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        } else null,
                        label = { Text("Khóa chủ đề DB", fontSize = 12.sp) }
                    )
                }

                // Thanh trạng thái kết quả
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            showFavoritesOnly -> "Bộ sưu tập Dragon Ball đã lưu: ${favorites.size} ảnh"
                            isLoading -> "Đang tìm ảnh 4K \"$activeQuery\"..."
                            errorMessage.isNotBlank() -> "Chưa tải được ảnh"
                            else -> "Tìm thấy $totalCount ảnh • Đang hiện ${items.size} ảnh (Trang $currentPage/$lastPage)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (showFavoritesOnly && favorites.isNotEmpty()) {
                        TextButton(onClick = { showClearFavDialog = true }) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(4.dp))
                            Text("Xóa hết", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                if (fallbackNote.isNotBlank() && !showFavoritesOnly) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ComposeColor(0xFF292524),
                        border = BorderStroke(1.dp, DbAccentGold.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = DbAccentGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = fallbackNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = ComposeColor(0xFFFDE68A)
                            )
                        }
                    }
                }
            }
        }

        // TRẠNG THÁI ĐANG TẢI / LỖI / TRỐNG
        when {
            !showFavoritesOnly && isLoading -> {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(color = DbAccentGold)
                            Text("Đang nạp ảnh Dragon Ball 4K...", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            !showFavoritesOnly && errorMessage.isNotBlank() -> {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = DbAccentGold, modifier = Modifier.size(40.dp))
                            Text(errorMessage, style = MaterialTheme.typography.bodyMedium)
                            Button(
                                onClick = { loadFirstPage(activeQuery, newSeed = sortMode == DragonBallSort.RANDOM) },
                                colors = ButtonDefaults.buttonColors(containerColor = DbAccentGold, contentColor = ComposeColor(0xFF1C1917))
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Thử lại", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            displayedItems.isEmpty() -> {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                if (showFavoritesOnly) Icons.Default.FavoriteBorder else Icons.Default.Search,
                                contentDescription = null,
                                tint = DbAccentGold.copy(alpha = 0.7f),
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = if (showFavoritesOnly) {
                                    "Chưa có ảnh Dragon Ball nào được lưu tim."
                                } else {
                                    "Không tìm thấy ảnh phù hợp — thử đổi sang 2.8K+ hoặc \"Mọi tỷ lệ\" nhé!"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            else -> {
                items(displayedItems, key = { it.id }) { item ->
                    DragonBallGridCard(
                        item = item,
                        aspectRatio = cardAspect,
                        isFavorited = favIds.contains(item.id),
                        onClick = { selectedItem = item },
                        onToggleFavorite = {
                            favorites = DragonBallFavoritesStore.toggle(context, item)
                        }
                    )
                }

                // Nút tải thêm trang kế tiếp
                if (!showFavoritesOnly && currentPage < lastPage) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { loadNextPage() },
                                enabled = !isLoadingMore,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(vertical = 14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DbAccentOrange,
                                    contentColor = ComposeColor.White
                                )
                            ) {
                                if (isLoadingMore) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ComposeColor.White)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Đang tải trang ${currentPage + 1}...")
                                } else {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Tải thêm (Trang ${currentPage + 1}/$lastPage)", fontWeight = FontWeight.Bold)
                                }
                            }

                            OutlinedButton(
                                onClick = { scope.launch { gridState.animateScrollToItem(0) } },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Text("Lên đầu")
                            }
                        }
                    }
                }
            }
        }
    }

    // Hộp thoại xem chi tiết & đặt / lưu ảnh Dragon Ball 4K
    selectedItem?.let { item ->
        DragonBallDetailDialog(
            item = item,
            isFavorited = favIds.contains(item.id),
            onToggleFavorite = {
                favorites = DragonBallFavoritesStore.toggle(context, item)
            },
            onDismiss = { selectedItem = null },
            onWallpaperUpdated = onWallpaperUpdated,
            onShowMessage = onShowMessage
        )
    }

    if (showClearFavDialog) {
        AlertDialog(
            onDismissRequest = { showClearFavDialog = false },
            title = { Text("Xóa hết ảnh Dragon Ball đã lưu?") },
            text = { Text("Danh sách tim trong trang Dragon Ball 4K sẽ được dọn trống (ảnh bạn đã thêm vào Kho máy hoặc Thư viện vẫn giữ nguyên).") },
            confirmButton = {
                Button(
                    onClick = {
                        DragonBallFavoritesStore.clear(context)
                        favorites = emptyList()
                        showClearFavDialog = false
                        onShowMessage("Đã xóa danh sách yêu thích Dragon Ball!")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Xóa hết")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearFavDialog = false }) {
                    Text("Hủy")
                }
            }
        )
    }
}

@Composable
private fun DragonBallGridCard(
    item: DragonBallWallpaperItem,
    aspectRatio: Float,
    isFavorited: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val context = LocalContext.current
    val thumb by produceState<Bitmap?>(initialValue = null, key1 = item.id) {
        value = DragonBallImageCache.loadThumbnail(context, item)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(
                width = if (item.is4K) 1.5.dp else 1.dp,
                color = if (item.is4K) DbAccentGold.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
    ) {
        if (thumb != null) {
            Image(
                bitmap = thumb!!.asImageBitmap(),
                contentDescription = item.queryLabel,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = DbAccentGold)
            }
        }

        // Nhãn chất lượng góc trên trái
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(7.dp),
            shape = RoundedCornerShape(6.dp),
            color = if (item.is4K) ComposeColor(0xDD92400E) else ComposeColor(0xCC1E3A5F)
        ) {
            Text(
                text = when {
                    item.is4K -> "4K"
                    item.is28K -> "2.8K"
                    else -> "HD"
                },
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = ComposeColor.White
            )
        }

        // Nút tim lưu yêu thích góc trên phải
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(28.dp)
                .clip(CircleShape)
                .background(ComposeColor.Black.copy(alpha = 0.60f))
                .clickable(onClick = onToggleFavorite),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isFavorited) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = "Lưu yêu thích",
                tint = if (isFavorited) DbAccentGold else ComposeColor.White,
                modifier = Modifier.size(16.dp)
            )
        }

        // Dải tối mờ phía dưới hiện độ phân giải & lượt thích
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(ComposeColor.Transparent, ComposeColor.Black.copy(alpha = 0.80f))
                    )
                )
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.resolution.replace("x", "×"),
                    fontSize = 10.sp,
                    color = ComposeColor(0xFFF8FAFC),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                if (item.favorites > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Favorite,
                            contentDescription = null,
                            tint = ComposeColor(0xFFFCA5A5),
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = formatCompactCount(item.favorites),
                            fontSize = 10.sp,
                            color = ComposeColor(0xFFE2E8F0)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DragonBallDetailDialog(
    item: DragonBallWallpaperItem,
    isFavorited: Boolean,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit,
    onWallpaperUpdated: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val appConfig = remember { WallpaperConfigStore.load(context) }

    val thumbPreview by produceState<Bitmap?>(initialValue = null, key1 = "dlg_thumb_${item.id}") {
        value = DragonBallImageCache.loadThumbnail(context, item)
    }
    var crispPreview by remember(item.id) { mutableStateOf<Bitmap?>(null) }
    var isLoadingPreview by remember { mutableStateOf(false) }
    var isWorking by remember { mutableStateOf(false) }
    var workingLabel by remember { mutableStateOf("") }

    val shownBitmap = crispPreview ?: thumbPreview
    val previewAspect = if (item.width > 0 && item.height > 0) {
        (item.width.toFloat() / item.height.toFloat()).coerceIn(0.75f, 1.9f)
    } else {
        16f / 10f
    }

    AlertDialog(
        onDismissRequest = { if (!isWorking) onDismiss() },
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Dragon Ball ${if (item.is4K) "4K" else "HD"}",
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        if (isFavorited) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Yêu thích",
                        tint = if (isFavorited) DbAccentGold else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(previewAspect)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (shownBitmap != null) {
                        Image(
                            bitmap = shownBitmap.asImageBitmap(),
                            contentDescription = "Xem trước Dragon Ball",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), color = DbAccentGold)
                    }

                    if (crispPreview == null && !isLoadingPreview) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    isLoadingPreview = true
                                    scope.launch {
                                        crispPreview = DragonBallImageCache.loadCrispPreview(context, item)
                                        isLoadingPreview = false
                                        if (crispPreview == null) {
                                            onShowMessage("Chưa tải được bản nét gốc, thử lại sau nha!")
                                        }
                                    }
                                },
                            color = ComposeColor.Black.copy(alpha = 0.72f)
                        ) {
                            Text(
                                text = "Tải xem nét 4K",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontSize = 11.sp,
                                color = ComposeColor(0xFFFDE68A),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    } else if (isLoadingPreview) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = ComposeColor.Black.copy(alpha = 0.72f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp, color = DbAccentGold)
                                Spacer(Modifier.width(6.dp))
                                Text("Đang nạp nét...", fontSize = 11.sp, color = ComposeColor.White)
                            }
                        }
                    }
                }

                // Thông tin kỹ thuật của ảnh
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    InfoPill(item.resolution.replace("x", "×"))
                    InfoPill(item.orientationLabel)
                    val sizeLabel = formatBytes(item.fileSizeBytes)
                    if (sizeLabel.isNotBlank()) InfoPill(sizeLabel)
                    InfoPill(item.extension.uppercase(Locale.ROOT))
                    if (item.favorites > 0) InfoPill("♥ ${item.favorites}")
                }

                if (isWorking) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = DbAccentGold)
                        Spacer(Modifier.width(8.dp))
                        Text(workingLabel, style = MaterialTheme.typography.bodySmall)
                    }
                }

                // Nút đặt hình nền trực tiếp
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = !isWorking,
                        onClick = {
                            isWorking = true
                            workingLabel = "Đang tải & đặt Màn hình chính..."
                            scope.launch {
                                val res = DragonBallActions.applyWallpaper(context, item, WallpaperManager.FLAG_SYSTEM)
                                isWorking = false
                                onWallpaperUpdated()
                                onShowMessage(res.message)
                                if (res.success) onDismiss()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DbAccentOrange, contentColor = ComposeColor.White)
                    ) {
                        Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Đặt Màn hình chính (4K)", fontWeight = FontWeight.Bold)
                    }

                    Button(
                        enabled = !isWorking,
                        onClick = {
                            isWorking = true
                            workingLabel = "Đang tải & đặt Màn hình khóa..."
                            scope.launch {
                                val res = DragonBallActions.applyWallpaper(context, item, WallpaperManager.FLAG_LOCK)
                                isWorking = false
                                onWallpaperUpdated()
                                onShowMessage(res.message)
                                if (res.success) onDismiss()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        )
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Đặt Màn hình khóa", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        enabled = !isWorking,
                        onClick = {
                            isWorking = true
                            workingLabel = "Đang tải & đặt cả 2 màn hình..."
                            scope.launch {
                                val flags = WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                                val res = DragonBallActions.applyWallpaper(context, item, flags)
                                isWorking = false
                                onWallpaperUpdated()
                                onShowMessage(res.message)
                                if (res.success) onDismiss()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Đặt cho cả 2 màn hình")
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            enabled = !isWorking,
                            onClick = {
                                isWorking = true
                                workingLabel = "Đang lưu vào kho tự đổi..."
                                scope.launch {
                                    val res = DragonBallActions.addToAppPool(context, item, toLockPool = false)
                                    isWorking = false
                                    onWallpaperUpdated()
                                    onShowMessage(res.message)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("+ Kho Chính", fontSize = 12.sp, maxLines = 1)
                        }

                        if (appConfig.useSeparatePools && appConfig.applyMode == ApplyMode.DIFFERENT_HOME_AND_LOCK) {
                            OutlinedButton(
                                enabled = !isWorking,
                                onClick = {
                                    isWorking = true
                                    workingLabel = "Đang lưu vào kho Khóa..."
                                    scope.launch {
                                        val res = DragonBallActions.addToAppPool(context, item, toLockPool = true)
                                        isWorking = false
                                        onWallpaperUpdated()
                                        onShowMessage(res.message)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("+ Kho Khóa", fontSize = 12.sp, maxLines = 1)
                            }
                        } else {
                            OutlinedButton(
                                enabled = !isWorking,
                                onClick = {
                                    isWorking = true
                                    workingLabel = "Đang lưu về Thư viện máy..."
                                    scope.launch {
                                        val res = DragonBallActions.saveToDeviceGallery(context, item)
                                        isWorking = false
                                        onShowMessage(res.message)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Text("Lưu Thư viện", fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }

                    if (appConfig.useSeparatePools && appConfig.applyMode == ApplyMode.DIFFERENT_HOME_AND_LOCK) {
                        OutlinedButton(
                            enabled = !isWorking,
                            onClick = {
                                isWorking = true
                                workingLabel = "Đang lưu về Thư viện máy..."
                                scope.launch {
                                    val res = DragonBallActions.saveToDeviceGallery(context, item)
                                    isWorking = false
                                    onShowMessage(res.message)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Lưu vào Thư viện ảnh máy (Pictures/DragonBall4K)", fontSize = 12.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(enabled = !isWorking, onClick = onDismiss) {
                Text("Đóng")
            }
        }
    )
}

@Composable
private fun InfoPill(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun selectedTopicLabel(topic: DragonBallTopic, rawSearch: String): String {
    return if (rawSearch.isNotBlank()) rawSearch.trim().take(16) else topic.label
}

private fun generateRandomSeed(): String {
    val chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
    return buildString(6) {
        repeat(6) { append(chars[Random.nextInt(chars.length)]) }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return ""
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) {
        String.format(Locale.US, "%.1f MB", mb)
    } else {
        "${(bytes / 1024L).coerceAtLeast(1L)} KB"
    }
}

private fun formatCompactCount(n: Int): String {
    return if (n >= 1000) {
        String.format(Locale.US, "%.1fk", n / 1000.0)
    } else {
        n.toString()
    }
}

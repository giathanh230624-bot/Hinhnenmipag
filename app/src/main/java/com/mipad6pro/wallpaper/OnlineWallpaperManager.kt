package com.mipad6pro.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

// ==============================================================================
// 1. MÔ HÌNH DỮ LIỆU & LƯU TRỮ CẤU HÌNH ONLINE 4K / WI-FI
// ==============================================================================

enum class WallpaperSource(val title: String, val shortLabel: String) {
    LOCAL("Ảnh trong máy", "Trong máy"),
    WALLHAVEN_4K("Wallhaven 4K (Đa chủ đề)", "Wallhaven 4K"),
    BING_4K("Bing UHD 4K (Siêu ổn định)", "Bing 4K")
}

enum class OnlineResolution(val label: String, val wallhavenAtLeast: String) {
    QHD_2880("2.8K+ (2880×1800)", "2880x1800"),
    UHD_4K("4K UHD (3840×2160)", "3840x2160")
}

data class OnlineTopic(
    val id: String,
    val label: String,
    val query: String,
    val categories: String
)

val onlineTopicPresets = listOf(
    OnlineTopic("all", "Tất cả", "", "111"),
    OnlineTopic("nature", "Phong cảnh", "landscape nature", "100"),
    OnlineTopic("anime", "Anime", "", "010"),
    OnlineTopic("minimal", "Tối giản", "minimalism", "100"),
    OnlineTopic("space", "Không gian", "space galaxy nebula", "100"),
    OnlineTopic("night", "Đêm / Cyberpunk", "city night cyberpunk", "100"),
    OnlineTopic("car", "Siêu xe", "supercar", "100"),
    OnlineTopic("arch", "Kiến trúc", "architecture", "100")
)

data class OnlineWallpaperConfig(
    val source: WallpaperSource = WallpaperSource.LOCAL,
    val topicId: String = "nature",
    val customQuery: String = "",
    val resolution: OnlineResolution = OnlineResolution.UHD_4K,
    val onlyOnWifi: Boolean = true,
    val autoChangeOnWifiConnect: Boolean = true,
    val wifiCooldownMinutes: Long = 10L,
    val fallbackToBing: Boolean = true,
    val lastWifiTriggerMs: Long = 0L,
    val lastOnlineTitle: String = "",
    val recentUrls: List<String> = emptyList()
)

object OnlineWallpaperStore {
    private const val PREFS = "mipad6pro_online_prefs"
    private const val K_SOURCE = "source"
    private const val K_TOPIC = "topic_id"
    private const val K_QUERY = "custom_query"
    private const val K_RES = "resolution"
    private const val K_ONLY_WIFI = "only_on_wifi"
    private const val K_WIFI_AUTO = "auto_on_wifi_connect"
    private const val K_COOLDOWN = "wifi_cooldown_min"
    private const val K_FALLBACK = "fallback_bing"
    private const val K_LAST_TRIGGER = "last_wifi_trigger_ms"
    private const val K_LAST_TITLE = "last_online_title"
    private const val K_RECENT = "recent_urls_json"

    fun load(context: Context): OnlineWallpaperConfig {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val source = runCatching {
            WallpaperSource.valueOf(p.getString(K_SOURCE, WallpaperSource.LOCAL.name)!!)
        }.getOrDefault(WallpaperSource.LOCAL)
        val res = runCatching {
            OnlineResolution.valueOf(p.getString(K_RES, OnlineResolution.UHD_4K.name)!!)
        }.getOrDefault(OnlineResolution.UHD_4K)
        val recent = runCatching {
            val arr = JSONArray(p.getString(K_RECENT, "[]") ?: "[]")
            List(arr.length()) { arr.getString(it) }
        }.getOrDefault(emptyList())

        return OnlineWallpaperConfig(
            source = source,
            topicId = p.getString(K_TOPIC, "nature") ?: "nature",
            customQuery = p.getString(K_QUERY, "") ?: "",
            resolution = res,
            onlyOnWifi = p.getBoolean(K_ONLY_WIFI, true),
            autoChangeOnWifiConnect = p.getBoolean(K_WIFI_AUTO, true),
            wifiCooldownMinutes = p.getLong(K_COOLDOWN, 10L).coerceIn(1L, 1440L),
            fallbackToBing = p.getBoolean(K_FALLBACK, true),
            lastWifiTriggerMs = p.getLong(K_LAST_TRIGGER, 0L),
            lastOnlineTitle = p.getString(K_LAST_TITLE, "") ?: "",
            recentUrls = recent
        )
    }

    fun save(context: Context, cfg: OnlineWallpaperConfig) {
        val arr = JSONArray()
        cfg.recentUrls.takeLast(40).forEach { arr.put(it) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(K_SOURCE, cfg.source.name)
            .putString(K_TOPIC, cfg.topicId)
            .putString(K_QUERY, cfg.customQuery)
            .putString(K_RES, cfg.resolution.name)
            .putBoolean(K_ONLY_WIFI, cfg.onlyOnWifi)
            .putBoolean(K_WIFI_AUTO, cfg.autoChangeOnWifiConnect)
            .putLong(K_COOLDOWN, cfg.wifiCooldownMinutes.coerceIn(1L, 1440L))
            .putBoolean(K_FALLBACK, cfg.fallbackToBing)
            .putLong(K_LAST_TRIGGER, cfg.lastWifiTriggerMs)
            .putString(K_LAST_TITLE, cfg.lastOnlineTitle)
            .putString(K_RECENT, arr.toString())
            .apply()
    }
}

private data class RemoteWallpaperItem(
    val id: String,
    val imageUrl: String,
    val fallbackUrl: String?,
    val label: String
)

// ==============================================================================
// 2. THEO DÕI KẾT NỐI WI-FI & TỰ ĐỘNG KÍCH HOẠT ĐỔI HÌNH NỀN
// ==============================================================================

object WifiChangeMonitor {
    private const val WIFI_TRIGGER_WORK = "mipad6pro_wifi_connect_trigger"
    private val registered = AtomicBoolean(false)

    @Volatile
    private var wasDisconnected = false

    fun isConnectedToWifi(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        } catch (_: SecurityException) {
            false
        }
    }

    fun register(context: Context) {
        if (!registered.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        wasDisconnected = !isConnectedToWifi(appContext)
        try {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: run {
                    registered.set(false)
                    return
                }
            val request = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()

            cm.registerNetworkCallback(request, object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    if (!wasDisconnected) return
                    wasDisconnected = false
                    triggerIfEligible(appContext)
                }

                override fun onLost(network: Network) {
                    wasDisconnected = true
                }
            })
        } catch (_: Exception) {
            registered.set(false)
        }
    }

    private fun triggerIfEligible(context: Context) {
        val online = OnlineWallpaperStore.load(context)
        if (!online.autoChangeOnWifiConnect) return
        val now = System.currentTimeMillis()
        if (now - online.lastWifiTriggerMs < online.wifiCooldownMinutes * 60_000L) return

        OnlineWallpaperStore.save(context, online.copy(lastWifiTriggerMs = now))
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val req = OneTimeWorkRequestBuilder<OnlineWifiWallpaperWorker>()
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            WIFI_TRIGGER_WORK,
            ExistingWorkPolicy.REPLACE,
            req
        )
    }
}

class OnlineWifiWallpaperWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val online = OnlineWallpaperStore.load(applicationContext)
        if (!online.autoChangeOnWifiConnect) return Result.success()
        if (!WifiChangeMonitor.isConnectedToWifi(applicationContext)) return Result.success()

        return try {
            if (online.source != WallpaperSource.LOCAL) {
                OnlineWallpaperEngine.applyOnlineWallpapers(applicationContext, fromBackground = true)
            } else {
                MiPadWallpaperEngine.applyNextWallpaper(applicationContext)
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

// ==============================================================================
// 3. ENGINE TẢI ẢNH 4K (WALLHAVEN SFW + BING UHD) & CHỐNG ZOOM HYPEROS
// ==============================================================================

object OnlineWallpaperEngine {
    private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14; Mi Pad 6 Pro) MiPadWallpaperStudio/2.0"
    private const val MAX_IMAGE_BYTES = 25L * 1024L * 1024L
    private const val MAX_CACHED_FILES = 20

    fun buildNetworkConstraints(context: Context): Constraints {
        val online = OnlineWallpaperStore.load(context)
        val builder = Constraints.Builder()
        if (online.source != WallpaperSource.LOCAL && online.onlyOnWifi) {
            builder.setRequiredNetworkType(NetworkType.UNMETERED)
        } else if (online.source != WallpaperSource.LOCAL) {
            builder.setRequiredNetworkType(NetworkType.CONNECTED)
        }
        return builder.build()
    }

    suspend fun applyOnlineWallpapers(
        context: Context,
        fromBackground: Boolean = false
    ): ChangeResult = withContext(Dispatchers.IO) {
        val online = OnlineWallpaperStore.load(context)
        if (online.source == WallpaperSource.LOCAL) {
            return@withContext ChangeResult(false, "Đang chọn nguồn ảnh trong máy.")
        }
        if (fromBackground && online.onlyOnWifi && !WifiChangeMonitor.isConnectedToWifi(context)) {
            return@withContext ChangeResult(false, "Đang chờ kết nối Wi-Fi để tải hình nền 4K...")
        }

        val appConfig = WallpaperConfigStore.load(context)
        val (items, usedSourceLabel) = fetchCandidates(online, appConfig.scaleMode)
        if (items.isEmpty()) {
            return@withContext ChangeResult(
                false,
                "Không tải được danh sách ảnh 4K. Hãy kiểm tra Wi-Fi hoặc thử lại sau."
            )
        }

        val fresh = items.filterNot { online.recentUrls.contains(it.imageUrl) }
        val pool = (if (fresh.size >= 2) fresh else items).shuffled(Random(System.currentTimeMillis()))
        val homeItem = pool.first()
        val lockItem = pool.firstOrNull { it.imageUrl != homeItem.imageUrl } ?: homeItem

        val cacheDir = File(context.filesDir, "online_wallpapers").apply { mkdirs() }
        var homeOk = false
        var lockOk = false
        val appliedLabels = mutableListOf<String>()
        val usedUrls = mutableListOf<String>()

        when (appConfig.applyMode) {
            ApplyMode.HOME_ONLY -> {
                homeOk = downloadAndApply(context, homeItem, WallpaperManager.FLAG_SYSTEM, appConfig.scaleMode, cacheDir)
                if (homeOk) {
                    appliedLabels.add(homeItem.label)
                    usedUrls.add(homeItem.imageUrl)
                }
            }

            ApplyMode.LOCK_ONLY -> {
                lockOk = downloadAndApply(context, lockItem, WallpaperManager.FLAG_LOCK, appConfig.scaleMode, cacheDir)
                if (lockOk) {
                    appliedLabels.add(lockItem.label)
                    usedUrls.add(lockItem.imageUrl)
                }
            }

            ApplyMode.SAME_BOTH -> {
                val flags = WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                val bothOk = downloadAndApply(context, homeItem, flags, appConfig.scaleMode, cacheDir)
                homeOk = bothOk
                lockOk = bothOk
                if (bothOk) {
                    appliedLabels.add(homeItem.label)
                    usedUrls.add(homeItem.imageUrl)
                }
            }

            ApplyMode.DIFFERENT_HOME_AND_LOCK -> {
                homeOk = downloadAndApply(context, homeItem, WallpaperManager.FLAG_SYSTEM, appConfig.scaleMode, cacheDir)
                if (homeOk) {
                    appliedLabels.add("Chính: ${homeItem.label}")
                    usedUrls.add(homeItem.imageUrl)
                }
                lockOk = downloadAndApply(context, lockItem, WallpaperManager.FLAG_LOCK, appConfig.scaleMode, cacheDir)
                if (lockOk) {
                    appliedLabels.add("Khóa: ${lockItem.label}")
                    usedUrls.add(lockItem.imageUrl)
                }
            }
        }

        pruneCache(cacheDir)

        if (!homeOk && !lockOk) {
            return@withContext ChangeResult(false, "Tải file ảnh 4K thất bại. Vui lòng thử lại khi Wi-Fi ổn định.")
        }

        val lastTitle = "$usedSourceLabel • ${appliedLabels.joinToString(" | ")}"
        OnlineWallpaperStore.save(
            context,
            online.copy(
                lastOnlineTitle = lastTitle,
                recentUrls = (online.recentUrls + usedUrls).distinct().takeLast(40)
            )
        )
        WallpaperConfigStore.save(
            context,
            appConfig.copy(lastChangedTimestamp = System.currentTimeMillis())
        )
        ChangeResult(true, "Đã cập nhật ảnh 4K ($usedSourceLabel)!")
    }

    private fun fetchCandidates(
        online: OnlineWallpaperConfig,
        scaleMode: ScaleMode
    ): Pair<List<RemoteWallpaperItem>, String> {
        if (online.source == WallpaperSource.WALLHAVEN_4K) {
            val fromWallhaven = fetchWallhaven(online, scaleMode)
            if (fromWallhaven.isNotEmpty()) {
                return fromWallhaven to "Wallhaven 4K"
            }
            if (online.fallbackToBing) {
                val fromBing = fetchBingUhd()
                if (fromBing.isNotEmpty()) {
                    return fromBing to "Bing 4K (dự phòng)"
                }
            }
            return emptyList<RemoteWallpaperItem>() to "Wallhaven 4K"
        }
        return fetchBingUhd() to "Bing 4K"
    }

    private fun fetchWallhaven(
        online: OnlineWallpaperConfig,
        scaleMode: ScaleMode
    ): List<RemoteWallpaperItem> {
        val topic = onlineTopicPresets.firstOrNull { it.id == online.topicId } ?: onlineTopicPresets.first()
        val rawQuery = if (online.customQuery.isNotBlank()) online.customQuery.trim() else topic.query
        val encodedQ = if (rawQuery.isNotBlank()) "&q=${URLEncoder.encode(rawQuery, "UTF-8")}" else ""
        val ratioParam = when (scaleMode) {
            ScaleMode.MIPAD_LANDSCAPE_CROP -> "&ratios=16x10,16x9"
            ScaleMode.MIPAD_PORTRAIT_CROP -> "&ratios=10x16,9x16"
            else -> ""
        }
        val categories = if (online.customQuery.isNotBlank()) "111" else topic.categories
        val page = Random.nextInt(1, 4)

        val primaryUrl = "https://wallhaven.cc/api/v1/search?purity=100&categories=$categories" +
            "&sorting=toplist&topRange=1M&atleast=${online.resolution.wallhavenAtLeast}" +
            "$ratioParam$encodedQ&page=$page"

        val primaryItems = parseWallhavenJson(fetchText(primaryUrl))
        if (primaryItems.isNotEmpty()) return primaryItems

        // Thử lại trang 1 và nới lỏng tỷ lệ/độ phân giải nếu từ khóa hiếm
        val relaxedUrl = "https://wallhaven.cc/api/v1/search?purity=100&categories=$categories" +
            "&sorting=toplist&topRange=6M&atleast=2560x1440$encodedQ&page=1"
        return parseWallhavenJson(fetchText(relaxedUrl))
    }

    private fun parseWallhavenJson(jsonText: String?): List<RemoteWallpaperItem> {
        if (jsonText.isNullOrBlank()) return emptyList()
        return try {
            val data = JSONObject(jsonText).optJSONArray("data") ?: return emptyList()
            val list = mutableListOf<RemoteWallpaperItem>()
            for (i in 0 until data.length()) {
                val obj = data.optJSONObject(i) ?: continue
                val path = obj.optString("path", "")
                if (!path.startsWith("https://")) continue
                val id = obj.optString("id", "wh_$i")
                val res = obj.optString("resolution", "4K")
                list.add(RemoteWallpaperItem(id, path, null, res))
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun fetchBingUhd(): List<RemoteWallpaperItem> {
        val urls = listOf(
            "https://www.bing.com/HPImageArchive.aspx?format=js&idx=0&n=8&mkt=en-US",
            "https://www.bing.com/HPImageArchive.aspx?format=js&idx=8&n=8&mkt=en-US",
            "https://www.bing.com/HPImageArchive.aspx?format=js&idx=0&n=8&mkt=ja-JP"
        )
        val result = linkedMapOf<String, RemoteWallpaperItem>()
        for (api in urls) {
            val body = fetchText(api) ?: continue
            try {
                val images = JSONObject(body).optJSONArray("images") ?: continue
                for (i in 0 until images.length()) {
                    val obj = images.optJSONObject(i) ?: continue
                    val urlBase = obj.optString("urlbase", "")
                    if (urlBase.isBlank()) continue
                    val uhdUrl = "https://www.bing.com${urlBase}_UHD.jpg"
                    val normalRel = obj.optString("url", "")
                    val fallbackUrl = if (normalRel.isNotBlank()) "https://www.bing.com$normalRel" else null
                    val rawTitle = obj.optString("title", "Bing UHD")
                    val shortTitle = rawTitle.take(36)
                    result[uhdUrl] = RemoteWallpaperItem(
                        id = urlBase.hashCode().toString(),
                        imageUrl = uhdUrl,
                        fallbackUrl = fallbackUrl,
                        label = shortTitle
                    )
                }
            } catch (_: Exception) {
                // Bỏ qua nếu 1 feed lỗi
            }
        }
        return result.values.toList()
    }

    private fun downloadAndApply(
        context: Context,
        item: RemoteWallpaperItem,
        flags: Int,
        scaleMode: ScaleMode,
        cacheDir: File
    ): Boolean {
        val targetFile = File(cacheDir, "wp_${item.id.filter { it.isLetterOrDigit() }}_${System.currentTimeMillis()}.jpg")
        val downloaded = downloadFile(item.imageUrl, targetFile) ||
            (item.fallbackUrl != null && downloadFile(item.fallbackUrl, targetFile))
        if (!downloaded) {
            targetFile.delete()
            return false
        }

        var raw: Bitmap? = null
        var rendered: Bitmap? = null
        return try {
            val targetW = when (scaleMode) {
                ScaleMode.MIPAD_PORTRAIT_CROP -> MiPad6ProProfile.PORTRAIT_WIDTH
                ScaleMode.MIPAD_SMART_BLUR_SQUARE -> MiPad6ProProfile.SQUARE_SIZE
                else -> MiPad6ProProfile.LANDSCAPE_WIDTH
            }
            val targetH = when (scaleMode) {
                ScaleMode.MIPAD_PORTRAIT_CROP -> MiPad6ProProfile.PORTRAIT_HEIGHT
                ScaleMode.MIPAD_SMART_BLUR_SQUARE -> MiPad6ProProfile.SQUARE_SIZE
                else -> MiPad6ProProfile.LANDSCAPE_HEIGHT
            }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(targetFile.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false

            val opts = BitmapFactory.Options().apply {
                inSampleSize = ThumbnailCache.calculateInSampleSize(bounds.outWidth, bounds.outHeight, targetW, targetH)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            raw = BitmapFactory.decodeFile(targetFile.absolutePath, opts) ?: return false
            rendered = renderBitmap(raw, targetW, targetH, scaleMode)

                      LiveWallpaperBridge.applyOrSyncWallpaper(
              context = context,
              rawBitmap = raw,
              processedBitmap = rendered,
              flags = flags,
              targetW = targetW,
              targetH = targetH
          )
                      
        } catch (_: Exception) {
            false
        } finally {
            if (rendered != null && rendered !== raw) rendered.recycle()
            raw?.recycle()
        }
    }

    private fun renderBitmap(source: Bitmap, targetW: Int, targetH: Int, scaleMode: ScaleMode): Bitmap {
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
            canvas.drawBitmap(small, Matrix().apply { setScale(targetW.toFloat() / bw, targetH.toFloat() / bh) }, paint)
            canvas.drawColor(Color.argb(75, 8, 12, 20))
        } finally {
            small.recycle()
        }
    }

    private fun openWithRedirects(urlStr: String, acceptHeader: String): HttpURLConnection? {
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

    private fun fetchText(urlStr: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = openWithRedirects(urlStr, "application/json") ?: return null
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun downloadFile(urlStr: String, outFile: File): Boolean {
        var conn: HttpURLConnection? = null
        return try {
            conn = openWithRedirects(urlStr, "image/*") ?: return false
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return false
            val declaredLen = conn.contentLengthLong
            if (declaredLen > MAX_IMAGE_BYTES) return false

            var total = 0L
            conn.inputStream.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_IMAGE_BYTES) return false
                        output.write(buf, 0, read)
                    }
                }
            }
            total > 8192L
        } catch (_: Exception) {
            outFile.delete()
            false
        } finally {
            conn?.disconnect()
        }
    }

    private fun pruneCache(cacheDir: File) {
        val files = cacheDir.listFiles()?.sortedByDescending { it.lastModified() } ?: return
        files.drop(MAX_CACHED_FILES).forEach { runCatching { it.delete() } }
    }
}

// ==============================================================================
// 4. GIAO DIỆN THẺ CÀI ĐẶT KHO 4K & WI-FI (JETPACK COMPOSE)
// ==============================================================================

@Composable
fun OnlineWallpaperSettingsCard(
    onScheduleChanged: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var onlineCfg by remember { mutableStateOf(OnlineWallpaperStore.load(context)) }
    var queryInput by remember { mutableStateOf(onlineCfg.customQuery) }
    var isFetching by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("") }
    val onWifiNow = remember { WifiChangeMonitor.isConnectedToWifi(context) }

    fun updateOnline(resync: Boolean = false, transform: (OnlineWallpaperConfig) -> OnlineWallpaperConfig) {
        val next = transform(onlineCfg)
        onlineCfg = next
        OnlineWallpaperStore.save(context, next)
        if (resync) onScheduleChanged()
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Kho 4K Online & Tự đổi Wi-Fi",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (onWifiNow) ComposeColor(0xFF065F46) else ComposeColor(0xFF475569)
                ) {
                    Text(
                        text = if (onWifiNow) "Wi-Fi OK" else "Chưa Wi-Fi",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        fontSize = 11.sp,
                        color = ComposeColor.White
                    )
                }
            }

            // Chọn nguồn hình nền: Trong máy / Wallhaven 4K / Bing 4K
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WallpaperSource.entries.forEach { src ->
                    FilterChip(
                        selected = onlineCfg.source == src,
                        onClick = { updateOnline(resync = true) { it.copy(source = src) } },
                        label = { Text(src.shortLabel) }
                    )
                }
            }

            if (onlineCfg.source == WallpaperSource.WALLHAVEN_4K) {
                Text(
                    text = "Chủ đề 4K (miễn phí, lọc SFW không cần API key):",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    onlineTopicPresets.forEach { t ->
                        FilterChip(
                            selected = onlineCfg.topicId == t.id && onlineCfg.customQuery.isBlank(),
                            onClick = {
                                queryInput = ""
                                updateOnline { it.copy(topicId = t.id, customQuery = "") }
                            },
                            label = { Text(t.label, fontSize = 12.sp) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = queryInput,
                        onValueChange = { queryInput = it.take(40) },
                        label = { Text("Từ khóa tiếng Anh (tùy chọn)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Button(
                        onClick = { updateOnline { it.copy(customQuery = queryInput.trim()) } },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        Text("Lưu")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OnlineResolution.entries.forEach { res ->
                        FilterChip(
                            selected = onlineCfg.resolution == res,
                            onClick = { updateOnline { it.copy(resolution = res) } },
                            label = { Text(res.label, fontSize = 12.sp) }
                        )
                    }
                }
            }

            if (onlineCfg.source != WallpaperSource.LOCAL) {
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = "Chỉ tải ảnh 4K khi dùng Wi-Fi",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Tiết kiệm 4G/5G khi chạy lịch đổi tự động ngầm.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = onlineCfg.onlyOnWifi,
                        onCheckedChange = { checked ->
                            updateOnline(resync = true) { it.copy(onlyOnWifi = checked) }
                        }
                    )
                }

                if (onlineCfg.source == WallpaperSource.WALLHAVEN_4K) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Tự chuyển sang Bing 4K nếu Wallhaven bận",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = onlineCfg.fallbackToBing,
                            onCheckedChange = { checked ->
                                updateOnline { it.copy(fallbackToBing = checked) }
                            }
                        )
                    }
                }
            }

            // Tự động đổi ngay khi kết nối Wi-Fi (hoạt động cho cả Online 4K & ảnh trong máy)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "Tự đổi ngay khi vừa kết nối Wi-Fi",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Tự giãn cách tối thiểu ${onlineCfg.wifiCooldownMinutes} phút chống nhảy liên tục.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = onlineCfg.autoChangeOnWifiConnect,
                    onCheckedChange = { checked ->
                        if (checked) WifiChangeMonitor.register(context.applicationContext)
                        updateOnline { it.copy(autoChangeOnWifiConnect = checked) }
                    }
                )
            }

            if (onlineCfg.autoChangeOnWifiConnect) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5L to "5p", 10L to "10p", 30L to "30p", 60L to "1 giờ").forEach { (m, label) ->
                        FilterChip(
                            selected = onlineCfg.wifiCooldownMinutes == m,
                            onClick = { updateOnline { it.copy(wifiCooldownMinutes = m) } },
                            label = { Text("Nghỉ $label", fontSize = 11.sp) }
                        )
                    }
                }
            }

            if (onlineCfg.source != WallpaperSource.LOCAL) {
                Button(
                    onClick = {
                        scope.launch {
                            isFetching = true
                            statusText = "Đang tải ảnh 4K..."
                            val res = OnlineWallpaperEngine.applyOnlineWallpapers(context, fromBackground = false)
                            onlineCfg = OnlineWallpaperStore.load(context)
                            statusText = res.message
                            isFetching = false
                        }
                    },
                    enabled = !isFetching,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isFetching) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Đang tải ảnh 4K...")
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Tải & đổi ảnh 4K ngay", fontWeight = FontWeight.Bold)
                    }
                }

                if (statusText.isNotBlank() || onlineCfg.lastOnlineTitle.isNotBlank()) {
                    Text(
                        text = if (statusText.isNotBlank()) statusText else "Gần nhất: ${onlineCfg.lastOnlineTitle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

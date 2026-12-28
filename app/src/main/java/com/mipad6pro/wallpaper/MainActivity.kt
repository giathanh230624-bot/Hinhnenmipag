/**
 * ==============================================================================
 * MI PAD 6 PRO AUTO WALLPAPER STUDIO (ANDROID KOTLIN + JETPACK COMPOSE)
 * ==============================================================================
 * Tối ưu riêng cho Xiaomi Mi Pad 6 Pro (Màn hình 11" 2880x1800, 16:10, HyperOS/MIUI)
 *
 * HƯỚNG DẪN BUILD THÀNH FILE .APK TRÊN ANDROID STUDIO:
 * 1. Mở Android Studio -> New Project -> chọn "Empty Activity" (Jetpack Compose).
 *    - Package name: com.mipad6pro.wallpaper
 *    - Minimum SDK: API 26 (Android 8.0) trở lên (Mi Pad 6 Pro chạy Android 13/14+).
 *
 * 2. Mở file `app/build.gradle.kts`, đảm bảo trong khối `dependencies { ... }` có:
 *    implementation("androidx.core:core-ktx:1.13.1")
 *    implementation("androidx.lifecycle:lifecycle-runtime-ktx:1.8.4")
 *    implementation("androidx.activity:activity-compose:1.9.1")
 *    implementation(platform("androidx.compose:compose-bom:2024.08.00"))
 *    implementation("androidx.compose.ui:ui")
 *    implementation("androidx.compose.ui:ui-graphics")
 *    implementation("androidx.compose.material3:material3")
 *    implementation("androidx.work:work-runtime-ktx:2.9.1")
 
 *
 * 3. Mở file `app/src/main/AndroidManifest.xml`, thêm các quyền sau trước thẻ <application>:
 *    <uses-permission android:name="android.permission.SET_WALLPAPER" />
 *    <uses-permission android:name="android.permission.SET_WALLPAPER_HINTS" />
 *    <uses-permission android:name="android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" />
 *    <uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
 *
 * 4. Thay thế toàn bộ nội dung file `MainActivity.kt` bằng mã nguồn dưới đây.
 * 5. Chọn menu Build -> Build Bundle(s) / APK(s) -> Build APK(s) để xuất file .apk
 *    và cài trực tiếp lên Xiaomi Mi Pad 6 Pro.
 *
 * LƯU Ý QUAN TRỌNG CHO XIAOMI HYPEROS / MIUI:
 * - Để đổi được ảnh Màn hình khóa (Lock Screen), hãy tắt tính năng "Băng chuyền hình nền"
 *   (Wallpaper Carousel / Glance) trong Cài đặt của máy và dùng chủ đề mặc định.
 * - Nhấn nút "Tối ưu HyperOS" ngay trong app để cấp quyền chạy ngầm không hạn chế pin.
 * ==============================================================================
 */

package com.mipad6pro.wallpaper

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.util.LruCache
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

// ==============================================================================
// 1. CẤU HÌNH THÔNG SỐ & MÔ HÌNH DỮ LIỆU (DATA MODELS)
// ==============================================================================

/**
 * Hằng số độ phân giải chuẩn của Xiaomi Mi Pad 6 Pro (2.8K, tỷ lệ 16:10)
 */
object MiPad6ProProfile {
    const val LANDSCAPE_WIDTH = 2880
    const val LANDSCAPE_HEIGHT = 1800
    const val PORTRAIT_WIDTH = 1800
    const val PORTRAIT_HEIGHT = 2880
    const val SQUARE_SIZE = 2880 // Khung vuông chống zoom khi xoay ngang/dọc trên HyperOS
    const val SAFE_ZONE_SIZE = 1800 // Vùng an toàn hiển thị trọn vẹn ở cả 2 chiều xoay
}   
/**
 * Chế độ áp dụng hình nền cho Màn hình chính & Màn hình khóa
 */
enum class ApplyMode(val title: String, val subtitle: String) {
    DIFFERENT_HOME_AND_LOCK(
        "2 ảnh khác nhau",
        "Màn hình chính & Màn hình khóa tự đổi 2 ảnh riêng biệt"
    ),
    SAME_BOTH(
        "Cùng 1 ảnh",
        "Đặt giống nhau cho cả Màn hình chính và Màn hình khóa"
    ),
    HOME_ONLY(
        "Chỉ Màn hình chính",
        "Giữ nguyên Màn hình khóa, chỉ đổi Màn hình chính"
    ),
    LOCK_ONLY(
        "Chỉ Màn hình khóa",
        "Giữ nguyên Màn hình chính, chỉ đổi Màn hình khóa"
    )
}

/**
 * Chế độ căn chỉnh ảnh tối ưu cho màn hình 11" tỷ lệ 16:10 của Mi Pad 6 Pro
 */
enum class ScaleMode(val title: String, val description: String) {
    MIPAD_SMART_BLUR_SQUARE(
        "Xoay tự do 2880×2880 (Nền mờ chống zoom)",
        "Khuyên dùng: giữ trọn 100% ảnh ở cả chiều ngang lẫn dọc, không bị zoom lệch"
    ),
    MIPAD_SMART_BLUR_LANDSCAPE(
        "Ngang 2.8K (Nền mờ thông minh)",
        "Ảnh ngang tràn viền 100%; ảnh dọc tự giữ nguyên giữa nền mờ, không cắt đầu/chân"
    ),
    MIPAD_LANDSCAPE_CROP(
        "Ngang 2.8K (Lấp đầy)",
        "Cắt vừa khít 2880×1800 (16:10), sắc nét, không viền đen"
    ),
    MIPAD_FIT_DARK_BG(
        "Giữ nguyên ảnh (Nền tối)",
        "Hiển thị trọn vẹn ảnh dọc/ngang trên nền tối 2880×1800"
    ),
    MIPAD_PORTRAIT_CROP(
        "Dọc 2.8K (1800×2880)",
        "Tối ưu nếu bạn chủ yếu cầm Mi Pad 6 Pro theo chiều dọc"
    )
}

/**
 * Trạng thái cấu hình tổng thể của ứng dụng
 */
data class WallpaperConfig(
    val homeWallpapers: List<String> = emptyList(), // Dùng làm kho chung hoặc kho Màn hình chính
    val lockWallpapers: List<String> = emptyList(), // Dùng khi bật tách riêng kho Màn hình khóa
    val applyMode: ApplyMode = ApplyMode.DIFFERENT_HOME_AND_LOCK,
    val useSeparatePools: Boolean = false,
    val intervalMinutes: Long = 30L,
    val isAutoEnabled: Boolean = false,
    val isRandomOrder: Boolean = true,
    val scaleMode: ScaleMode = ScaleMode.MIPAD_SMART_BLUR_SQUARE,
    val lastHomeIndex: Int = -1,
    val lastLockIndex: Int = -1,
    val currentHomeUri: String? = null,
    val currentLockUri: String? = null,
    val lastChangedTimestamp: Long = 0L
)

/**
 * Kết quả trả về sau mỗi lần đổi hình nền
 */
data class ChangeResult(
    val success: Boolean,
    val message: String,
    val appliedHomeUri: String? = null,
    val appliedLockUri: String? = null
)

// ==============================================================================
// 2. LƯU TRỮ CẤU HÌNH BỀN VỮNG (SHARED PREFERENCES + JSON)
// ==============================================================================

/**
 * Lưu và đọc danh sách hình nền không giới hạn cùng toàn bộ cài đặt.
 * Sử dụng org.json tích hợp sẵn trong Android SDK để không phụ thuộc thư viện ngoài.
 */
object WallpaperConfigStore {
    private const val PREFS_NAME = "mipad6pro_wallpaper_prefs"
    private const val KEY_HOME_LIST = "home_wallpapers_json"
    private const val KEY_LOCK_LIST = "lock_wallpapers_json"
    private const val KEY_APPLY_MODE = "apply_mode"
    private const val KEY_SEPARATE_POOLS = "use_separate_pools"
    private const val KEY_INTERVAL_MIN = "interval_minutes"
    private const val KEY_AUTO_ENABLED = "auto_enabled"
    private const val KEY_RANDOM_ORDER = "random_order"
    private const val KEY_SCALE_MODE = "scale_mode"
    private const val KEY_LAST_HOME_IDX = "last_home_index"
    private const val KEY_LAST_LOCK_IDX = "last_lock_index"
    private const val KEY_CURRENT_HOME_URI = "current_home_uri"
    private const val KEY_CURRENT_LOCK_URI = "current_lock_uri"
    private const val KEY_LAST_CHANGED_TS = "last_changed_timestamp"

    fun load(context: Context): WallpaperConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val applyMode = runCatching {
            ApplyMode.valueOf(
                prefs.getString(KEY_APPLY_MODE, ApplyMode.DIFFERENT_HOME_AND_LOCK.name)!!
            )
        }.getOrDefault(ApplyMode.DIFFERENT_HOME_AND_LOCK)

        val scaleMode = runCatching {
            ScaleMode.valueOf(
                prefs.getString(KEY_SCALE_MODE, ScaleMode.MIPAD_SMART_BLUR_SQUARE.name)!!
            )
        }.getOrDefault(ScaleMode.MIPAD_SMART_BLUR_SQUARE)

        return WallpaperConfig(
            homeWallpapers = parseJsonList(prefs.getString(KEY_HOME_LIST, "[]")),
            lockWallpapers = parseJsonList(prefs.getString(KEY_LOCK_LIST, "[]")),
            applyMode = applyMode,
            useSeparatePools = prefs.getBoolean(KEY_SEPARATE_POOLS, false),
            intervalMinutes = prefs.getLong(KEY_INTERVAL_MIN, 30L).coerceIn(1L, 10080L),
            isAutoEnabled = prefs.getBoolean(KEY_AUTO_ENABLED, false),
            isRandomOrder = prefs.getBoolean(KEY_RANDOM_ORDER, true),
            scaleMode = scaleMode,
            lastHomeIndex = prefs.getInt(KEY_LAST_HOME_IDX, -1),
            lastLockIndex = prefs.getInt(KEY_LAST_LOCK_IDX, -1),
            currentHomeUri = prefs.getString(KEY_CURRENT_HOME_URI, null),
            currentLockUri = prefs.getString(KEY_CURRENT_LOCK_URI, null),
            lastChangedTimestamp = prefs.getLong(KEY_LAST_CHANGED_TS, 0L)
        )
    }

    fun save(context: Context, config: WallpaperConfig) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_HOME_LIST, toJsonList(config.homeWallpapers))
            .putString(KEY_LOCK_LIST, toJsonList(config.lockWallpapers))
            .putString(KEY_APPLY_MODE, config.applyMode.name)
            .putBoolean(KEY_SEPARATE_POOLS, config.useSeparatePools)
            .putLong(KEY_INTERVAL_MIN, config.intervalMinutes.coerceIn(1L, 10080L))
            .putBoolean(KEY_AUTO_ENABLED, config.isAutoEnabled)
            .putBoolean(KEY_RANDOM_ORDER, config.isRandomOrder)
            .putString(KEY_SCALE_MODE, config.scaleMode.name)
            .putInt(KEY_LAST_HOME_IDX, config.lastHomeIndex)
            .putInt(KEY_LAST_LOCK_IDX, config.lastLockIndex)
            .putString(KEY_CURRENT_HOME_URI, config.currentHomeUri)
            .putString(KEY_CURRENT_LOCK_URI, config.currentLockUri)
            .putLong(KEY_LAST_CHANGED_TS, config.lastChangedTimestamp)
            .apply()
    }

    private fun parseJsonList(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            List(array.length()) { idx -> array.getString(idx) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun toJsonList(list: List<String>): String {
        val array = JSONArray()
        list.forEach { array.put(it) }
        return array.toString()
    }
}

// ==============================================================================
// 3. BỘ XỬ LÝ ẢNH & ĐỔI HÌNH NỀN TỐI ƯU CHO MI PAD 6 PRO (ENGINE)
// ==============================================================================

/**
 * Bộ nhớ đệm ảnh thu nhỏ (Thumbnail LRU Cache) để hiển thị hàng trăm hình nền mượt mà 144Hz
 * trên Mi Pad 6 Pro mà không gây giật lag hay tràn RAM.
 */
object ThumbnailCache {
    private val maxKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt()
    private val cacheSizeKb = (maxKb / 8).coerceIn(8192, 65536) // Tối đa 64MB cache

    private val cache = object : LruCache<String, Bitmap>(cacheSizeKb) {
        override fun sizeOf(key: String, bitmap: Bitmap): Int = bitmap.byteCount / 1024
    }

    suspend fun loadThumbnail(context: Context, uriString: String, reqSize: Int = 360): Bitmap? {
        cache.get(uriString)?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                val uri = Uri.parse(uriString)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

                val opts = BitmapFactory.Options().apply {
                    inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqSize, reqSize)
                    inPreferredConfig = Bitmap.Config.RGB_565 // Tiết kiệm 50% RAM cho thumbnail
                }
                val decoded = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                }
                if (decoded != null) {
                    cache.put(uriString, decoded)
                }
                decoded
            } catch (_: Exception) {
                null
            }
        }
    }

    fun calculateInSampleSize(rawW: Int, rawH: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (rawH > reqH || rawW > reqW) {
            val halfH = rawH / 2
            val halfW = rawW / 2
            while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}

/**
 * Core Engine: Chọn ảnh, xử lý tỷ lệ 2880×1800 và đặt hình nền qua WallpaperManager.
 */
object MiPadWallpaperEngine {

    /**
     * Tự động chọn hình nền tiếp theo dựa trên chế độ hiện tại và áp dụng ngay.
     */
        suspend fun applyNextWallpaper(
        context: Context,
        fromBackground: Boolean = false
    ): ChangeResult = withContext(Dispatchers.IO) {
        val onlineSettings = OnlineWallpaperStore.load(context)
        if (onlineSettings.source != WallpaperSource.LOCAL) {
            return@withContext OnlineWallpaperEngine.applyOnlineWallpapers(context, fromBackground)
        }
        val config = WallpaperConfigStore.load(context)
        val homePool = config.homeWallpapers
        val lockPool = if (config.useSeparatePools) config.lockWallpapers else config.homeWallpapers
      when (config.applyMode) {
            ApplyMode.HOME_ONLY -> {
                if (homePool.isEmpty()) {
                    return@withContext ChangeResult(false, "Chưa có hình nền nào trong kho ảnh!")
                }
                val (idx, uri) = pickNext(homePool, config.lastHomeIndex, config.isRandomOrder, null)
                val ok = setSingleWallpaper(context, uri, WallpaperManager.FLAG_SYSTEM, config.scaleMode)
                if (!ok) return@withContext ChangeResult(false, "Không thể đọc hoặc đặt ảnh Màn hình chính.")

                WallpaperConfigStore.save(
                    context,
                    config.copy(
                        lastHomeIndex = idx,
                        currentHomeUri = uri,
                        lastChangedTimestamp = System.currentTimeMillis()
                    )
                )
                ChangeResult(true, "Đã đổi Màn hình chính thành công!", appliedHomeUri = uri)
            }

            ApplyMode.LOCK_ONLY -> {
                if (lockPool.isEmpty()) {
                    return@withContext ChangeResult(false, "Chưa có hình nền nào cho Màn hình khóa!")
                }
                val (idx, uri) = pickNext(lockPool, config.lastLockIndex, config.isRandomOrder, null)
                val ok = setSingleWallpaper(context, uri, WallpaperManager.FLAG_LOCK, config.scaleMode)
                if (!ok) return@withContext ChangeResult(false, "Không thể đặt ảnh Màn hình khóa (hãy kiểm tra Băng chuyền hình nền HyperOS).")

                WallpaperConfigStore.save(
                    context,
                    config.copy(
                        lastLockIndex = idx,
                        currentLockUri = uri,
                        lastChangedTimestamp = System.currentTimeMillis()
                    )
                )
                ChangeResult(true, "Đã đổi Màn hình khóa thành công!", appliedLockUri = uri)
            }

            ApplyMode.SAME_BOTH -> {
                if (homePool.isEmpty()) {
                    return@withContext ChangeResult(false, "Chưa có hình nền nào trong kho ảnh!")
                }
                val (idx, uri) = pickNext(homePool, config.lastHomeIndex, config.isRandomOrder, null)
                val flags = WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                val ok = setSingleWallpaper(context, uri, flags, config.scaleMode)
                if (!ok) return@withContext ChangeResult(false, "Lỗi khi áp dụng hình nền cho cả hai màn hình.")

                WallpaperConfigStore.save(
                    context,
                    config.copy(
                        lastHomeIndex = idx,
                        lastLockIndex = idx,
                        currentHomeUri = uri,
                        currentLockUri = uri,
                        lastChangedTimestamp = System.currentTimeMillis()
                    )
                )
                ChangeResult(
                    true,
                    "Đã đặt cùng 1 ảnh cho Màn hình chính & Màn hình khóa!",
                    appliedHomeUri = uri,
                    appliedLockUri = uri
                )
            }

            ApplyMode.DIFFERENT_HOME_AND_LOCK -> {
                if (homePool.isEmpty() && lockPool.isEmpty()) {
                    return@withContext ChangeResult(false, "Vui lòng thêm ít nhất 2 hình nền để đổi riêng biệt!")
                }

                // Chọn ảnh cho Màn hình chính
                val homeChoice = if (homePool.isNotEmpty()) {
                    pickNext(homePool, config.lastHomeIndex, config.isRandomOrder, null)
                } else null

                // Chọn ảnh cho Màn hình khóa - ĐẢM BẢO KHÁC ẢNH MÀN HÌNH CHÍNH nếu kho có >= 2 ảnh
                val excludeForLock = if (!config.useSeparatePools && lockPool.size > 1) {
                    homeChoice?.second
                } else {
                    null
                }
                val lockChoice = if (lockPool.isNotEmpty()) {
                    pickNext(lockPool, config.lastLockIndex, config.isRandomOrder, excludeForLock)
                } else null

                val homeOk = if (homeChoice != null) {
                    setSingleWallpaper(context, homeChoice.second, WallpaperManager.FLAG_SYSTEM, config.scaleMode)
                } else false

                val lockOk = if (lockChoice != null) {
                    setSingleWallpaper(context, lockChoice.second, WallpaperManager.FLAG_LOCK, config.scaleMode)
                } else false

                if (!homeOk && !lockOk) {
                    return@withContext ChangeResult(false, "Không thể áp dụng hình nền. Hãy kiểm tra quyền truy cập tệp.")
                }

                WallpaperConfigStore.save(
                    context,
                    config.copy(
                        lastHomeIndex = homeChoice?.first ?: config.lastHomeIndex,
                        lastLockIndex = lockChoice?.first ?: config.lastLockIndex,
                        currentHomeUri = if (homeOk) homeChoice?.second else config.currentHomeUri,
                        currentLockUri = if (lockOk) lockChoice?.second else config.currentLockUri,
                        lastChangedTimestamp = System.currentTimeMillis()
                    )
                )

                val summary = when {
                    homeOk && lockOk -> "Đã đổi 2 ảnh khác nhau cho Chính & Khóa!"
                    homeOk -> "Đã đổi Màn hình chính (Kho Màn hình khóa đang trống)."
                    else -> "Đã đổi Màn hình khóa (Kho Màn hình chính đang trống)."
                }
                ChangeResult(
                    true,
                    summary,
                    appliedHomeUri = if (homeOk) homeChoice?.second else null,
                    appliedLockUri = if (lockOk) lockChoice?.second else null
                )
            }
        }
    }

    /**
     * Đặt thủ công một bức ảnh cụ thể khi người dùng nhấn vào ảnh trong bộ sưu tập.
     */
    suspend fun applySpecificWallpaper(
        context: Context,
        uriString: String,
        targetFlags: Int
    ): ChangeResult = withContext(Dispatchers.IO) {
        val config = WallpaperConfigStore.load(context)
        val ok = setSingleWallpaper(context, uriString, targetFlags, config.scaleMode)
        if (!ok) {
            return@withContext ChangeResult(false, "Không thể tải bức ảnh này (tệp có thể đã bị xóa).")
        }

        val updated = config.copy(
            currentHomeUri = if ((targetFlags and WallpaperManager.FLAG_SYSTEM) != 0) uriString else config.currentHomeUri,
            currentLockUri = if ((targetFlags and WallpaperManager.FLAG_LOCK) != 0) uriString else config.currentLockUri,
            lastChangedTimestamp = System.currentTimeMillis()
        )
        WallpaperConfigStore.save(context, updated)

        val label = when (targetFlags) {
            WallpaperManager.FLAG_SYSTEM -> "Màn hình chính"
            WallpaperManager.FLAG_LOCK -> "Màn hình khóa"
            else -> "cả 2 màn hình"
        }
        ChangeResult(true, "Đã áp dụng ảnh cho $label!")
    }

    /**
     * Thuật toán chọn ảnh tiếp theo:
     * - Hỗ trợ chọn Ngẫu nhiên (tránh lặp lại ảnh vừa dùng & tránh trùng excludeUri).
     * - Hỗ trợ chọn Theo thứ tự tuần tự (0 -> 1 -> 2 -> ... -> 0).
     */
    private fun pickNext(
        pool: List<String>,
        lastIndex: Int,
        isRandom: Boolean,
        excludeUri: String?
    ): Pair<Int, String> {
        if (pool.size == 1) return 0 to pool[0]

        val validIndices = pool.indices.filter { idx -> pool[idx] != excludeUri }
        val candidates = if (validIndices.isNotEmpty()) validIndices else pool.indices.toList()

        return if (isRandom) {
            // Tránh lặp lại ảnh ngay trước đó nếu có nhiều hơn 1 lựa chọn
            val nonRepeating = candidates.filter { it != lastIndex }
            val chosenIdx = if (nonRepeating.isNotEmpty()) {
                nonRepeating[Random.nextInt(nonRepeating.size)]
            } else {
                candidates[Random.nextInt(candidates.size)]
            }
            chosenIdx to pool[chosenIdx]
        } else {
            var nextIdx = (lastIndex + 1) % pool.size
            if (pool[nextIdx] == excludeUri && pool.size > 1) {
                nextIdx = (nextIdx + 1) % pool.size
            }
            nextIdx to pool[nextIdx]
        }
    }

    /**
     * Giải mã ảnh độ phân giải cao an toàn (chống OutOfMemoryError),
     * xử lý tỷ lệ chuẩn 2.8K Mi Pad 6 Pro và đặt qua WallpaperManager.
     */
        private fun setSingleWallpaper(
        context: Context,
        uriString: String,
        flags: Int,
        scaleMode: ScaleMode
    ): Boolean {
        var rawBitmap: Bitmap? = null
        var processedBitmap: Bitmap? = null
        return try {
            val uri = Uri.parse(uriString)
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

            // Bước 1: Đọc kích thước gốc mà chưa load toàn bộ ảnh vào RAM
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false

            // Bước 2: Giải mã với inSampleSize tối ưu cho màn hình 2.8K
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = ThumbnailCache.calculateInSampleSize(
                    bounds.outWidth,
                    bounds.outHeight,
                    targetW,
                    targetH
                )
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            rawBitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return false

            // Bước 3: Biến đổi ảnh theo chế độ căn chỉnh Mi Pad 6 Pro
            processedBitmap = renderForMiPad(rawBitmap, targetW, targetH, scaleMode)

            // Bước 4: Áp dụng qua WallpaperManager (API 24+ hỗ trợ cờ SYSTEM / LOCK riêng biệt)
            LiveWallpaperBridge.applyOrSyncWallpaper(
    context = context,
    rawBitmap = rawBitmap,
    processedBitmap = processedBitmap,
    flags = flags,
    targetW = targetW,
    targetH = targetH
)

        } catch (e: Exception) {
            e.printStackTrace()
            false
        } finally {
            if (processedBitmap != null && processedBitmap !== rawBitmap) {
                processedBitmap.recycle()
            }
            rawBitmap?.recycle()
        }
    }

    /**
     * Vẽ lại Bitmap chuẩn kích thước màn hình Mi Pad 6 Pro với khử răng cưa (FilterBitmap).
     */
    private fun renderForMiPad(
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
                // Nền mờ 2880x2880, đặt ảnh gốc trọn vẹn trong vùng an toàn 1800x1800 ở giữa
                // => Xoay ngang hay dọc đều thấy nguyên 100% ảnh, không bao giờ bị zoom hay cắt góc
                drawBlurredBackground(canvas, source, targetW, targetH, paint)
                val safeSize = MiPad6ProProfile.SAFE_ZONE_SIZE.toFloat()
                val scale = min(safeSize / srcW, safeSize / srcH)
                val dx = (targetW - srcW * scale) / 2f
                val dy = (targetH - srcH * scale) / 2f
                matrix.setScale(scale, scale)
                matrix.postTranslate(dx, dy)
                canvas.drawBitmap(source, matrix, paint)
            }

            ScaleMode.MIPAD_SMART_BLUR_LANDSCAPE -> {
                // Ảnh ngang gần 16:10 thì tràn viền 100%; ảnh dọc/lệch nhiều thì tự giữ nguyên giữa nền mờ
                val srcRatio = srcW / srcH
                val targetRatio = targetW.toFloat() / targetH.toFloat()
                val ratioDiff = max(srcRatio / targetRatio, targetRatio / srcRatio)
                if (ratioDiff <= 1.28f) {
                    val scale = max(targetW / srcW, targetH / srcH)
                    val dx = (targetW - srcW * scale) / 2f
                    val dy = (targetH - srcH * scale) / 2f
                    matrix.setScale(scale, scale)
                    matrix.postTranslate(dx, dy)
                    canvas.drawColor(Color.BLACK)
                    canvas.drawBitmap(source, matrix, paint)
                } else {
                    drawBlurredBackground(canvas, source, targetW, targetH, paint)
                    val scale = min(targetW / srcW, targetH / srcH)
                    val dx = (targetW - srcW * scale) / 2f
                    val dy = (targetH - srcH * scale) / 2f
                    matrix.setScale(scale, scale)
                    matrix.postTranslate(dx, dy)
                    canvas.drawBitmap(source, matrix, paint)
                }
            }

            ScaleMode.MIPAD_LANDSCAPE_CROP, ScaleMode.MIPAD_PORTRAIT_CROP -> {
                // Center-Crop: Lấp đầy toàn bộ màn hình 2.8K không bị méo hình
                val scale = max(targetW / srcW, targetH / srcH)
                val dx = (targetW - srcW * scale) / 2f
                val dy = (targetH - srcH * scale) / 2f
                matrix.setScale(scale, scale)
                matrix.postTranslate(dx, dy)
                canvas.drawColor(Color.BLACK)
                canvas.drawBitmap(source, matrix, paint)
            }

            ScaleMode.MIPAD_FIT_DARK_BG -> {
                // Fit-Center trên nền tối mịn: Giữ trọn 100% nội dung ảnh dọc/vuông trên màn hình ngang
                canvas.drawColor(Color.rgb(12, 14, 18))
                val scale = min(targetW / srcW, targetH / srcH)
                val dx = (targetW - srcW * scale) / 2f
                val dy = (targetH - srcH * scale) / 2f
                matrix.setScale(scale, scale)
                matrix.postTranslate(dx, dy)
                canvas.drawBitmap(source, matrix, paint)
            }
        }
        return output
    }

    /**
     * Vẽ lớp nền mờ bokeh mịn bằng Box Blur 3 lượt (thuần Kotlin, nhẹ RAM).
     */
    private fun drawBlurredBackground(
        canvas: Canvas,
        source: Bitmap,
        targetW: Int,
        targetH: Int,
        paint: Paint
    ) {
        val blurW = if (targetW >= targetH) 128 else 96
        val blurH = if (targetH >= targetW) 128 else 96
        val small = Bitmap.createBitmap(blurW, blurH, Bitmap.Config.ARGB_8888)
        try {
            val smallCanvas = Canvas(small)
            val srcW = source.width.toFloat()
            val srcH = source.height.toFloat()
            val cropScale = max(blurW / srcW, blurH / srcH)
            val cropMatrix = Matrix().apply {
                setScale(cropScale, cropScale)
                postTranslate((blurW - srcW * cropScale) / 2f, (blurH - srcH * cropScale) / 2f)
            }
            smallCanvas.drawBitmap(source, cropMatrix, paint)

            val radius = 5
            val pixels = IntArray(blurW * blurH)
            val temp = IntArray(blurW * blurH)
            small.getPixels(pixels, 0, blurW, 0, 0, blurW, blurH)

            repeat(3) {
                for (y in 0 until blurH) {
                    val rowOffset = y * blurW
                    for (x in 0 until blurW) {
                        var rSum = 0
                        var gSum = 0
                        var bSum = 0
                        var count = 0
                        val startX = (x - radius).coerceAtLeast(0)
                        val endX = (x + radius).coerceAtMost(blurW - 1)
                        for (nx in startX..endX) {
                            val c = pixels[rowOffset + nx]
                            rSum += Color.red(c)
                            gSum += Color.green(c)
                            bSum += Color.blue(c)
                            count++
                        }
                        temp[rowOffset + x] = Color.rgb(rSum / count, gSum / count, bSum / count)
                    }
                }
                for (x in 0 until blurW) {
                    for (y in 0 until blurH) {
                        var rSum = 0
                        var gSum = 0
                        var bSum = 0
                        var count = 0
                        val startY = (y - radius).coerceAtLeast(0)
                        val endY = (y + radius).coerceAtMost(blurH - 1)
                        for (ny in startY..endY) {
                            val c = temp[ny * blurW + x]
                            rSum += Color.red(c)
                            gSum += Color.green(c)
                            bSum += Color.blue(c)
                            count++
                        }
                        pixels[y * blurW + x] = Color.rgb(rSum / count, gSum / count, bSum / count)
                    }
                }
            }

            small.setPixels(pixels, 0, blurW, 0, 0, blurW, blurH)

            val bgMatrix = Matrix().apply {
                setScale(targetW.toFloat() / blurW, targetH.toFloat() / blurH)
            }
            canvas.drawBitmap(small, bgMatrix, paint)
            canvas.drawColor(Color.argb(75, 8, 12, 20))
        } finally {
            small.recycle()
        }
    }
}

// ==============================================================================
// 4. BỘ LẬP LỊCH CHẠY NGẦM TỰ ĐỘNG (WORKMANAGER)
// ==============================================================================

/**
 * Worker thực thi đổi hình nền tự động trong nền.
 * Hỗ trợ cả chu kỳ ngắn (< 15 phút) bằng cơ chế tự nối tiếp OneTimeWorkRequest
 * lẫn chu kỳ tiêu chuẩn (>= 15 phút) bằng PeriodicWorkRequest siêu tiết kiệm pin.
 */
class WallpaperChangeWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val config = WallpaperConfigStore.load(applicationContext)
        if (!config.isAutoEnabled) return Result.success()

        return try {
            MiPadWallpaperEngine.applyNextWallpaper(applicationContext, fromBackground = true)

            // Nếu người dùng đặt thời gian < 15 phút, tự động lên lịch lượt kế tiếp
            if (config.intervalMinutes < 15L) {
                WallpaperScheduler.scheduleShortIntervalNext(applicationContext, config.intervalMinutes)
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

object WallpaperScheduler {
    private const val PERIODIC_WORK_NAME = "mipad6pro_periodic_wallpaper"
    private const val SHORT_WORK_NAME = "mipad6pro_short_wallpaper"

    fun syncSchedule(context: Context, config: WallpaperConfig) {
        val workManager = WorkManager.getInstance(context)
        if (!config.isAutoEnabled) {
            workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
            workManager.cancelUniqueWork(SHORT_WORK_NAME)
            return
        }

        val minutes = config.intervalMinutes.coerceIn(1L, 10080L)
        if (minutes >= 15L) {
            workManager.cancelUniqueWork(SHORT_WORK_NAME)
                      val constraints = OnlineWallpaperEngine.buildNetworkConstraints(context)
          val request = PeriodicWorkRequestBuilder<WallpaperChangeWorker>(
              minutes,
              TimeUnit.MINUTES
          ).setConstraints(constraints).build()

            workManager.enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        } else {
            workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
            scheduleShortIntervalNext(context, minutes)
        }
    }

    fun scheduleShortIntervalNext(context: Context, minutes: Long) {
              val constraints = OnlineWallpaperEngine.buildNetworkConstraints(context)
      val request = OneTimeWorkRequestBuilder<WallpaperChangeWorker>()
          .setInitialDelay(minutes.coerceAtLeast(1L), TimeUnit.MINUTES)
          .setConstraints(constraints)
          .build()
           WorkManager.getInstance(context).enqueueUniqueWork(
            SHORT_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}

// ==============================================================================
// 5. TIỆN ÍCH HỆ THỐNG CHO XIAOMI HYPEROS / MIUI
// ==============================================================================

object HyperOsHelper {
    /**
     * Kiểm tra ứng dụng đã được miễn tối ưu hóa pin (Không hạn chế) hay chưa.
     */
    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    /**
     * Mở hộp thoại xin quyền bỏ qua giới hạn pin (giúp đổi hình nền đúng giờ trên HyperOS).
     */
    fun openBatteryOptimizationSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            openAppDetails(context)
        }
    }

    /**
     * Mở trang Tự khởi chạy (Autostart) đặc thù của Xiaomi HyperOS / MIUI.
     */
    fun openXiaomiAutostart(context: Context): Boolean {
        val xiaomiIntents = listOf(
            Intent().setComponent(
                ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"
                )
            ),
            Intent().setComponent(
                ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.powercenter.PowerSettings"
                )
            )
        )
        for (intent in xiaomiIntents) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return true
            } catch (_: Exception) {
                // Thử intent kế tiếp
            }
        }
        openAppDetails(context)
        return false
    }

    private fun openAppDetails(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            // Bỏ qua nếu thiết bị chặn
        }
    }
}

// ==============================================================================
// 6. MAIN ACTIVITY & GIAO DIỆN JETPACK COMPOSE TỐI ƯU TABLET MI PAD 6 PRO
// ==============================================================================

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
       WifiChangeMonitor.register(applicationContext)
        setContent {
            MiPadStudioTheme {
                MiPadWallpaperApp()
            }
        }
    }
}

/**
 * Bảng màu tối hiện đại (Neutral Dark Slate + Xiaomi Accent Blue) tối ưu cho màn LCD 2.8K sắc nét.
 */
@Composable
fun MiPadStudioTheme(content: @Composable () -> Unit) {
    val scheme = darkColorScheme(
        primary = ComposeColor(0xFF60A5FA),
        onPrimary = ComposeColor(0xFF0A192F),
        primaryContainer = ComposeColor(0xFF1E3A5F),
        onPrimaryContainer = ComposeColor(0xFFDBEAFE),
        secondary = ComposeColor(0xFF34D399),
        onSecondary = ComposeColor(0xFF052E16),
        secondaryContainer = ComposeColor(0xFF134E4A),
        onSecondaryContainer = ComposeColor(0xFFD1FAE5),
        background = ComposeColor(0xFF0B0F17),
        onBackground = ComposeColor(0xFFF1F5F9),
        surface = ComposeColor(0xFF131926),
        onSurface = ComposeColor(0xFFE2E8F0),
        surfaceVariant = ComposeColor(0xFF1E2638),
        onSurfaceVariant = ComposeColor(0xFF94A3B8),
        error = ComposeColor(0xFFF87171)
    )
    MaterialTheme(colorScheme = scheme, content = content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MiPadWallpaperApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val configScreen = LocalConfiguration.current
    val isTabletWide = configScreen.screenWidthDp >= 720 // Tự động chia 2 cột trên Mi Pad 6 Pro

    var config by remember { mutableStateOf(WallpaperConfigStore.load(context)) }
    var isApplying by remember { mutableStateOf(false) }
    var activeGalleryTab by remember { mutableIntStateOf(0) } // 0 = Kho Chính/Chung, 1 = Kho Khóa
    var customMinutesInput by remember { mutableStateOf(config.intervalMinutes.toString()) }
    var selectedImageForDialog by remember { mutableStateOf<String?>(null) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var activeMainPage by remember { mutableIntStateOf(0) }
    var showHyperOsGuideDialog by remember { mutableStateOf(false) }

    // Hàm cập nhật cấu hình tập trung & tự động đồng bộ lịch chạy ngầm
    fun updateConfig(transform: (WallpaperConfig) -> WallpaperConfig, syncWorker: Boolean = false) {
        val next = transform(config)
        config = next
        WallpaperConfigStore.save(context, next)
        if (syncWorker) {
            WallpaperScheduler.syncSchedule(context, next)
        }
    }

    // Trình chọn NHIỀU ẢNH KHÔNG GIỚI HẠN (OpenMultipleDocuments + cấp quyền URI vĩnh viễn)
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val validUris = mutableListOf<String>()
        uris.forEach { uri ->
            try {
                // Giữ quyền đọc ảnh vĩnh viễn kể cả sau khi khởi động lại Mi Pad 6 Pro
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Một số nguồn ảnh vẫn cho đọc trực tiếp qua URI
            }
            validUris.add(uri.toString())
        }

        val addingToLockPool = config.useSeparatePools &&
            config.applyMode == ApplyMode.DIFFERENT_HOME_AND_LOCK &&
            activeGalleryTab == 1

        updateConfig({ current ->
            if (addingToLockPool) {
                val merged = (current.lockWallpapers + validUris).distinct()
                current.copy(lockWallpapers = merged)
            } else {
                val merged = (current.homeWallpapers + validUris).distinct()
                current.copy(homeWallpapers = merged)
            }
        })

        scope.launch {
            snackbarHostState.showSnackbar("Đã thêm ${validUris.size} hình nền mới vào bộ sưu tập!")
        }
    }

    // Đồng bộ lại WorkManager khi mở app nếu chế độ tự động đang bật
    LaunchedEffect(Unit) {
        if (config.isAutoEnabled) {
            WallpaperScheduler.syncSchedule(context, config)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
          Column(
         modifier = Modifier
             .fillMaxSize()
             .padding(innerPadding)
     ) {
         MainPageSwitcherBar(
             activePage = activeMainPage,
             onPageSelected = { activeMainPage = it }
         )

         if (activeMainPage == 1) {
             DragonBall4KPage(
                 modifier = Modifier
                     .weight(1f)
                     .fillMaxWidth(),
                 isTabletWide = isTabletWide,
                 onWallpaperUpdated = {
                     config = WallpaperConfigStore.load(context)
                 },
                 onShowMessage = { msg ->
                     scope.launch { snackbarHostState.showSnackbar(msg) }
                 }
             )
         } else

        if (isTabletWide) {
            // GIAO DIỆN 2 CỘT CHUYÊN DỤNG CHO XIAOMI MI PAD 6 PRO (11" 16:10)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // CỘT TRÁI (40%): Bảng điều khiển, Chế độ Chính/Khóa, Hẹn giờ & Tối ưu Mi Pad
                ControlDashboardPane(
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    config = config,
                    isApplying = isApplying,
                    customMinutesInput = customMinutesInput,
                    onCustomMinutesChange = { customMinutesInput = it },
                    onUpdateConfig = ::updateConfig,
                    onApplyNow = {
                        scope.launch {
                            isApplying = true
                            val result = MiPadWallpaperEngine.applyNextWallpaper(context)
                            config = WallpaperConfigStore.load(context)
                            isApplying = false
                            snackbarHostState.showSnackbar(result.message)
                        }
                    },
                    onOpenHyperOsGuide = { showHyperOsGuideDialog = true }
                )

                // CỘT PHẢI (58%): Kho hình nền không giới hạn
                GalleryPane(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight(),
                    config = config,
                    activeTab = activeGalleryTab,
                    onTabChange = { activeGalleryTab = it },
                    onAddImages = { imagePickerLauncher.launch(arrayOf("image/*")) },
                    onRequestClearAll = { showClearConfirmDialog = true },
                    onRemoveImage = { uriToRemove, isLockPool ->
                        updateConfig({ current ->
                            if (isLockPool) {
                                current.copy(lockWallpapers = current.lockWallpapers.filterNot { it == uriToRemove })
                            } else {
                                current.copy(homeWallpapers = current.homeWallpapers.filterNot { it == uriToRemove })
                            }
                        })
                    },
                    onImageClick = { clickedUri -> selectedImageForDialog = clickedUri }
                )
            }
        } else {
            // GIAO DIỆN 1 CỘT (Khi dùng Chia đôi màn hình / Cửa sổ nổi / Dọc hẹp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ControlDashboardPane(
                    modifier = Modifier.fillMaxWidth(),
                    config = config,
                    isApplying = isApplying,
                    customMinutesInput = customMinutesInput,
                    onCustomMinutesChange = { customMinutesInput = it },
                    onUpdateConfig = ::updateConfig,
                    onApplyNow = {
                        scope.launch {
                            isApplying = true
                            val result = MiPadWallpaperEngine.applyNextWallpaper(context)
                            config = WallpaperConfigStore.load(context)
                            isApplying = false
                            snackbarHostState.showSnackbar(result.message)
                        }
                    },
                    onOpenHyperOsGuide = { showHyperOsGuideDialog = true }
                )

                GalleryPane(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(520.dp),
                    config = config,
                    activeTab = activeGalleryTab,
                    onTabChange = { activeGalleryTab = it },
                    onAddImages = { imagePickerLauncher.launch(arrayOf("image/*")) },
                    onRequestClearAll = { showClearConfirmDialog = true },
                    onRemoveImage = { uriToRemove, isLockPool ->
                        updateConfig({ current ->
                            if (isLockPool) {
                                current.copy(lockWallpapers = current.lockWallpapers.filterNot { it == uriToRemove })
                            } else {
                                current.copy(homeWallpapers = current.homeWallpapers.filterNot { it == uriToRemove })
                            }
                        })
                    },
                    onImageClick = { clickedUri -> selectedImageForDialog = clickedUri }
                )
            }
        }
        }
    }

    // Hộp thoại đặt nhanh 1 bức ảnh cho Màn hình chính hoặc Màn hình khóa
    selectedImageForDialog?.let { uriString ->
        QuickApplyImageDialog(
            uriString = uriString,
            onDismiss = { selectedImageForDialog = null },
            onApplyTarget = { flags ->
                selectedImageForDialog = null
                scope.launch {
                    isApplying = true
                    val res = MiPadWallpaperEngine.applySpecificWallpaper(context, uriString, flags)
                    config = WallpaperConfigStore.load(context)
                    isApplying = false
                    snackbarHostState.showSnackbar(res.message)
                }
            }
        )
    }

    // Hộp thoại xác nhận xóa toàn bộ danh sách đang xem
    if (showClearConfirmDialog) {
        val isClearingLock = config.useSeparatePools &&
            config.applyMode == ApplyMode.DIFFERENT_HOME_AND_LOCK &&
            activeGalleryTab == 1
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            title = { Text("Xóa danh sách hình nền?") },
            text = {
                Text(
                    if (isClearingLock) {
                        "Thao tác này sẽ gỡ toàn bộ ảnh khỏi kho Màn hình khóa (ảnh gốc trong bộ nhớ máy vẫn giữ nguyên)."
                    } else {
                        "Thao tác này sẽ gỡ toàn bộ ảnh khỏi danh sách hiện tại (ảnh gốc trong bộ nhớ máy vẫn giữ nguyên)."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirmDialog = false
                        updateConfig({ current ->
                            if (isClearingLock) {
                                current.copy(lockWallpapers = emptyList(), lastLockIndex = -1)
                            } else {
                                current.copy(homeWallpapers = emptyList(), lastHomeIndex = -1)
                            }
                        })
                        scope.launch { snackbarHostState.showSnackbar("Đã dọn sạch danh sách!") }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Xóa tất cả")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text("Hủy")
                }
            }
        )
    }

    // Hộp thoại hướng dẫn tối ưu Xiaomi HyperOS / MIUI trên Mi Pad 6 Pro
    if (showHyperOsGuideDialog) {
        HyperOsOptimizationDialog(
            onDismiss = { showHyperOsGuideDialog = false }
        )
    }
}

// ==============================================================================
// 7. CỘT TRÁI: BẢNG ĐIỀU KHIỂN CHI TIẾT (CONTROL DASHBOARD PANE)
// ==============================================================================

@Composable
fun ControlDashboardPane(
    modifier: Modifier,
    config: WallpaperConfig,
    isApplying: Boolean,
    customMinutesInput: String,
    onCustomMinutesChange: (String) -> Unit,
    onUpdateConfig: ((WallpaperConfig) -> WallpaperConfig, Boolean) -> Unit,
    onApplyNow: () -> Unit,
    onOpenHyperOsGuide: () -> Unit
) {
    val context = LocalContext.current
    val isBatteryExempt = remember { HyperOsHelper.isIgnoringBatteryOptimizations(context) }
    val presetIntervals = listOf(5L to "5 phút", 15L to "15 phút", 30L to "30 phút", 60L to "1 giờ", 180L to "3 giờ", 360L to "6 giờ", 720L to "12 giờ", 1440L to "24 giờ")

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. HEADER CARD - NHẬN DIỆN MI PAD 6 PRO & NÚT ĐỔI NGAY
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
                                ComposeColor(0xFF172554),
                                ComposeColor(0xFF131926)
                            )
                        )
                    )
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mi Pad 6 Pro Studio",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = ComposeColor.White
                        )
                        Text(
                            text = "Tối ưu 2.8K (2880×1800 • 16:10) • HyperOS",
                            style = MaterialTheme.typography.bodySmall,
                            color = ComposeColor(0xFF93C5FD)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (config.isAutoEnabled) ComposeColor(0xFF065F46) else ComposeColor(0xFF334155)
                    ) {
                        Text(
                            text = if (config.isAutoEnabled) "Đang tự động" else "Thủ công",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = ComposeColor.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Hiển thị lần đổi gần nhất
                if (config.lastChangedTimestamp > 0L) {
                    val formatted = remember(config.lastChangedTimestamp) {
                        SimpleDateFormat("HH:mm:ss • dd/MM/yyyy", Locale.getDefault())
                            .format(Date(config.lastChangedTimestamp))
                    }
                    Text(
                        text = "Lần đổi gần nhất: $formatted",
                        style = MaterialTheme.typography.labelSmall,
                        color = ComposeColor(0xFFCBD5E1)
                    )
                }

                // Nút hành động chính: Đổi hình nền ngay lập tức
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onApplyNow,
                        enabled = !isApplying,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 14.dp)
                    ) {
                        if (isApplying) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Đang áp dụng...")
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Đổi hình nền ngay", fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenHyperOsGuide,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isBatteryExempt) ComposeColor(0xFF34D399) else ComposeColor(0xFFFBBF24)
                        )
                    ) {
                        Icon(
                            imageVector = if (isBatteryExempt) Icons.Default.Build else Icons.Default.Warning,
                            contentDescription = "Tối ưu HyperOS",
                            tint = if (isBatteryExempt) ComposeColor(0xFF34D399) else ComposeColor(0xFFFBBF24),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("HyperOS", fontSize = 13.sp)
                    }
                }
            }
        }

        // 2. CARD CHẾ ĐỘ MÀN HÌNH CHÍNH & MÀN HÌNH KHÓA (2 ẢNH KHÁC NHAU)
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Chế độ Màn hình chính & Khóa",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                ApplyMode.entries.forEach { mode ->
                    val selected = config.applyMode == mode
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onUpdateConfig({ it.copy(applyMode = mode) }, false)
                            },
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mode.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = mode.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // Tùy chọn tách riêng 2 kho ảnh cho Màn hình chính và Màn hình khóa
                if (config.applyMode == ApplyMode.DIFFERENT_HOME_AND_LOCK) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Tách riêng 2 kho ảnh (Chính & Khóa)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = if (config.useSeparatePools) {
                                    "Đang bật: Bạn chọn danh sách riêng cho Chính và Khóa."
                                } else {
                                    "Đang tắt: Dùng chung 1 kho, app tự lấy 2 ảnh không trùng nhau."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = config.useSeparatePools,
                            onCheckedChange = { enabled ->
                                onUpdateConfig({ it.copy(useSeparatePools = enabled) }, false)
                            }
                        )
                    }
                }
            }
        }

        // 3. CARD CÀI ĐẶT THỜI GIAN TỰ ĐỘNG ĐỔI HÌNH NỀN
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Tự động đổi hình nền",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Chu kỳ hiện tại: mỗi ${formatIntervalLabel(config.intervalMinutes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    Switch(
                        checked = config.isAutoEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateConfig({ it.copy(isAutoEnabled = enabled) }, true)
                        }
                    )
                }

                // Các mức thời gian chọn nhanh
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presetIntervals.forEach { (mins, label) ->
                        FilterChip(
                            selected = config.intervalMinutes == mins,
                            onClick = {
                                onCustomMinutesChange(mins.toString())
                                onUpdateConfig({ it.copy(intervalMinutes = mins) }, true)
                            },
                            label = { Text(label) }
                        )
                    }
                }

                // Nhập số phút tùy chỉnh bất kỳ (1 - 10080 phút)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customMinutesInput,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(5)
                            onCustomMinutesChange(digits)
                        },
                        label = { Text("Tùy chỉnh (phút)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Button(
                        onClick = {
                            val parsed = customMinutesInput.toLongOrNull()?.coerceIn(1L, 10080L) ?: 30L
                            onCustomMinutesChange(parsed.toString())
                            onUpdateConfig({ it.copy(intervalMinutes = parsed) }, true)
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
                    ) {
                        Text("Lưu giờ")
                    }
                }

                // Tùy chọn Ngẫu nhiên hoặc Theo thứ tự
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (config.isRandomOrder) "Thứ tự: Ngẫu nhiên (Shuffle)" else "Thứ tự: Lần lượt từ đầu đến cuối",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = config.isRandomOrder,
                            onClick = { onUpdateConfig({ it.copy(isRandomOrder = true) }, false) },
                            label = { Text("Ngẫu nhiên", fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = !config.isRandomOrder,
                            onClick = { onUpdateConfig({ it.copy(isRandomOrder = false) }, false) },
                            label = { Text("Tuần tự", fontSize = 12.sp) }
                        )
                    }
                }
            }
        }
        OnlineWallpaperSettingsCard(
            onScheduleChanged = { WallpaperScheduler.syncSchedule(context, config) }
        )
        LiveWallpaperSettingsCard()
        
        // 4. CARD TỐI ƯU HIỂN THỊ 2.8K MI PAD 6 PRO
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Tỷ lệ khung hình Mi Pad 6 Pro",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                ScaleMode.entries.forEach { scale ->
                    val selected = config.scaleMode == scale
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                else ComposeColor.Transparent
                            )
                            .clickable {
                                onUpdateConfig({ it.copy(scaleMode = scale) }, false)
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = scale.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                            Text(
                                text = scale.description,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selected) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==============================================================================
// 8. CỘT PHẢI: KHO HÌNH NỀN KHÔNG GIỚI HẠN (UNLIMITED GALLERY PANE)
// ==============================================================================

@Composable
fun GalleryPane(
    modifier: Modifier,
    config: WallpaperConfig,
    activeTab: Int,
    onTabChange: (Int) -> Unit,
    onAddImages: () -> Unit,
    onRequestClearAll: () -> Unit,
    onRemoveImage: (String, Boolean) -> Unit,
    onImageClick: (String) -> Unit
) {
    val showSeparateTabs = config.useSeparatePools && config.applyMode == ApplyMode.DIFFERENT_HOME_AND_LOCK
    val viewingLockPool = showSeparateTabs && activeTab == 1
    val displayedList = if (viewingLockPool) config.lockWallpapers else config.homeWallpapers

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Thanh công cụ trên cùng của Kho hình nền
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (showSeparateTabs) {
                            "Kho hình nền riêng biệt"
                        } else {
                            "Kho hình nền (${displayedList.size} ảnh)"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Chọn bao nhiêu ảnh tùy thích • Nhấn vào ảnh để đặt nhanh",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (displayedList.isNotEmpty()) {
                        IconButton(onClick = onRequestClearAll) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Xóa tất cả",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    Button(
                        onClick = onAddImages,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Thêm ảnh")
                    }
                }
            }

            // Tab chuyển giữa Kho Màn hình chính & Kho Màn hình khóa (khi bật tách kho)
            if (showSeparateTabs) {
                TabRow(
                    selectedTabIndex = activeTab,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Tab(
                        selected = activeTab == 0,
                        onClick = { onTabChange(0) },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Màn hình chính (${config.homeWallpapers.size})")
                            }
                        }
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { onTabChange(1) },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Màn hình khóa (${config.lockWallpapers.size})")
                            }
                        }
                    )
                }
            } else {
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
            }

            // Lưới hiển thị ảnh hoặc màn hình trống
            if (displayedList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (viewingLockPool) Icons.Default.Lock else Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(56.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                        )
                        Text(
                            text = if (viewingLockPool) {
                                "Kho Màn hình khóa đang trống"
                            } else {
                                "Chưa có hình nền nào được chọn"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Nhấn nút \"Thêm ảnh\" để chọn nhiều hình nền cùng lúc từ Thư viện hoặc Tệp của Mi Pad 6 Pro (không giới hạn số lượng).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onAddImages,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Chọn hình nền ngay")
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 156.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(displayedList, key = { it }) { uriString ->
                        val isCurrentHome = config.currentHomeUri == uriString
                        val isCurrentLock = config.currentLockUri == uriString
                        // ==============================================================================
// DÁN TOÀN BỘ ĐOẠN NÀY ĐỂ THAY THẾ TỪ DÒNG 1728 (WallpaperThumbnailCard) ĐẾN CUỐI FILE
// ==============================================================================
                        WallpaperThumbnailCard(
                            uriString = uriString,
                            isCurrentHome = isCurrentHome,
                            isCurrentLock = isCurrentLock,
                            onClick = { onImageClick(uriString) },
                            onDelete = { onRemoveImage(uriString, viewingLockPool) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WallpaperThumbnailCard(
    uriString: String,
    isCurrentHome: Boolean,
    isCurrentLock: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = uriString) {
        value = ThumbnailCache.loadThumbnail(context, uriString, reqSize = 360)
    }

    val borderColor = when {
        isCurrentHome && isCurrentLock -> ComposeColor(0xFF34D399)
        isCurrentHome -> ComposeColor(0xFF60A5FA)
        isCurrentLock -> ComposeColor(0xFFFBBF24)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10f) // Chuẩn tỷ lệ 16:10 của Xiaomi Mi Pad 6 Pro
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(
                width = if (isCurrentHome || isCurrentLock) 2.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = "Hình nền",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            }
        }

        // Nhãn trạng thái ảnh đang dùng (Chính / Khóa)
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isCurrentHome) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = ComposeColor(0xDD1D4ED8)
                ) {
                    Text(
                        text = "Chính",
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = ComposeColor.White
                    )
                }
            }
            if (isCurrentLock) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = ComposeColor(0xDDD97706)
                ) {
                    Text(
                        text = "Khóa",
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = ComposeColor.White
                    )
                }
            }
        }

        // Nút gỡ ảnh khỏi danh sách
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(26.dp)
                .clip(CircleShape)
                .background(ComposeColor.Black.copy(alpha = 0.65f))
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Gỡ ảnh",
                tint = ComposeColor.White,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

// ==============================================================================
// 9. CÁC HỘP THOẠI TIỆN ÍCH (DIALOGS)
// ==============================================================================

@Composable
fun QuickApplyImageDialog(
    uriString: String,
    onDismiss: () -> Unit,
    onApplyTarget: (Int) -> Unit
) {
    val context = LocalContext.current
    val preview by produceState<Bitmap?>(initialValue = null, key1 = uriString) {
        value = ThumbnailCache.loadThumbnail(context, uriString, reqSize = 720)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Đặt nhanh hình nền này") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (preview != null) {
                        Image(
                            bitmap = preview!!.asImageBitmap(),
                            contentDescription = "Xem trước",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    }
                }
                Text(
                    text = "Chọn vị trí bạn muốn áp dụng ngay trên Mi Pad 6 Pro:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onApplyTarget(WallpaperManager.FLAG_SYSTEM) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Đặt cho Màn hình chính")
                    }
                    Button(
                        onClick = { onApplyTarget(WallpaperManager.FLAG_LOCK) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        )
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Đặt cho Màn hình khóa")
                    }
                    OutlinedButton(
                        onClick = {
                            onApplyTarget(WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Đặt cho cả hai màn hình")
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Đóng")
            }
        }
    )
}

@Composable
fun HyperOsOptimizationDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Info, contentDescription = null) },
        title = { Text("Tối ưu riêng cho Xiaomi Mi Pad 6 Pro") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Hệ điều hành HyperOS / MIUI thường tự tắt app chạy ngầm hoặc chặn đổi Màn hình khóa. Hãy thực hiện nhanh 3 bước sau để app hoạt động hoàn hảo 100%:",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "1. Tiết kiệm pin -> Chọn \"Không hạn chế\" để đổi hình nền đúng giờ.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "2. Bật \"Tự khởi chạy\" (Autostart) để app tự chạy lại sau khi tắt/mở máy.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "3. Vào Cài đặt máy -> Màn hình khóa -> Tắt \"Băng chuyền hình nền\" (Wallpaper Carousel) để Màn hình khóa đổi được ảnh riêng biệt.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = ComposeColor(0xFFFBBF24)
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { HyperOsHelper.openBatteryOptimizationSettings(context) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Tắt hạn chế pin", maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { HyperOsHelper.openXiaomiAutostart(context) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Tự khởi chạy", maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Đã hiểu")
            }
        }
    )
}

/**
 * Định dạng hiển thị chu kỳ thời gian thân thiện bằng tiếng Việt.
 */
fun formatIntervalLabel(minutes: Long): String {
    return when {
        minutes < 60L -> "$minutes phút"
        minutes % 1440L == 0L -> "${minutes / 1440L} ngày"
        minutes % 60L == 0L -> "${minutes / 60L} giờ"
        else -> "${minutes / 60L} giờ ${minutes % 60L} phút"
    }
}

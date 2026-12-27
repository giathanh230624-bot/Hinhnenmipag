package com.mipad6pro.wallpaper

import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.Choreographer
import android.view.Display
import android.view.MotionEvent
import android.view.Surface
import android.view.SurfaceHolder
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.roundToInt

// ==============================================================================
// 1. CẤU HÌNH & LƯU TRỮ CHO HÌNH NỀN ĐỘNG TRƯỢT MƯỢT (LIVE WALLPAPER)
// ==============================================================================

/**
 * Cơ chế bắt chuyển động trượt ngang:
 * - AUTO_HYBRID: Tự động ưu tiên tín hiệu lướt trang icon từ launcher (onOffsetsChanged);
 *   nếu HyperOS khóa tín hiệu này thì tự chuyển sang bắt vuốt tay trực tiếp.
 * - TOUCH_ONLY: Chỉ trượt theo thao tác vuốt ngón tay.
 * - GYRO_ONLY: Giữ tâm ngang, chỉ dịch chuyển khi nghiêng máy (Parallax).
 */
enum class LiveScrollMode(val shortLabel: String, val hint: String) {
    AUTO_HYBRID(
        "Icon + Vuốt",
        "Tự theo trang icon; nếu HyperOS khóa thì tự bắt vuốt tay."
    ),
    TOUCH_ONLY(
        "Chỉ vuốt tay",
        "Luôn kéo hình nền trượt trực tiếp theo ngón tay vuốt."
    ),
    GYRO_ONLY(
        "Chỉ nghiêng máy",
        "Giữ hình nền ở giữa, nghiêng Mi Pad 6 Pro để tạo chiều sâu 3D."
    )
}

/**
 * Trạng thái cài đặt của Hình nền động.
 */
data class LiveWallpaperSettings(
    val scrollMode: LiveScrollMode = LiveScrollMode.AUTO_HYBRID,
    val scrollRange: Float = 0.25f,       // Biên độ dư ngang: 0.10..0.45 (10%..45%)
    val enableParallax: Boolean = true,   // Bật hiệu ứng nghiêng máy bằng con quay hồi chuyển
    val parallaxStrength: Float = 0.55f,  // Độ nhạy nghiêng máy: 0.15..1.0
    val reverseScroll: Boolean = false,   // Đảo chiều trượt
    val dimOverlay: Float = 0.08f,        // Phủ tối dịu 0%..40% giúp dễ nhìn icon
    val imageVersion: Long = 0L           // Tăng mỗi khi có ảnh mới để Engine tải lại & crossfade
)

/**
 * Đọc/ghi SharedPreferences dùng chung giữa giao diện chính, Worker và WallpaperService.
 */
object LiveWallpaperStore {
    const val PREFS_NAME = "mipad6pro_live_wallpaper_prefs"
    const val KEY_SCROLL_MODE = "scroll_mode"
    const val KEY_SCROLL_RANGE = "scroll_range"
    const val KEY_ENABLE_PARALLAX = "enable_parallax"
    const val KEY_PARALLAX_STRENGTH = "parallax_strength"
    const val KEY_REVERSE_SCROLL = "reverse_scroll"
    const val KEY_DIM_OVERLAY = "dim_overlay"
    const val KEY_IMAGE_VERSION = "image_version"

    fun load(context: Context): LiveWallpaperSettings {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val mode = runCatching {
            LiveScrollMode.valueOf(
                prefs.getString(KEY_SCROLL_MODE, LiveScrollMode.AUTO_HYBRID.name)!!
            )
        }.getOrDefault(LiveScrollMode.AUTO_HYBRID)

        return LiveWallpaperSettings(
            scrollMode = mode,
            scrollRange = prefs.getFloat(KEY_SCROLL_RANGE, 0.25f).coerceIn(0.10f, 0.45f),
            enableParallax = prefs.getBoolean(KEY_ENABLE_PARALLAX, true),
            parallaxStrength = prefs.getFloat(KEY_PARALLAX_STRENGTH, 0.55f).coerceIn(0.15f, 1.0f),
            reverseScroll = prefs.getBoolean(KEY_REVERSE_SCROLL, false),
            dimOverlay = prefs.getFloat(KEY_DIM_OVERLAY, 0.08f).coerceIn(0.0f, 0.40f),
            imageVersion = prefs.getLong(KEY_IMAGE_VERSION, 0L)
        )
    }

    fun save(context: Context, settings: LiveWallpaperSettings) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_SCROLL_MODE, settings.scrollMode.name)
            .putFloat(KEY_SCROLL_RANGE, settings.scrollRange.coerceIn(0.10f, 0.45f))
            .putBoolean(KEY_ENABLE_PARALLAX, settings.enableParallax)
            .putFloat(KEY_PARALLAX_STRENGTH, settings.parallaxStrength.coerceIn(0.15f, 1.0f))
            .putBoolean(KEY_REVERSE_SCROLL, settings.reverseScroll)
            .putFloat(KEY_DIM_OVERLAY, settings.dimOverlay.coerceIn(0.0f, 0.40f))
            .putLong(KEY_IMAGE_VERSION, settings.imageVersion)
            .apply()
    }

    fun bumpImageVersion(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putLong(KEY_IMAGE_VERSION, System.currentTimeMillis())
            .apply()
    }
}

// ==============================================================================
// 2. CẦU NỐI GIỮA ENGINE CŨ (LOCAL / 4K WI-FI) VÀ HÌNH NỀN ĐỘNG
// ==============================================================================

object LiveWallpaperBridge {
    private const val LIVE_DIR = "live_wallpaper"
    private const val CURRENT_HOME_FILE = "current_home.jpg"
    private const val TEMP_HOME_FILE = "current_home.jpg.tmp"
    private const val MAX_STORED_DIM = 4096 // Giữ nét 4K nhưng không gây tràn RAM

    fun getCurrentHomeFile(context: Context): File {
        val dir = File(context.filesDir, LIVE_DIR).apply { mkdirs() }
        return File(dir, CURRENT_HOME_FILE)
    }

    /**
     * Kiểm tra xem Hình nền động của ứng dụng có đang được đặt làm nền Màn hình chính hay không.
     */
    fun isServiceActive(context: Context): Boolean {
        return try {
            val wm = WallpaperManager.getInstance(context)
            val info = wm.wallpaperInfo ?: return false
            info.component == ComponentName(context, MiPadScrollingWallpaperService::class.java)
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Lưu ảnh gốc độ phân giải cao (chưa cắt vuông/làm mờ) theo cách ghi file an toàn (atomic)
     * để Hình nền động trượt ngang rộng rãi, sắc nét và không lộ viền đen.
     * Lưu ý: Không recycle bitmap truyền vào (caller tự quản lý vòng đời).
     */
    fun publishHomeBitmap(context: Context, rawBitmap: Bitmap): Boolean {
        if (rawBitmap.isRecycled || rawBitmap.width <= 0 || rawBitmap.height <= 0) return false
        var scaledTemp: Bitmap? = null
        return try {
            val dir = File(context.filesDir, LIVE_DIR).apply { mkdirs() }
            val tmpFile = File(dir, TEMP_HOME_FILE)
            val destFile = File(dir, CURRENT_HOME_FILE)

            val maxSide = max(rawBitmap.width, rawBitmap.height)
            val bitmapToSave = if (maxSide > MAX_STORED_DIM) {
                val ratio = MAX_STORED_DIM.toFloat() / maxSide.toFloat()
                val nw = (rawBitmap.width * ratio).roundToInt().coerceAtLeast(1)
                val nh = (rawBitmap.height * ratio).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(rawBitmap, nw, nh, true).also { scaledTemp = it }
            } else {
                rawBitmap
            }

            FileOutputStream(tmpFile).use { out ->
                val ok = bitmapToSave.compress(Bitmap.CompressFormat.JPEG, 92, out)
                if (!ok) {
                    tmpFile.delete()
                    return false
                }
                out.flush()
            }

            if (tmpFile.length() < 1024L) {
                tmpFile.delete()
                return false
            }

            if (destFile.exists() && !tmpFile.renameTo(destFile)) {
                // Dự phòng nếu hệ thống tệp không ghi đè trực tiếp
                tmpFile.copyTo(destFile, overwrite = true)
                tmpFile.delete()
            } else if (!destFile.exists() && !tmpFile.renameTo(destFile)) {
                tmpFile.copyTo(destFile, overwrite = true)
                tmpFile.delete()
            }

            LiveWallpaperStore.bumpImageVersion(context)
            true
        } catch (_: Exception) {
            false
        } finally {
            scaledTemp?.recycle()
        }
    }

    /**
     * Hàm đặt hình nền hợp nhất:
     * - Luôn đồng bộ ảnh gốc cho Hình nền động nếu có cờ FLAG_SYSTEM.
     * - Nếu Hình nền động đang BẬT: bỏ qua wm.setBitmap với FLAG_SYSTEM để KHÔNG làm tắt
     *   Hình nền động, nhưng vẫn cập nhật riêng Màn hình khóa (FLAG_LOCK) bình thường!
     * - Nếu Hình nền động đang TẮT: hoạt động 100% như chế độ ảnh tĩnh trước đây.
     */
    fun applyOrSyncWallpaper(
        context: Context,
        rawBitmap: Bitmap,
        processedBitmap: Bitmap,
        flags: Int,
        targetW: Int,
        targetH: Int
    ): Boolean {
        val updatesHome = (flags and WallpaperManager.FLAG_SYSTEM) != 0
        var liveSyncOk = true
        if (updatesHome) {
            liveSyncOk = publishHomeBitmap(context, rawBitmap)
        }

        val liveActive = isServiceActive(context)
        val staticFlags = if (liveActive) {
            flags and WallpaperManager.FLAG_SYSTEM.inv()
        } else {
            flags
        }

        if (staticFlags == 0) {
            // Đang dùng Hình nền động cho Màn hình chính -> trả về kết quả đồng bộ ảnh
            return liveSyncOk
        }

        return try {
            val wm = WallpaperManager.getInstance(context)
            runCatching { wm.suggestDesiredDimensions(targetW, targetH) }
            wm.setBitmap(processedBitmap, null, true, staticFlags)
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Giải mã ảnh tốt nhất hiện có cho Hình nền động theo thứ tự ưu tiên:
     * 1. Ảnh gốc mới nhất vừa đồng bộ (`filesDir/live_wallpaper/current_home.jpg`)
     * 2. Ảnh Màn hình chính đang lưu trong kho máy (`WallpaperConfigStore.currentHomeUri`)
     * 3. Ảnh 4K mới nhất đã tải về (`filesDir/online_wallpapers/`)
     */
    fun loadBestBitmap(context: Context, reqW: Int, reqH: Int): Bitmap? {
        val safeW = reqW.coerceAtLeast(1280)
        val safeH = reqH.coerceAtLeast(1280)
        val maxDecodeW = max(safeW, 3840)
        val maxDecodeH = max(safeH, 3840)

        // 1. Nguồn chính: file current_home.jpg
        val currentFile = getCurrentHomeFile(context)
        if (currentFile.exists() && currentFile.length() > 1024L) {
            decodeFileSafely(currentFile, maxDecodeW, maxDecodeH)?.let { return it }
        }

        // 2. Dự phòng: URI trong kho ảnh máy
        val homeUri = WallpaperConfigStore.load(context).currentHomeUri
        if (!homeUri.isNullOrBlank()) {
            decodeUriSafely(context, homeUri, maxDecodeW, maxDecodeH)?.let { return it }
        }

        // 3. Dự phòng: ảnh 4K online tải gần nhất
        val onlineDir = File(context.filesDir, "online_wallpapers")
        val newestOnline = onlineDir.listFiles()
            ?.filter { it.isFile && it.length() > 1024L }
            ?.maxByOrNull { it.lastModified() }
        if (newestOnline != null) {
            decodeFileSafely(newestOnline, maxDecodeW, maxDecodeH)?.let { return it }
        }

        return null
    }

    private fun decodeFileSafely(file: File, reqW: Int, reqH: Int): Bitmap? {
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
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeUriSafely(context: Context, uriStr: String, reqW: Int, reqH: Int): Bitmap? {
        return try {
            val uri = Uri.parse(uriStr)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val opts = BitmapFactory.Options().apply {
                inSampleSize = ThumbnailCache.calculateInSampleSize(
                    bounds.outWidth,
                    bounds.outHeight,
                    reqW,
                    reqH
                )
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Mở trình xem trước & kích hoạt Hình nền động của Android / HyperOS.
     */
    fun openLiveWallpaperPicker(context: Context): String {
        val component = ComponentName(context, MiPadScrollingWallpaperService::class.java)
        val directIntent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
            putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component)
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(directIntent)
            "Chạm \"Đặt hình nền\" → chọn \"Màn hình chính\" để kích hoạt trượt!"
        } catch (_: Exception) {
            try {
                val chooser = Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).apply {
                    if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
                "Chọn mục \"Mi Pad 6 Pro Trượt\" trong danh sách Hình nền động."
            } catch (_: Exception) {
                "Không mở được trình chọn tự động. Vào Cài đặt → Hình nền → Hình nền động → chọn Mi Pad 6 Pro Trượt."
            }
        }
    }
}

// ==============================================================================
// 3. DỊCH VỤ HÌNH NỀN ĐỘNG TRƯỢT MƯỢT 144Hz (WALLPAPER SERVICE)
// ==============================================================================

class MiPadScrollingWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = ScrollingEngine()

    private inner class ScrollingEngine : Engine(),
        Choreographer.FrameCallback,
        SensorEventListener {

        private val mainHandler = Handler(Looper.getMainLooper())
        private val decodeExecutor = Executors.newSingleThreadExecutor()
        private val choreographer: Choreographer = Choreographer.getInstance()
        private val prefs: SharedPreferences =
            getSharedPreferences(LiveWallpaperStore.PREFS_NAME, Context.MODE_PRIVATE)

        private val sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        private val displayManager = getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager

        private var settings: LiveWallpaperSettings = LiveWallpaperStore.load(this@MiPadScrollingWallpaperService)

        // Bitmap chỉ được hoán đổi & vẽ trên Main Thread để tránh lỗi Race/Recycled
        private var activeBitmap: Bitmap? = null
        private var fadingBitmap: Bitmap? = null
        private var crossfadeAlpha: Float = 1f

        private var viewWidth: Int = 0
        private var viewHeight: Int = 0
        private var isVisibleSurface: Boolean = false
        private var isDestroyed: Boolean = false
        private var isLoopRunning: Boolean = false
        private var lastFrameNanos: Long = 0L

        // Trạng thái trượt ngang (0..1)
        private var currentX: Float = 0.5f
        private var currentY: Float = 0.5f
        private var targetBaseX: Float = 0.5f
        private var touchX: Float = 0.5f
        private var lastTouchX: Float = 0f
        private var lastTouchY: Float = 0f

        // Theo dõi xem launcher có thực sự gửi sự kiện trượt trang icon hay bị khóa bởi HyperOS
        private var hasSeenLauncherOffset: Boolean = false
        private var launcherOffsetsWorking: Boolean = false
        private var lastRawLauncherX: Float = 0.5f
        private var lastLauncherMoveMs: Long = 0L

        // Trạng thái cảm biến con quay hồi chuyển (Parallax)
        private var gyroShiftX: Float = 0f
        private var gyroShiftY: Float = 0f
        private var neutralRoll: Float = 0f
        private var neutralPitch: Float = 0f
        private var hasNeutralOrientation: Boolean = false
        private val rotationMatrix = FloatArray(9)
        private val remappedMatrix = FloatArray(9)
        private val orientationAngles = FloatArray(3)
        private var sensorsRegistered: Boolean = false
        private var isUsingAccelFallback: Boolean = false
        private var smoothAccelX: Float = 0f
        private var smoothAccelY: Float = 0f

        // Bộ vẽ GPU / Canvas
        private val drawPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private val matrix = Matrix()
        private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(210, 226, 232, 240)
            textAlign = Paint.Align.CENTER
            textSize = 42f
        }

        // Giữ tham chiếu mạnh để Android WeakHashMap không thu hồi listener
        private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (isDestroyed) return@OnSharedPreferenceChangeListener
            val prevVersion = settings.imageVersion
            settings = LiveWallpaperStore.load(this@MiPadScrollingWallpaperService)
            if (key == LiveWallpaperStore.KEY_IMAGE_VERSION && settings.imageVersion != prevVersion) {
                requestLoadBitmap(withCrossfade = isVisibleSurface)
            } else {
                updateSensorRegistration()
                if (settings.scrollMode == LiveScrollMode.GYRO_ONLY) {
                    targetBaseX = 0.5f
                }
                startLoopIfNeeded()
                drawFrameNow()
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder?) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)
            setOffsetNotificationsEnabled(true)
            prefs.registerOnSharedPreferenceChangeListener(prefListener)
            requestLoadBitmap(withCrossfade = false)
        }

        override fun onSurfaceChanged(holder: SurfaceHolder?, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            viewWidth = width
            viewHeight = height
            if (activeBitmap == null) {
                requestLoadBitmap(withCrossfade = false)
            } else {
                drawFrameNow()
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            isVisibleSurface = visible
            if (visible) {
                hasNeutralOrientation = false // Tự lấy lại góc cầm máy tự nhiên mỗi lần về màn hình chính
                updateSensorRegistration()
                if (activeBitmap == null) {
                    requestLoadBitmap(withCrossfade = false)
                }
                startLoopIfNeeded()
                drawFrameNow()
            } else {
                unregisterSensors()
                stopLoop()
            }
        }

        override fun onOffsetsChanged(
            xOffset: Float,
            yOffset: Float,
            xOffsetStep: Float,
            yOffsetStep: Float,
            xPixelOffset: Int,
            yPixelOffset: Int
        ) {
            super.onOffsetsChanged(xOffset, yOffset, xOffsetStep, yOffsetStep, xPixelOffset, yPixelOffset)
            if (!xOffset.isFinite()) return
            if (settings.scrollMode != LiveScrollMode.AUTO_HYBRID) return

            val clamped = xOffset.coerceIn(0f, 1f)
            if (!hasSeenLauncherOffset) {
                hasSeenLauncherOffset = true
                lastRawLauncherX = clamped
                // Nếu chỉ có 1 trang duy nhất hoặc chưa dịch chuyển, giữ vị trí trung tâm ban đầu
                return
            }

            if (abs(clamped - lastRawLauncherX) > 0.004f) {
                launcherOffsetsWorking = true
                lastLauncherMoveMs = System.currentTimeMillis()
                lastRawLauncherX = clamped
                touchX = clamped // Đồng bộ để không bị giật khi chuyển qua lại
                targetBaseX = clamped
                startLoopIfNeeded()
            }
        }

        override fun onTouchEvent(event: MotionEvent?) {
            if (event == null || !event.x.isFinite() || !event.y.isFinite()) return
            if (settings.scrollMode == LiveScrollMode.GYRO_ONLY) return

            val allowTouch = settings.scrollMode == LiveScrollMode.TOUCH_ONLY ||
                !launcherOffsetsWorking ||
                (System.currentTimeMillis() - lastLauncherMoveMs > 1200L)

            if (!allowTouch) return

            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    lastTouchX = event.x
                    lastTouchY = event.y
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.x - lastTouchX
                    val dy = event.y - lastTouchY
                    lastTouchX = event.x
                    lastTouchY = event.y

                    if (viewWidth > 0 && abs(dx) > abs(dy) * 0.55f) {
                        val sensitivity = 1.35f
                        touchX = (touchX - (dx / viewWidth.toFloat()) * sensitivity).coerceIn(0f, 1f)
                        targetBaseX = touchX
                        startLoopIfNeeded()
                    }
                }
            }
        }

        override fun onSensorChanged(event: SensorEvent?) {
            if (event == null || !isVisibleSurface || !settings.enableParallax) return

            val strength = settings.parallaxStrength
            var targetShiftX = 0f
            var targetShiftY = 0f

            if (!isUsingAccelFallback && event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
                    ?: Surface.ROTATION_0
                val axisX: Int
                val axisY: Int
                when (rotation) {
                    Surface.ROTATION_90 -> {
                        axisX = SensorManager.AXIS_Y
                        axisY = SensorManager.AXIS_MINUS_X
                    }
                    Surface.ROTATION_180 -> {
                        axisX = SensorManager.AXIS_MINUS_X
                        axisY = SensorManager.AXIS_MINUS_Y
                    }
                    Surface.ROTATION_270 -> {
                        axisX = SensorManager.AXIS_MINUS_Y
                        axisY = SensorManager.AXIS_X
                    }
                    else -> {
                        axisX = SensorManager.AXIS_X
                        axisY = SensorManager.AXIS_Y
                    }
                }
                SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remappedMatrix)
                SensorManager.getOrientation(remappedMatrix, orientationAngles)

                val pitch = orientationAngles[1]
                val roll = orientationAngles[2]

                if (!hasNeutralOrientation) {
                    neutralPitch = pitch
                    neutralRoll = roll
                    hasNeutralOrientation = true
                } else {
                    // Tự cân chỉnh chậm về góc cầm mới để không bị kẹt ở rìa khi đổi tư thế
                    neutralPitch += normalizeAngle(pitch - neutralPitch) * 0.015f
                    neutralRoll += normalizeAngle(roll - neutralRoll) * 0.015f
                }

                val deltaRoll = normalizeAngle(roll - neutralRoll).coerceIn(-0.45f, 0.45f)
                val deltaPitch = normalizeAngle(pitch - neutralPitch).coerceIn(-0.45f, 0.45f)

                targetShiftX = (deltaRoll / 0.45f) * 0.28f * strength
                targetShiftY = (deltaPitch / 0.45f) * 0.35f * strength
            } else if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
                    ?: Surface.ROTATION_0
                val ax: Float
                val ay: Float
                when (rotation) {
                    Surface.ROTATION_90 -> {
                        ax = -event.values[1]
                        ay = event.values[0]
                    }
                    Surface.ROTATION_180 -> {
                        ax = -event.values[0]
                        ay = -event.values[1]
                    }
                    Surface.ROTATION_270 -> {
                        ax = event.values[1]
                        ay = -event.values[0]
                    }
                    else -> {
                        ax = event.values[0]
                        ay = event.values[1]
                    }
                }
                smoothAccelX += (ax - smoothAccelX) * 0.1f
                smoothAccelY += (ay - smoothAccelY) * 0.1f
                targetShiftX = (-smoothAccelX / 9.8f).coerceIn(-0.6f, 0.6f) * 0.25f * strength
                targetShiftY = (smoothAccelY / 9.8f).coerceIn(-0.6f, 0.6f) * 0.20f * strength
            }

            if (abs(targetShiftX - gyroShiftX) > 0.002f || abs(targetShiftY - gyroShiftY) > 0.002f) {
                gyroShiftX = targetShiftX
                gyroShiftY = targetShiftY
                startLoopIfNeeded()
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
            // Không cần xử lý thêm
        }

        override fun doFrame(frameTimeNanos: Long) {
            if (!isVisibleSurface || isDestroyed) {
                isLoopRunning = false
                return
            }

            val dt = if (lastFrameNanos == 0L) {
                1f / 60f
            } else {
                ((frameTimeNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
            }
            lastFrameNanos = frameTimeNanos

            val baseGoalX = if (settings.scrollMode == LiveScrollMode.GYRO_ONLY) 0.5f else targetBaseX
            val goalX = (baseGoalX + if (settings.enableParallax) gyroShiftX else 0f).coerceIn(0f, 1f)
            val goalY = (0.5f + if (settings.enableParallax) gyroShiftY else 0f).coerceIn(0f, 1f)

            // Hệ số nội suy mũ: mượt đều bất kể màn hình đang chạy 60Hz, 120Hz hay 144Hz
            val smoothAlpha = 1f - exp(-10f * dt)
            currentX += (goalX - currentX) * smoothAlpha
            currentY += (goalY - currentY) * smoothAlpha

            if (crossfadeAlpha < 1f) {
                crossfadeAlpha = (crossfadeAlpha + dt / 0.45f).coerceAtMost(1f)
                if (crossfadeAlpha >= 1f) {
                    fadingBitmap?.recycle()
                    fadingBitmap = null
                }
            }

            drawFrameNow()

            val stillMoving = abs(goalX - currentX) > 0.0006f ||
                abs(goalY - currentY) > 0.0006f ||
                crossfadeAlpha < 1f

            if (stillMoving) {
                choreographer.postFrameCallback(this)
            } else {
                currentX = goalX
                currentY = goalY
                isLoopRunning = false
                lastFrameNanos = 0L
            }
        }

        override fun onDestroy() {
            isDestroyed = true
            stopLoop()
            unregisterSensors()
            prefs.unregisterOnSharedPreferenceChangeListener(prefListener)
            decodeExecutor.shutdownNow()
            mainHandler.removeCallbacksAndMessages(null)
            activeBitmap?.recycle()
            activeBitmap = null
            fadingBitmap?.recycle()
            fadingBitmap = null
            super.onDestroy()
        }

        private fun requestLoadBitmap(withCrossfade: Boolean) {
            if (isDestroyed) return
            val targetW = viewWidth.coerceAtLeast(MiPad6ProProfile.LANDSCAPE_WIDTH)
            val targetH = viewHeight.coerceAtLeast(MiPad6ProProfile.LANDSCAPE_HEIGHT)

            try {
                decodeExecutor.execute {
                    val decoded = LiveWallpaperBridge.loadBestBitmap(
                        this@MiPadScrollingWallpaperService,
                        targetW,
                        targetH
                    )
                    mainHandler.post {
                        if (isDestroyed) {
                            decoded?.recycle()
                            return@post
                        }
                        if (decoded == null) {
                            drawFrameNow()
                            return@post
                        }

                        if (withCrossfade && activeBitmap != null && isVisibleSurface) {
                            fadingBitmap?.recycle()
                            fadingBitmap = activeBitmap
                            activeBitmap = decoded
                            crossfadeAlpha = 0f
                            startLoopIfNeeded()
                        } else {
                            fadingBitmap?.recycle()
                            fadingBitmap = null
                            activeBitmap?.recycle()
                            activeBitmap = decoded
                            crossfadeAlpha = 1f
                            drawFrameNow()
                        }
                    }
                }
            } catch (_: Exception) {
                // Bỏ qua nếu executor đã đóng khi destroy
            }
        }

        private fun startLoopIfNeeded() {
            if (!isVisibleSurface || isDestroyed || isLoopRunning) return
            isLoopRunning = true
            lastFrameNanos = 0L
            choreographer.postFrameCallback(this)
        }

        private fun stopLoop() {
            if (!isLoopRunning) return
            choreographer.removeFrameCallback(this)
            isLoopRunning = false
            lastFrameNanos = 0L
        }

        private fun updateSensorRegistration() {
            if (isVisibleSurface && settings.enableParallax) {
                if (!sensorsRegistered && sensorManager != null) {
                    val rotSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
                    val targetSensor = if (rotSensor != null) {
                        isUsingAccelFallback = false
                        rotSensor
                    } else {
                        isUsingAccelFallback = true
                        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
                    }
                    if (targetSensor != null) {
                        sensorManager.registerListener(
                            this,
                            targetSensor,
                            SensorManager.SENSOR_DELAY_GAME
                        )
                        sensorsRegistered = true
                    }
                }
            } else {
                unregisterSensors()
                gyroShiftX = 0f
                gyroShiftY = 0f
            }
        }

        private fun unregisterSensors() {
            if (sensorsRegistered) {
                sensorManager?.unregisterListener(this)
                sensorsRegistered = false
            }
        }

        private fun drawFrameNow() {
            if (isDestroyed) return
            val holder = surfaceHolder ?: return
            var canvas: Canvas? = null
            try {
                canvas = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    try {
                        holder.lockHardwareCanvas()
                    } catch (_: Exception) {
                        holder.lockCanvas()
                    }
                } else {
                    holder.lockCanvas()
                }
                if (canvas == null) return

                val w = canvas.width
                val h = canvas.height
                if (w <= 0 || h <= 0) return

                val current = activeBitmap
                val fading = fadingBitmap

                if (current == null || current.isRecycled) {
                    drawPlaceholder(canvas, w, h)
                } else if (fading != null && !fading.isRecycled && crossfadeAlpha < 1f) {
                    drawPaint.alpha = 255
                    drawBitmapPanned(canvas, fading, w, h)
                    drawPaint.alpha = (crossfadeAlpha * 255f).roundToInt().coerceIn(0, 255)
                    drawBitmapPanned(canvas, current, w, h)
                    drawPaint.alpha = 255
                } else {
                    drawPaint.alpha = 255
                    drawBitmapPanned(canvas, current, w, h)
                }

                // Lớp phủ tối dịu tùy chỉnh giúp icon màn hình chính luôn nổi bật
                if (settings.dimOverlay > 0.005f) {
                    val alpha = (settings.dimOverlay * 255f).roundToInt().coerceIn(0, 140)
                    canvas.drawColor(Color.argb(alpha, 5, 8, 15))
                }
            } catch (_: Exception) {
                // Tránh crash khi bề mặt Surface tạm thời bị hủy lúc xoay màn hình
            } finally {
                if (canvas != null) {
                    try {
                        holder.unlockCanvasAndPost(canvas)
                    } catch (_: Exception) {
                        // Bỏ qua nếu Surface đã đóng
                    }
                }
            }
        }

        private fun drawBitmapPanned(canvas: Canvas, bmp: Bitmap, viewW: Int, viewH: Int) {
            val bmpW = bmp.width.toFloat()
            val bmpH = bmp.height.toFloat()
            if (bmpW <= 0f || bmpH <= 0f) return

            val scrollRange = settings.scrollRange
            val parallaxPad = if (settings.enableParallax) {
                0.04f + 0.06f * settings.parallaxStrength
            } else {
                0f
            }

            // Đảm bảo ảnh luôn tràn viền + đủ biên độ trượt ngang & nghiêng dọc (không bao giờ hở viền đen)
            val baseScale = max(viewW.toFloat() / bmpW, viewH.toFloat() / bmpH)
            val scale = maxOf(
                baseScale,
                (viewW * (1f + scrollRange)) / bmpW,
                (viewH * (1f + parallaxPad)) / bmpH
            )

            val drawnW = bmpW * scale
            val drawnH = bmpH * scale
            val maxPanX = (drawnW - viewW).coerceAtLeast(0f)
            val maxPanY = (drawnH - viewH).coerceAtLeast(0f)

            val normX = (if (settings.reverseScroll) 1f - currentX else currentX).coerceIn(0f, 1f)
            val normY = currentY.coerceIn(0f, 1f)

            val tx = -normX * maxPanX
            val ty = -normY * maxPanY

            matrix.setScale(scale, scale)
            matrix.postTranslate(tx, ty)
            canvas.drawColor(Color.BLACK)
            canvas.drawBitmap(bmp, matrix, drawPaint)
        }

        private fun drawPlaceholder(canvas: Canvas, w: Int, h: Int) {
            val bgPaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    intArrayOf(
                        Color.rgb(11, 18, 32),
                        Color.rgb(30, 58, 95),
                        Color.rgb(11, 15, 23)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)
            canvas.drawText(
                "Mở Mi Pad 6 Pro Studio và bấm \"Đổi hình nền ngay\"",
                w / 2f,
                h / 2f,
                hintPaint
            )
        }

        private fun normalizeAngle(rad: Float): Float {
            var r = rad
            val twoPi = (2.0 * Math.PI).toFloat()
            val pi = Math.PI.toFloat()
            while (r > pi) r -= twoPi
            while (r < -pi) r += twoPi
            return r
        }
    }
}

// ==============================================================================
// 4. THẺ CÀI ĐẶT HÌNH NỀN ĐỘNG TRƯỢT MƯỢT (JETPACK COMPOSE)
// ==============================================================================

@Composable
fun LiveWallpaperSettingsCard() {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val lifecycleOwner = LocalLifecycleOwner.current

    var settings by remember { mutableStateOf(LiveWallpaperStore.load(context)) }
    var isActive by remember { mutableStateOf(LiveWallpaperBridge.isServiceActive(context)) }
    var hintMessage by remember { mutableStateOf("") }

    // Tự động kiểm tra lại trạng thái khi quay về từ màn hình chọn Hình nền động của HyperOS
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isActive = LiveWallpaperBridge.isServiceActive(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun updateSettings(transform: (LiveWallpaperSettings) -> LiveWallpaperSettings) {
        val next = transform(settings)
        settings = next
        LiveWallpaperStore.save(context, next)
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
                        Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Trượt nền mượt 144Hz (Live)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isActive) ComposeColor(0xFF065F46) else ComposeColor(0xFF475569)
                ) {
                    Text(
                        text = if (isActive) "Đang bật" else "Chưa bật",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        fontSize = 11.sp,
                        color = ComposeColor.White
                    )
                }
            }

            Text(
                text = "Vượt khóa cuộn nền HyperOS: trượt theo trang icon, vuốt ngón tay & nghiêng máy Parallax. Màn hình khóa vẫn đổi ảnh riêng bình thường.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        hintMessage = LiveWallpaperBridge.openLiveWallpaperPicker(context)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        if (isActive) Icons.Default.Check else Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (isActive) "Đang dùng (Cài lại)" else "Bật Hình nền động trượt",
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = {
                        LiveWallpaperStore.bumpImageVersion(context)
                        isActive = LiveWallpaperBridge.isServiceActive(context)
                        hintMessage = "Đã làm mới ảnh cho Hình nền động!"
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Đồng bộ lại", modifier = Modifier.size(18.dp))
                }
            }

            if (hintMessage.isNotBlank()) {
                Text(
                    text = hintMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

            // Chọn kiểu trượt
            Text(
                text = "Kiểu bắt chuyển động:",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiveScrollMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.scrollMode == mode,
                        onClick = { updateSettings { it.copy(scrollMode = mode) } },
                        label = { Text(mode.shortLabel, fontSize = 12.sp) }
                    )
                }
            }
            Text(
                text = settings.scrollMode.hint,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Thanh trượt độ rộng trượt ngang
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(6.dp))
                    Text("Biên độ trượt ngang", style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    text = "${(settings.scrollRange * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            Slider(
                value = settings.scrollRange,
                onValueChange = { v -> updateSettings { it.copy(scrollRange = v) } },
                valueRange = 0.10f..0.45f
            )

            // Công tắc nghiêng máy Parallax
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "Nghiêng máy Parallax (Con quay)",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Tự động tắt khi tắt màn hình để không tốn pin.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = settings.enableParallax,
                    onCheckedChange = { enabled ->
                        updateSettings { it.copy(enableParallax = enabled) }
                    }
                )
            }

            if (settings.enableParallax) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Độ nhạy nghiêng máy", style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "${(settings.parallaxStrength * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = settings.parallaxStrength,
                    onValueChange = { v -> updateSettings { it.copy(parallaxStrength = v) } },
                    valueRange = 0.15f..1.0f
                )
            }

            // Đảo chiều trượt + Làm tối nhẹ
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Đảo chiều trượt ngang", style = MaterialTheme.typography.bodySmall)
                Switch(
                    checked = settings.reverseScroll,
                    onCheckedChange = { rev ->
                        updateSettings { it.copy(reverseScroll = rev) }
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Làm tối nhẹ (dễ nhìn icon)", style = MaterialTheme.typography.bodySmall)
                Text(
                    text = "${(settings.dimOverlay * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Slider(
                value = settings.dimOverlay,
                onValueChange = { v -> updateSettings { it.copy(dimOverlay = v) } },
                valueRange = 0.0f..0.40f
            )
        }
    }
}

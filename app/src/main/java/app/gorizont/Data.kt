package app.gorizont

import android.content.*
import android.graphics.*
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.runtime.*
import java.io.File

data class App(val pkg: String, val cls: String, val name: String, val icon: Bitmap)

fun loadApps(c: Context): List<App> {
    val pm = c.packageManager
    return listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)
        .flatMap { pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(it), 0) }
        .distinctBy { it.activityInfo.packageName }
        .filter { it.activityInfo.packageName != c.packageName }
        .map {
            val d = it.loadIcon(pm)
            val b = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
            d.setBounds(0, 0, 96, 96); d.draw(Canvas(b))
            App(it.activityInfo.packageName, it.activityInfo.name, it.loadLabel(pm).toString(), b)
        }.sortedBy { it.name.lowercase() }
}

class Store(c: Context) {
    private val p = c.getSharedPreferences("s", 0)
    private var v by mutableIntStateOf(0)
    fun str(k: String, d: String = ""): String { v; return p.getString(k, d) ?: d }
    fun set(k: String, value: String) { p.edit().putString(k, value).apply(); v++ }
    fun list(k: String) = str(k).split(",").filter { it.isNotEmpty() }
    fun toggle(k: String, x: String) = set(k, (if (x in list(k)) list(k) - x else list(k) + x).joinToString(","))
    fun reset() { p.edit().clear().apply(); v++ }
}

/** Уменьшенное декодирование экономит память на слабых приставках. */
fun decode(path: String, maxW: Int = 1920): Bitmap? {
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, o)
    var s = 1
    while (o.outWidth / s > maxW || o.outHeight / s > maxW) s *= 2
    return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = s })
}

fun wallpaperFile(c: Context) = File(c.filesDir, "wallpaper")
fun draftFile(c: Context) = File(c.filesDir, "draft")

fun copyDraft(c: Context, uri: Uri): Boolean = runCatching {
    c.contentResolver.openInputStream(uri)!!.use { i -> draftFile(c).outputStream().use { i.copyTo(it) } }
    decode(draftFile(c).path, 320) != null
}.getOrDefault(false)

fun gallery(c: Context): List<Pair<String, Uri>> = runCatching {
    val base = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    val cols = arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME)
    c.contentResolver.query(base, cols, null, null, "date_added DESC")!!.use {
        buildList { while (it.moveToNext() && size < 100) add((it.getString(1) ?: "Фото") to ContentUris.withAppendedId(base, it.getLong(0))) }
    }
}.getOrDefault(emptyList())

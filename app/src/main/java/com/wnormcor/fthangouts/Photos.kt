package com.wnormcor.fthangouts

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.widget.ImageView
import java.io.File
import java.util.UUID

/**
 * Contact pictures. A small copy of the chosen image is kept in the app's private folder,
 * so it stays even if the original is removed; the database stores only the file name.
 */
object Photos {
    private const val MAX_SIDE = 512
    private val AVATAR_COLORS = intArrayOf(
        0xFF5C6BC0.toInt(), 0xFF26897E.toInt(), 0xFFD1603D.toInt(),
        0xFF8E5BB5.toInt(), 0xFF4A8C4E.toInt(), 0xFFC2527A.toInt(),
    )

    private fun file(context: Context, name: String) = File(context.filesDir, "photos/$name")

    /** Returns the name of the new file, or null if the picture cannot be read. */
    fun import(context: Context, uri: Uri): String? = try {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        // ImageDecoder also turns the picture according to its EXIF orientation.
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val width = info.size.width
            val height = info.size.height
            val longest = maxOf(width, height)
            if (longest > MAX_SIDE) {
                decoder.setTargetSize(maxOf(1, width * MAX_SIDE / longest), maxOf(1, height * MAX_SIDE / longest))
            }
        }
        val name = "${UUID.randomUUID()}.png"
        val target = file(context, name)
        target.parentFile?.mkdirs()
        target.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        name
    } catch (e: Exception) {
        null
    }

    fun delete(context: Context, name: String) {
        if (name.isNotEmpty()) file(context, name).delete()
    }

    /**
     * Shows the picture in a circle. Without one: the first letter of the name (or a silhouette
     * if the name is a number) on a colour that depends on the name.
     */
    fun show(view: ImageView, photo: String, name: String) {
        view.backgroundTintList = ColorStateList.valueOf(AVATAR_COLORS[Math.floorMod(name.hashCode(), AVATAR_COLORS.size)])
        val f = file(view.context, photo)
        val initial = name.firstOrNull()
        if (photo.isNotEmpty() && f.isFile) view.setImageURI(Uri.fromFile(f))
        else if (initial != null && initial.isLetter()) view.setImageDrawable(LetterDrawable(initial.uppercase()))
        else view.setImageResource(R.drawable.ic_person)
    }
}

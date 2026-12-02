// файл Photos.kt: [bonus_1] фото контактов
// уменьшенную копию выбранной картинки храним в личной папке приложения,
// копия остаётся, даже если оригинал удалён, в базе лежит только имя файла

package com.wnormcor.fthangouts                                         // пакет приложения

import android.content.Context                                          // доступ к папкам приложения
import android.content.res.ColorStateList                               // цвет в виде, пригодном для окраски фона
import android.graphics.Bitmap                                          // картинка в памяти
import android.graphics.ImageDecoder                                    // читаем файл картинки
import android.net.Uri                                                  // адрес файла
import android.widget.ImageView                                         // элемент экрана с картинкой
import java.io.File                                                     // файл на устройстве
import java.util.UUID                                                   // случайное неповторяющееся имя

object Photos {                                                         // один объект на всё приложение
    private const val MAX_SIDE = 512                                    // большая сторона копии в пикселях
    private val AVATAR_COLORS = intArrayOf(                             // [bonus_3] цвета кругов для контактов без фото
        0xFF5C6BC0.toInt(), 0xFF26897E.toInt(), 0xFFD1603D.toInt(),     // синий, бирюзовый, терракотовый
        0xFF8E5BB5.toInt(), 0xFF4A8C4E.toInt(), 0xFFC2527A.toInt(),     // фиолетовый, зелёный, розовый
    )

    // [35] file: полный путь к фото по имени, вызывается из остальных функций объекта
    // папка photos
    private fun file(context: Context, name: String) = File(context.filesDir, "photos/$name")

    // [59] import: копируем выбранную картинку, вызывается из [58] EditActivity.onActivityResult
    // возвращаем имя нового файла или null, если картинка не читается
    fun import(context: Context, uri: Uri): String? = try {             // любая ошибка чтения ведёт в catch
        // источник по адресу файла
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        // заодно картинка поворачивается по метке ориентации EXIF
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE         // обычная память, такую картинку можно сохранить
            val width = info.size.width                                 // ширина оригинала
            val height = info.size.height                               // высота оригинала
            val longest = maxOf(width, height)                          // большая сторона
            if (longest > MAX_SIDE) {                                   // большую картинку уменьшаем с сохранением пропорций
                // обе стороны не меньше 1 пикселя
                decoder.setTargetSize(maxOf(1, width * MAX_SIDE / longest), maxOf(1, height * MAX_SIDE / longest))
            }
        }
        val name = "${UUID.randomUUID()}.png"                           // новое случайное имя
        val target = file(context, name)                                // [35] file: куда пишем
        target.parentFile?.mkdirs()                                     // создаём папку, если папки нет
        // сохраняем, use закроет файл
        target.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        name                                                            // это значение вернёт функция
    } catch (e: Exception) {                                            // не картинка, нет доступа или не хватило места
        null                                                            // сообщаем о неудаче
    }

    // [51] delete: удаляем копию фото
    // вызывается из [50] Db.delete, [52] EditActivity.onCreate, [63] EditActivity.onDestroy, [60] EditActivity.replacePhoto
    fun delete(context: Context, name: String) {                        // получаем имя файла
        if (name.isNotEmpty()) file(context, name).delete()             // [35] file: пустое имя значит удалять нечего
    }

    // [34] show: показываем аватар в круге
    // без фото: первая буква имени или силуэт, если имя начинается не с буквы, цвет зависит от имени
    // вызывается из [33] MainActivity.getView, [45] DetailActivity.onResume, [53] EditActivity.showPhoto
    fun show(view: ImageView, photo: String, name: String) {            // элемент, имя файла и имя контакта
        // [bonus_3] обрезаем фото по кругу, в стиле это можно задать только с Android 12
        view.clipToOutline = true
        // [bonus_3] у одного имени цвет круга всегда один и тот же
        view.backgroundTintList = ColorStateList.valueOf(AVATAR_COLORS[Math.floorMod(name.hashCode(), AVATAR_COLORS.size)])
        val f = file(view.context, photo)                               // [35] file: путь к фото
        val initial = name.firstOrNull()                                // первый символ имени или null
        // есть файл: показываем фото
        if (photo.isNotEmpty() && f.isFile) view.setImageURI(Uri.fromFile(f))
        // [bonus_3] буква: [36] LetterDrawable.draw
        else if (initial != null && initial.isLetter()) view.setImageDrawable(LetterDrawable(initial.uppercase()))
        else view.setImageResource(R.drawable.ic_person)                // силуэт
    }
}

// файл LetterDrawable.kt: [bonus_3] картинка из одной буквы для круглого аватара

package com.wnormcor.fthangouts                                         // пакет приложения

import android.graphics.Canvas                                          // холст для рисования
import android.graphics.Color                                           // готовые цвета
import android.graphics.ColorFilter                                     // цветовой фильтр
import android.graphics.Paint                                           // настройки кисти: цвет, размер, выравнивание
import android.graphics.PixelFormat                                     // сведения о прозрачности
import android.graphics.drawable.Drawable                               // всё, что можно нарисовать внутри элемента

// рисуем одну белую букву по центру, цветной круг за буквой это фон элемента
class LetterDrawable(private val letter: String) : Drawable() {         // получаем букву
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {            // кисть со сглаживанием краёв
        color = Color.WHITE                                             // белый цвет
        textAlign = Paint.Align.CENTER                                  // заданная точка это середина текста
    }

    // [36] draw: система вызывает, когда аватар нужно нарисовать
    override fun draw(canvas: Canvas) {                                 // получаем холст
        paint.textSize = bounds.height() * 0.45f                        // высота буквы чуть меньше половины круга
        // опускаем базовую линию так, чтобы буква стояла по центру по высоте
        val baseline = bounds.exactCenterY() - (paint.ascent() + paint.descent()) / 2
        // рисуем букву
        canvas.drawText(letter, bounds.exactCenterX(), baseline, paint)
    }

    // [37] setAlpha: прозрачность, обязательный метод Drawable
    override fun setAlpha(alpha: Int) { paint.alpha = alpha }           // передаём кисти

    // [38] setColorFilter: фильтр цвета, обязательный метод Drawable
    // передаём кисти
    override fun setColorFilter(filter: ColorFilter?) { paint.colorFilter = filter }

    // [39] getOpacity: обязательный метод Drawable, хотя и устаревший
    @Deprecated("Required by Drawable")
    override fun getOpacity() = PixelFormat.TRANSLUCENT                 // вокруг буквы прозрачно
}

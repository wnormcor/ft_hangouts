// файл Events.kt: сообщения внутри приложения
// открытый экран узнаёт, что пришла SMS или изменился статус отправки, и перерисовывается

package com.wnormcor.fthangouts                                         // пакет приложения

import android.os.Handler                                               // очередь задач потока
import android.os.Looper                                                // главный поток: менять экран можно только из главного потока

// object значит, что экземпляр один на всё приложение
object Events {                                                         // список подписчиков и рассылка
    private val listeners = mutableSetOf<(Long) -> Unit>()              // подписчики: функции, получающие id контакта
    private val main = Handler(Looper.getMainLooper())                  // отправляет задачи в главный поток

    // [23] listen: подписка, вызывается из [22] MainActivity.onStart и [65] ChatActivity.onStart
    fun listen(l: (Long) -> Unit) { listeners.add(l) }                  // добавляем подписчика

    // [41] unlisten: отписка, вызывается из [40] MainActivity.onStop и [79] ChatActivity.onStop
    fun unlisten(l: (Long) -> Unit) { listeners.remove(l) }             // убираем подписчика

    // [84] messagesChanged: переписка контакта изменилась
    // вызывается из [80] SmsReceiver.onReceive и [85] SmsSentReceiver.onReceive
    fun messagesChanged(contactId: Long) {                              // получаем id контакта
        // в главном потоке вызываем копию списка, чтобы подписчик мог отписаться во время обхода
        main.post { listeners.toList().forEach { it(contactId) } }
    }
}

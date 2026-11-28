// файл SmsSentReceiver.kt: ответ модема на отправку SMS
// получатель объявлен в AndroidManifest.xml, поэтому статус сохраняется и после закрытия переписки

package com.wnormcor.fthangouts                                         // пакет приложения

import android.app.Activity                                             // здесь нужен только код успеха RESULT_OK
import android.app.PendingIntent                                        // отложенное сообщение, которое система отправит позже
import android.content.BroadcastReceiver                                // получатель системных сообщений
import android.content.Context                                          // доступ к приложению
import android.content.Intent                                           // сообщение с данными
import android.net.Uri                                                  // адрес, по которому различаются сообщения

// принимаем ответ по каждой части исходящей SMS
class SmsSentReceiver : BroadcastReceiver() {                           // объект живёт только во время обработки
    // [85] onReceive: модем сообщил результат отправки одной части
    override fun onReceive(context: Context, intent: Intent) {          // получаем контекст и ответ
        val messageId = intent.getLongExtra(EXTRA_MESSAGE_ID, 0L)       // номер сообщения в базе
        val db = Db.get(context)                                        // [26] Db.get: открываем базу
        if (resultCode != Activity.RESULT_OK) db.markFailed(messageId)  // [86] Db.markFailed: часть не ушла
        // [87] Db.markSent: ушла последняя часть, значит ушло всё сообщение
        else if (intent.getBooleanExtra(EXTRA_LAST_PART, false)) db.markSent(messageId)
        // [84] Events.messagesChanged: перерисовываем открытую переписку
        Events.messagesChanged(intent.getLongExtra(EXTRA_CONTACT_ID, 0L))
    }

    companion object {                                                  // общее для всех экземпляров
        private const val EXTRA_MESSAGE_ID = "message_id"               // ключ номера сообщения
        private const val EXTRA_CONTACT_ID = "contact_id"               // ключ номера контакта
        private const val EXTRA_LAST_PART = "last_part"                 // ключ признака последней части

        // [76] intents: по одному отложенному сообщению на каждую часть SMS
        // разные адреса data не дают сообщениям заменить друг друга, вызывается из [75] ChatActivity.transmit
        fun intents(context: Context, contactId: Long, messageId: Long, parts: Int) =
            ArrayList((0 until parts).map { part ->                     // перебираем номера частей с нуля
                // адресуем сообщение этому классу
                val intent = Intent(context, SmsSentReceiver::class.java)
                    // уникальный адрес части
                    .setData(Uri.parse("fthangouts://sent/$messageId/$part"))
                    .putExtra(EXTRA_MESSAGE_ID, messageId)              // кладём номер сообщения
                    .putExtra(EXTRA_CONTACT_ID, contactId)              // кладём номер контакта
                    .putExtra(EXTRA_LAST_PART, part == parts - 1)       // отмечаем последнюю часть
                // CANCEL_CURRENT: запоздавший ответ прошлой попытки не меняет повторную отправку
                PendingIntent.getBroadcast(                             // заворачиваем в отложенное сообщение
                    context, 0, intent,
                    // IMMUTABLE: содержимое менять нельзя, ONE_SHOT: срабатывает один раз
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_CANCEL_CURRENT
                )
            })
    }
}

// файл SmsReceiver.kt: приём входящих SMS
// система будит этот класс, даже когда приложение закрыто, так задано в AndroidManifest.xml

package com.wnormcor.fthangouts                                         // пакет приложения

import android.content.BroadcastReceiver                                // получатель системных сообщений
import android.content.Context                                          // доступ к приложению
import android.content.Intent                                           // системное сообщение с данными
import android.provider.Telephony                                       // разбор входящих SMS

// сохраняем входящую SMS
// [bonus_2] незнакомый отправитель становится новым контактом, именем служит номер
class SmsReceiver : BroadcastReceiver() {                               // объект живёт только во время обработки
    // [80] onReceive: вызывается системой при получении SMS
    override fun onReceive(context: Context, intent: Intent) {          // получаем контекст и сообщение
        // чужие сообщения пропускаем
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        // длинная SMS приходит несколькими частями
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        val db = Db.get(context)                                        // [26] Db.get: открываем базу
        // складываем части по отправителю, from это номер, sms это список частей
        parts.groupBy { it.originatingAddress.orEmpty() }.forEach { (from, sms) ->
            if (from.isEmpty()) return@forEach                          // без отправителя сохранить некуда
            // [81] Db.findByPhone: ищем контакт с таким номером
            // [bonus_2] не нашли: [54] Db.insert: создаём контакт, имя и телефон это номер отправителя
            val contactId = db.findByPhone(from)?.id ?: db.insert(
                Contact(firstName = from, lastName = "", phone = from, email = "", address = "")
            )
            // [74] Db.addMessage: склеиваем текст частей и сохраняем как входящее
            db.addMessage(contactId, sms.joinToString("") { it.messageBody.orEmpty() }, incoming = true)
            Events.messagesChanged(contactId)                           // [84] Events.messagesChanged: сообщаем открытому экрану
        }
    }
}

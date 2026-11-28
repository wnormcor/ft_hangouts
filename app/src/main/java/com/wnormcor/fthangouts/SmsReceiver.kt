package com.wnormcor.fthangouts

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

/** Stores incoming SMS. An unknown sender becomes a new contact named after the number. */
class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        val db = Db.get(context)
        parts.groupBy { it.originatingAddress.orEmpty() }.forEach { (from, sms) ->
            if (from.isEmpty()) return@forEach
            val contactId = db.findByPhone(from)?.id ?: db.insert(
                Contact(firstName = from, lastName = "", phone = from, email = "", address = "")
            )
            db.addMessage(contactId, sms.joinToString("") { it.messageBody.orEmpty() }, incoming = true)
            Events.messagesChanged(contactId)
        }
    }
}

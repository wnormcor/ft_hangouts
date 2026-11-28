package com.wnormcor.fthangouts

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

/** Stores incoming SMS that come from a saved contact. Others are ignored. */
class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        val db = Db.get(context)
        parts.groupBy { it.originatingAddress.orEmpty() }.forEach { (from, sms) ->
            val contact = db.findByPhone(from) ?: return@forEach
            db.addMessage(contact.id, sms.joinToString("") { it.messageBody.orEmpty() }, incoming = true)
            Events.messagesChanged(contact.id)
        }
    }
}

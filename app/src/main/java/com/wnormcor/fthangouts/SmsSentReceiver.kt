package com.wnormcor.fthangouts

import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Gets the modem's answer for every part of an outgoing SMS. It is declared in the manifest,
 * so the status is saved even if the chat has been closed in the meantime.
 */
class SmsSentReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val messageId = intent.getLongExtra(EXTRA_MESSAGE_ID, 0L)
        val db = Db.get(context)
        if (resultCode != Activity.RESULT_OK) db.markFailed(messageId)
        else if (intent.getBooleanExtra(EXTRA_LAST_PART, false)) db.markSent(messageId)
        Events.messagesChanged(intent.getLongExtra(EXTRA_CONTACT_ID, 0L))
    }

    companion object {
        private const val EXTRA_MESSAGE_ID = "message_id"
        private const val EXTRA_CONTACT_ID = "contact_id"
        private const val EXTRA_LAST_PART = "last_part"

        /** One PendingIntent per part; the unique data URI keeps them from replacing each other. */
        fun intents(context: Context, contactId: Long, messageId: Long, parts: Int) =
            ArrayList((0 until parts).map { part ->
                val intent = Intent(context, SmsSentReceiver::class.java)
                    .setData(Uri.parse("fthangouts://sent/$messageId/$part"))
                    .putExtra(EXTRA_MESSAGE_ID, messageId)
                    .putExtra(EXTRA_CONTACT_ID, contactId)
                    .putExtra(EXTRA_LAST_PART, part == parts - 1)
                // CANCEL_CURRENT: late answers to an earlier attempt must not change a retried message.
                PendingIntent.getBroadcast(
                    context, 0, intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_CANCEL_CURRENT
                )
            })
    }
}

package com.wnormcor.fthangouts

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.telephony.SmsManager
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import java.text.DateFormat
import java.util.Date

class ChatActivity : BaseActivity() {
    private var contact: Contact? = null
    private var messages: List<Message> = emptyList()
    private lateinit var list: ListView
    private lateinit var input: EditText
    private val timeFormat = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)

    private val adapter = object : BaseAdapter() {
        override fun getCount() = messages.size
        override fun getItem(position: Int) = messages[position]
        override fun getItemId(position: Int) = messages[position].id
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val v = convertView ?: layoutInflater.inflate(R.layout.item_message, parent, false)
            val m = messages[position]
            val bubble = v.findViewById<LinearLayout>(R.id.bubble)
            val sender = if (m.incoming) contact?.displayName.orEmpty() else getString(R.string.me)
            v.findViewById<TextView>(R.id.sender).text = sender
            v.findViewById<TextView>(R.id.body).text = m.body
            v.findViewById<TextView>(R.id.time).text = timeFormat.format(Date(m.time))
            bubble.setBackgroundResource(if (m.incoming) R.drawable.bubble_in else R.drawable.bubble_out)
            (bubble.layoutParams as LinearLayout.LayoutParams).gravity =
                if (m.incoming) Gravity.START else Gravity.END
            (v as LinearLayout).gravity = if (m.incoming) Gravity.START else Gravity.END
            return v
        }
    }

    private val listener: (Long) -> Unit = { id -> if (id == contact?.id) reload() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat)
        actionBar?.setDisplayHomeAsUpEnabled(true)
        contact = Db.get(this).contact(intent.getLongExtra(MainActivity.EXTRA_ID, 0L))
        if (contact == null) { finish(); return }
        title = contact!!.displayName
        list = findViewById(R.id.list)
        input = findViewById(R.id.input)
        list.adapter = adapter
        findViewById<Button>(R.id.send).setOnClickListener { send() }
    }

    override fun onStart() {
        super.onStart()
        Events.listen(listener)
        reload()
    }

    override fun onStop() {
        super.onStop()
        Events.unlisten(listener)
    }

    private fun reload() {
        val c = contact ?: return
        messages = Db.get(this).messages(c.id)
        adapter.notifyDataSetChanged()
        findViewById<View>(R.id.empty).visibility = if (messages.isEmpty()) View.VISIBLE else View.GONE
        list.setSelection(messages.size - 1)
    }

    private fun send() {
        val text = input.text.toString().trim()
        if (text.isEmpty()) return
        if (checkSelfPermission(Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.SEND_SMS), 2)
            Toast.makeText(this, R.string.sms_permission_needed, Toast.LENGTH_SHORT).show()
            return
        }
        val c = contact ?: return
        try {
            val sms = getSystemService(SmsManager::class.java)
            sms.sendMultipartTextMessage(c.phone, null, sms.divideMessage(text), null, null)
            Db.get(this).addMessage(c.id, text, incoming = false)
            input.setText("")
            reload()
        } catch (e: Exception) {
            Toast.makeText(this, R.string.sms_failed, Toast.LENGTH_SHORT).show()
        }
    }
}

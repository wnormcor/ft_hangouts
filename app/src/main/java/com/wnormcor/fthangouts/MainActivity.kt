package com.wnormcor.fthangouts

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ListView
import android.widget.TextView

class MainActivity : BaseActivity() {
    private lateinit var list: ListView
    private lateinit var empty: TextView
    private lateinit var warning: TextView
    private var contacts: List<Contact> = emptyList()

    private val adapter = object : BaseAdapter() {
        override fun getCount() = contacts.size
        override fun getItem(position: Int) = contacts[position]
        override fun getItemId(position: Int) = contacts[position].id
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val v = convertView ?: layoutInflater.inflate(R.layout.item_contact, parent, false)
            val c = contacts[position]
            v.findViewById<TextView>(R.id.name).text = c.displayName
            v.findViewById<TextView>(R.id.phone).text = c.phone
            Photos.show(v.findViewById(R.id.photo), c.photo)
            return v
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        title = getString(R.string.contacts)
        list = findViewById(R.id.list)
        empty = findViewById(R.id.empty)
        list.adapter = adapter
        list.setOnItemClickListener { _, _, _, id ->
            startActivity(Intent(this, DetailActivity::class.java).putExtra(EXTRA_ID, id))
        }
        warning = findViewById(R.id.sms_warning)
        warning.setOnClickListener { requestSmsPermissions(REQUEST_FROM_WARNING) }
        if (savedInstanceState == null) requestSmsPermissions(REQUEST_AT_START)
    }

    private fun requestSmsPermissions(requestCode: Int) {
        requestPermissions(arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.SEND_SMS), requestCode)
    }

    private fun canReceiveSms() =
        checkSelfPermission(Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        // After repeated refusals Android shows no dialog any more: only the settings screen can help.
        if (requestCode == REQUEST_FROM_WARNING && grantResults.isNotEmpty() && !canReceiveSms() &&
            !shouldShowRequestPermissionRationale(Manifest.permission.RECEIVE_SMS)
        ) {
            val uri = Uri.fromParts("package", packageName, null)
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri))
        }
    }

    // An SMS from an unknown number adds a contact while the list may be on screen.
    private val listener: (Long) -> Unit = { reload() }

    override fun onStart() {
        super.onStart()
        Events.listen(listener)
    }

    override fun onStop() {
        super.onStop()
        Events.unlisten(listener)
    }

    private fun reload() {
        contacts = Db.get(this).allContacts()
        adapter.notifyDataSetChanged()
        empty.visibility = if (contacts.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onResume() {
        super.onResume()
        reload()
        // onResume also runs after the permission dialog and after returning from the settings.
        warning.visibility = if (canReceiveSms()) View.GONE else View.VISIBLE
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main, menu)
        return super.onCreateOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.action_add) {
            startActivity(Intent(this, EditActivity::class.java))
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    companion object {
        const val EXTRA_ID = "contact_id"
        private const val REQUEST_AT_START = 1
        private const val REQUEST_FROM_WARNING = 3
    }
}

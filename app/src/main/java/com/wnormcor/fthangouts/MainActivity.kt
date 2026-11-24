package com.wnormcor.fthangouts

import android.Manifest
import android.content.Intent
import android.os.Bundle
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
        if (savedInstanceState == null) {
            requestPermissions(arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.SEND_SMS), 1)
        }
    }

    override fun onResume() {
        super.onResume()
        contacts = Db.get(this).allContacts()
        adapter.notifyDataSetChanged()
        empty.visibility = if (contacts.isEmpty()) View.VISIBLE else View.GONE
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

    companion object { const val EXTRA_ID = "contact_id" }
}

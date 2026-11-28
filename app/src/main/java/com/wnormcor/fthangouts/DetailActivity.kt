package com.wnormcor.fthangouts

import android.Manifest
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Button
import android.widget.TextView
import android.widget.Toast

class DetailActivity : BaseActivity() {
    private var contactId = 0L
    private var contact: Contact? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)
        actionBar?.setDisplayHomeAsUpEnabled(true)
        contactId = intent.getLongExtra(MainActivity.EXTRA_ID, 0L)
        findViewById<Button>(R.id.message).setOnClickListener {
            startActivity(Intent(this, ChatActivity::class.java).putExtra(MainActivity.EXTRA_ID, contactId))
        }
        findViewById<Button>(R.id.call).setOnClickListener {
            if (checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
                openPhone(Intent.ACTION_CALL)
            } else {
                requestPermissions(arrayOf(Manifest.permission.CALL_PHONE), REQUEST_CALL)
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        if (requestCode != REQUEST_CALL || grantResults.isEmpty()) return
        // Without the permission the dialer still opens with the number filled in.
        val granted = grantResults[0] == PackageManager.PERMISSION_GRANTED
        openPhone(if (granted) Intent.ACTION_CALL else Intent.ACTION_DIAL)
    }

    /** ACTION_CALL starts the call at once, ACTION_DIAL only shows the number. */
    private fun openPhone(action: String) {
        // Read from the database: the permission answer may arrive before onResume.
        val c = Db.get(this).contact(contactId) ?: return
        try {
            startActivity(Intent(action, Uri.fromParts("tel", c.phone, null)))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.call_failed, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        val c = Db.get(this).contact(contactId)
        if (c == null) { finish(); return }
        contact = c
        title = c.displayName
        Photos.show(findViewById(R.id.photo), c.photo, c.displayName)
        findViewById<TextView>(R.id.first_name).text = c.firstName
        findViewById<TextView>(R.id.last_name).text = c.lastName.ifEmpty { "—" }
        findViewById<TextView>(R.id.phone).text = c.phone
        findViewById<TextView>(R.id.email).text = c.email.ifEmpty { "—" }
        findViewById<TextView>(R.id.address).text = c.address.ifEmpty { "—" }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.detail, menu)
        return super.onCreateOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.action_edit -> {
            startActivity(Intent(this, EditActivity::class.java).putExtra(MainActivity.EXTRA_ID, contactId)); true
        }
        R.id.action_delete -> { confirmDelete(); true }
        else -> super.onOptionsItemSelected(item)
    }

    private fun confirmDelete() {
        val c = contact ?: return
        AlertDialog.Builder(this)
            .setMessage(getString(R.string.delete_confirm, c.displayName))
            .setPositiveButton(R.string.delete) { _, _ -> Db.get(this).delete(c.id); finish() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    companion object { private const val REQUEST_CALL = 4 }
}

package com.wnormcor.fthangouts

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast

class EditActivity : BaseActivity() {
    private var contactId = 0L

    // File names of the saved picture and of the one shown now; they differ until "Save".
    private var originalPhoto = ""
    private var photo = ""
    private var saved = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit)
        actionBar?.setDisplayHomeAsUpEnabled(true)
        contactId = intent.getLongExtra(MainActivity.EXTRA_ID, 0L)
        title = getString(if (contactId == 0L) R.string.add_contact else R.string.edit_contact)

        val first = findViewById<EditText>(R.id.first_name)
        val last = findViewById<EditText>(R.id.last_name)
        val phone = findViewById<EditText>(R.id.phone).apply { inputType = InputType.TYPE_CLASS_PHONE }
        val email = findViewById<EditText>(R.id.email)
        val address = findViewById<EditText>(R.id.address)

        val existing = if (contactId != 0L) Db.get(this).contact(contactId) else null
        originalPhoto = existing?.photo.orEmpty()
        photo = savedInstanceState?.getString(STATE_PHOTO) ?: originalPhoto
        if (savedInstanceState == null) existing?.let {
            first.setText(it.firstName); last.setText(it.lastName); phone.setText(it.phone)
            email.setText(it.email); address.setText(it.address)
        }

        showPhoto()
        findViewById<ImageView>(R.id.photo).setOnClickListener { choosePhoto() }
        findViewById<Button>(R.id.choose_photo).setOnClickListener { choosePhoto() }
        findViewById<Button>(R.id.remove_photo).setOnClickListener { replacePhoto("") }

        findViewById<Button>(R.id.save).setOnClickListener {
            val c = Contact(
                contactId, first.text.toString().trim(), last.text.toString().trim(),
                phone.text.toString().trim(), email.text.toString().trim(), address.text.toString().trim(),
                photo,
            )
            if (c.firstName.isEmpty() || c.phone.isEmpty()) {
                Toast.makeText(this, R.string.required_fields, Toast.LENGTH_SHORT).show()
            } else {
                val db = Db.get(this)
                if (contactId == 0L) db.insert(c) else db.update(c)
                if (originalPhoto != photo) Photos.delete(this, originalPhoto)
                saved = true
                finish()
            }
        }
    }

    // The typed name is restored after onCreate; the avatar letter depends on it.
    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        showPhoto()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_PHOTO, photo)
    }

    override fun onDestroy() {
        // Leaving without "Save": the newly copied picture is not needed.
        if (isFinishing && !saved && photo != originalPhoto) Photos.delete(this, photo)
        super.onDestroy()
    }

    /** The system file picker needs no permission: it gives access to the chosen image only. */
    private fun choosePhoto() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType("image/*")
        try {
            startActivityForResult(intent, REQUEST_PHOTO)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.photo_failed, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_PHOTO || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        val name = Photos.import(this, uri)
        if (name == null) Toast.makeText(this, R.string.photo_failed, Toast.LENGTH_SHORT).show()
        else replacePhoto(name)
    }

    private fun replacePhoto(name: String) {
        if (photo != originalPhoto) Photos.delete(this, photo)
        photo = name
        showPhoto()
    }

    private fun showPhoto() {
        val name = findViewById<EditText>(R.id.first_name).text.toString().trim()
        Photos.show(findViewById(R.id.photo), photo, name)
        findViewById<View>(R.id.remove_photo).visibility = if (photo.isEmpty()) View.GONE else View.VISIBLE
    }

    companion object {
        private const val REQUEST_PHOTO = 5
        private const val STATE_PHOTO = "photo"
    }
}

package com.wnormcor.fthangouts

import android.os.Bundle
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.Toast

class EditActivity : BaseActivity() {
    private var contactId = 0L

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

        if (savedInstanceState == null && contactId != 0L) {
            Db.get(this).contact(contactId)?.let {
                first.setText(it.firstName); last.setText(it.lastName); phone.setText(it.phone)
                email.setText(it.email); address.setText(it.address)
            }
        }

        findViewById<Button>(R.id.save).setOnClickListener {
            val c = Contact(
                contactId, first.text.toString().trim(), last.text.toString().trim(),
                phone.text.toString().trim(), email.text.toString().trim(), address.text.toString().trim(),
            )
            if (c.firstName.isEmpty() || c.phone.isEmpty()) {
                Toast.makeText(this, R.string.required_fields, Toast.LENGTH_SHORT).show()
            } else {
                val db = Db.get(this)
                if (contactId == 0L) db.insert(c) else db.update(c)
                finish()
            }
        }
    }
}

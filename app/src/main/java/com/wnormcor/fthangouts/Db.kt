package com.wnormcor.fthangouts

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.telephony.PhoneNumberUtils
import android.telephony.TelephonyManager
import java.util.Locale

/** Own SQLite storage (the system contact table is deliberately not used). */
class Db private constructor(private val context: Context) :
    SQLiteOpenHelper(context, "fthangouts.db", null, 2) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE contacts(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                first_name TEXT NOT NULL, last_name TEXT NOT NULL,
                phone TEXT NOT NULL, email TEXT NOT NULL, address TEXT NOT NULL)"""
        )
        db.execSQL(
            """CREATE TABLE messages(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                contact_id INTEGER NOT NULL, body TEXT NOT NULL,
                incoming INTEGER NOT NULL, time INTEGER NOT NULL)"""
        )
        addStatusColumn(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) addStatusColumn(db)
    }

    // Version 2. Messages saved earlier count as sent.
    private fun addStatusColumn(db: SQLiteDatabase) {
        db.execSQL("ALTER TABLE messages ADD COLUMN status INTEGER NOT NULL DEFAULT ${Status.SENT.ordinal}")
    }

    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    private fun Contact.values() = ContentValues().apply {
        put("first_name", firstName); put("last_name", lastName); put("phone", phone)
        put("email", email); put("address", address)
    }

    fun allContacts(): List<Contact> = readableDatabase.query(
        "contacts", null, null, null, null, null, "first_name COLLATE NOCASE, last_name COLLATE NOCASE"
    ).use { c ->
        buildList { while (c.moveToNext()) add(c.toContact()) }
    }

    fun contact(id: Long): Contact? = readableDatabase.query(
        "contacts", null, "id=?", arrayOf(id.toString()), null, null, null
    ).use { c -> if (c.moveToFirst()) c.toContact() else null }

    fun insert(c: Contact): Long = writableDatabase.insert("contacts", null, c.values())

    fun update(c: Contact) {
        writableDatabase.update("contacts", c.values(), "id=?", arrayOf(c.id.toString()))
    }

    fun delete(id: Long) {
        writableDatabase.delete("messages", "contact_id=?", arrayOf(id.toString()))
        writableDatabase.delete("contacts", "id=?", arrayOf(id.toString()))
    }

    /** Finds a saved contact by phone number, ignoring formatting and country prefix. */
    fun findByPhone(number: String): Contact? {
        if (number.digitsOnly().isEmpty()) return null
        // A number without "+" is read by the dialing rules of the current network's country.
        val telephony = context.getSystemService(TelephonyManager::class.java)
        val country = telephony.networkCountryIso.ifEmpty { Locale.getDefault().country }
        return allContacts().firstOrNull { samePhone(it.phone, number, country) }
    }

    // Identical digits always match, even when the country is unknown.
    private fun samePhone(a: String, b: String, country: String): Boolean =
        a.digitsOnly() == b.digitsOnly() || PhoneNumberUtils.areSamePhoneNumber(a, b, country)

    fun messages(contactId: Long): List<Message> = readableDatabase.query(
        "messages", null, "contact_id=?", arrayOf(contactId.toString()), null, null, "time, id"
    ).use { c ->
        buildList {
            while (c.moveToNext()) add(
                Message(
                    c.getLong(c.getColumnIndexOrThrow("id")),
                    c.getLong(c.getColumnIndexOrThrow("contact_id")),
                    c.getString(c.getColumnIndexOrThrow("body")),
                    c.getInt(c.getColumnIndexOrThrow("incoming")) == 1,
                    c.getLong(c.getColumnIndexOrThrow("time")),
                    Status.values()[c.getInt(c.getColumnIndexOrThrow("status"))],
                )
            )
        }
    }

    fun addMessage(contactId: Long, body: String, incoming: Boolean, status: Status = Status.SENT): Long =
        writableDatabase.insert("messages", null, ContentValues().apply {
            put("contact_id", contactId); put("body", body)
            put("incoming", if (incoming) 1 else 0); put("time", System.currentTimeMillis())
            put("status", status.ordinal)
        })

    /** Turns a FAILED message into a PENDING one again; false if it is not FAILED any more. */
    fun restartSending(messageId: Long): Boolean = writableDatabase.update(
        "messages",
        ContentValues().apply { put("status", Status.PENDING.ordinal); put("time", System.currentTimeMillis()) },
        "id=? AND status=?", arrayOf(messageId.toString(), Status.FAILED.ordinal.toString())
    ) > 0

    /** A long SMS is sent in parts: one failed part makes the whole message FAILED for good. */
    fun markFailed(messageId: Long) = setStatus(Status.FAILED, "id=?", arrayOf(messageId.toString()))

    fun markSent(messageId: Long) = setStatus(
        Status.SENT, "id=? AND status=?", arrayOf(messageId.toString(), Status.PENDING.ordinal.toString())
    )

    private fun setStatus(status: Status, where: String, args: Array<String>) {
        writableDatabase.update("messages", ContentValues().apply { put("status", status.ordinal) }, where, args)
    }

    private fun android.database.Cursor.toContact() = Contact(
        getLong(getColumnIndexOrThrow("id")),
        getString(getColumnIndexOrThrow("first_name")),
        getString(getColumnIndexOrThrow("last_name")),
        getString(getColumnIndexOrThrow("phone")),
        getString(getColumnIndexOrThrow("email")),
        getString(getColumnIndexOrThrow("address")),
    )

    companion object {
        @Volatile private var instance: Db? = null
        fun get(ctx: Context): Db = instance ?: synchronized(this) {
            instance ?: Db(ctx.applicationContext).also { instance = it }
        }

        private fun String.digitsOnly() = filter { it.isDigit() }
    }
}

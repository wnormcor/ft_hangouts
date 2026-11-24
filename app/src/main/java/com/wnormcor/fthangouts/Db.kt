package com.wnormcor.fthangouts

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/** Own SQLite storage (the system contact table is deliberately not used). */
class Db private constructor(ctx: Context) : SQLiteOpenHelper(ctx, "fthangouts.db", null, 1) {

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
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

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
        val wanted = number.digitsOnly()
        if (wanted.isEmpty()) return null
        return allContacts().firstOrNull { samePhone(it.phone.digitsOnly(), wanted) }
    }

    private fun samePhone(a: String, b: String): Boolean {
        if (a.isEmpty() || b.isEmpty()) return false
        if (a == b) return true
        val n = minOf(a.length, b.length)
        return n >= 7 && a.takeLast(n) == b.takeLast(n)
    }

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
                )
            )
        }
    }

    fun addMessage(contactId: Long, body: String, incoming: Boolean, time: Long = System.currentTimeMillis()) {
        writableDatabase.insert("messages", null, ContentValues().apply {
            put("contact_id", contactId); put("body", body)
            put("incoming", if (incoming) 1 else 0); put("time", time)
        })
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

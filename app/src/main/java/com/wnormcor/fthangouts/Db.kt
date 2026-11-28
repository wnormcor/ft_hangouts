// файл Db.kt: собственная база SQLite с таблицами contacts и messages
// общую таблицу контактов телефона по заданию не используем

package com.wnormcor.fthangouts                                         // пакет приложения

import android.content.ContentValues                                    // набор "колонка и значение" для записи
import android.content.Context                                          // доступ к приложению
import android.database.sqlite.SQLiteDatabase                           // открытая база
import android.database.sqlite.SQLiteOpenHelper                         // помощник: создаёт и обновляет базу
import android.telephony.PhoneNumberUtils                               // системное сравнение телефонных номеров
import android.telephony.TelephonyManager                               // сведения о мобильной сети
import java.util.Locale                                                 // язык и страна из настроек

// класс с одним экземпляром, файл базы fthangouts.db, версия 3
class Db private constructor(private val context: Context) :            // снаружи объект получают через [26] get
    SQLiteOpenHelper(context, "fthangouts.db", null, 3) {

    // [90] onCreate: базы ещё нет, создаём таблицы, вызывается системой
    override fun onCreate(db: SQLiteDatabase) {                         // получаем пустую базу
        // таблица контактов
        db.execSQL(
            """CREATE TABLE contacts(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                first_name TEXT NOT NULL, last_name TEXT NOT NULL,
                phone TEXT NOT NULL, email TEXT NOT NULL, address TEXT NOT NULL)"""
        )
        // таблица сообщений, contact_id указывает на контакт
        db.execSQL(
            """CREATE TABLE messages(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                contact_id INTEGER NOT NULL, body TEXT NOT NULL,
                incoming INTEGER NOT NULL, time INTEGER NOT NULL)"""
        )
        addStatusColumn(db)                                             // [92] addStatusColumn: колонка из версии 2
        addPhotoColumn(db)                                              // [93] addPhotoColumn: колонка из версии 3
    }

    // [91] onUpgrade: база старой версии, добавляем недостающее без потери данных
    // вызывается системой
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) addStatusColumn(db)                         // [92] addStatusColumn
        if (oldVersion < 3) addPhotoColumn(db)                          // [93] addPhotoColumn
    }

    // [92] addStatusColumn: версия 2, статус отправки, прежние сообщения считаем отправленными
    private fun addStatusColumn(db: SQLiteDatabase) {                   // вызывается из [90] onCreate и [91] onUpgrade
        db.execSQL("ALTER TABLE messages ADD COLUMN status INTEGER NOT NULL DEFAULT ${Status.SENT.ordinal}")
    }

    // [93] addPhotoColumn: [bonus_1] версия 3, имя файла фото, пустая строка значит без фото
    private fun addPhotoColumn(db: SQLiteDatabase) {                    // вызывается из [90] onCreate и [91] onUpgrade
        // добавляем колонку
        db.execSQL("ALTER TABLE contacts ADD COLUMN photo TEXT NOT NULL DEFAULT ''")
    }

    // [89] onConfigure: настройка соединения, вызывается системой раньше остального
    override fun onConfigure(db: SQLiteDatabase) {                      // получаем открытую базу
        db.setForeignKeyConstraintsEnabled(true)                        // включаем проверку связей между таблицами
    }

    // [56] values: поля контакта в виде для записи, вызывается из [54] insert и [55] update
    private fun Contact.values() = ContentValues().apply {              // добавляем функцию классу Contact
        // имя, фамилия, телефон
        put("first_name", firstName); put("last_name", lastName); put("phone", phone)
        // почта, адрес, фото
        put("email", email); put("address", address); put("photo", photo)
    }

    // [27] allContacts: все контакты по алфавиту
    // вызывается из [25] MainActivity.reload и [81] findByPhone
    fun allContacts(): List<Contact> = readableDatabase.query(          // запрос к таблице
        // без учёта регистра
        "contacts", null, null, null, null, null, "first_name COLLATE NOCASE, last_name COLLATE NOCASE"
    ).use { c ->                                                        // use закроет курсор после чтения
        buildList { while (c.moveToNext()) add(c.toContact()) }         // [28] toContact: строка за строкой
    }

    // [46] contact: один контакт по номеру или null
    // вызывается из экранов 2, 3 и 4, а также из [50] delete
    fun contact(id: Long): Contact? = readableDatabase.query(           // запрос с условием
        // вместо ? подставляется id
        "contacts", null, "id=?", arrayOf(id.toString()), null, null, null
    ).use { c -> if (c.moveToFirst()) c.toContact() else null }         // [28] toContact: есть строка или нет

    // [54] insert: новый контакт, возвращаем присвоенный номер
    // вызывается из [52] EditActivity.onCreate и [bonus_2] из [80] SmsReceiver.onReceive
    // [56] values
    fun insert(c: Contact): Long = writableDatabase.insert("contacts", null, c.values())

    // [55] update: изменяем контакт, вызывается из [52] EditActivity.onCreate
    fun update(c: Contact) {                                            // контакт с номером
        // [56] values
        writableDatabase.update("contacts", c.values(), "id=?", arrayOf(c.id.toString()))
    }

    // [50] delete: удаляем контакт вместе с фото и перепиской, вызывается из [49] DetailActivity.confirmDelete
    fun delete(id: Long) {                                              // номер контакта
        contact(id)?.let { Photos.delete(context, it.photo) }           // [46] contact [51] Photos.delete: файл фото
        // сначала сообщения
        writableDatabase.delete("messages", "contact_id=?", arrayOf(id.toString()))
        // потом контакт
        writableDatabase.delete("contacts", "id=?", arrayOf(id.toString()))
    }

    // [81] findByPhone: контакт по номеру отправителя, оформление номера и код страны не мешают
    // вызывается из [80] SmsReceiver.onReceive
    fun findByPhone(number: String): Contact? {                         // номер из SMS
        val contacts = allContacts()                                    // [27] allContacts: читаем один раз
        // сначала ищем точно такую же запись
        contacts.firstOrNull { it.phone.equals(number, ignoreCase = true) }?.let { return it }
        // отправителем может быть название вроде "Bank24", тогда подходит только точный текст
        // [83] digitsOnly
        if (number.any { it.isLetter() } || number.digitsOnly().isEmpty()) return null
        // номер без "+" читается по правилам набора страны текущей сети
        // служба телефонии
        val telephony = context.getSystemService(TelephonyManager::class.java)
        // страна сети или настроек
        val country = telephony.networkCountryIso.ifEmpty { Locale.getDefault().country }
        // [82] samePhone: первый подходящий контакт, записи с буквами пропускаем
        return contacts.firstOrNull { c -> c.phone.none { it.isLetter() } && samePhone(c.phone, number, country) }
    }

    // [82] samePhone: один ли это номер, одинаковые цифры совпадают и при неизвестной стране
    // вызывается из [81] findByPhone
    private fun samePhone(a: String, b: String, country: String): Boolean =
        // системное сравнение
        a.digitsOnly() == b.digitsOnly() || PhoneNumberUtils.areSamePhoneNumber(a, b, country)

    // [67] messages: переписка контакта от старых к новым, вызывается из [66] ChatActivity.reload
    // запрос к таблице
    fun messages(contactId: Long): List<Message> = readableDatabase.query(
        // по времени
        "messages", null, "contact_id=?", arrayOf(contactId.toString()), null, null, "time, id"
    ).use { c ->                                                        // use закроет курсор после чтения
        buildList {                                                     // собираем список
            while (c.moveToNext()) add(                                 // строка за строкой
                Message(                                                // значения берём по именам колонок
                    c.getLong(c.getColumnIndexOrThrow("id")),           // номер
                    c.getLong(c.getColumnIndexOrThrow("contact_id")),   // контакт
                    c.getString(c.getColumnIndexOrThrow("body")),       // текст
                    // 1 значит входящее
                    c.getInt(c.getColumnIndexOrThrow("incoming")) == 1,
                    c.getLong(c.getColumnIndexOrThrow("time")),         // время
                    // статус по порядковому номеру
                    Status.values()[c.getInt(c.getColumnIndexOrThrow("status"))],
                )
            )
        }
    }

    // [74] addMessage: записываем сообщение и возвращаем номер записи
    // вызывается из [80] SmsReceiver.onReceive и [72] ChatActivity.send
    fun addMessage(contactId: Long, body: String, incoming: Boolean, status: Status = Status.SENT): Long =
        // новая строка
        writableDatabase.insert("messages", null, ContentValues().apply {
            put("contact_id", contactId); put("body", body)             // кому и что
            // направление и время
            put("incoming", if (incoming) 1 else 0); put("time", System.currentTimeMillis())
            put("status", status.ordinal)                               // состояние
        })

    // [78] restartSending: неотправленное снова "отправляется", false: статус уже другой
    // вызывается из [77] ChatActivity.confirmResend
    fun restartSending(messageId: Long): Boolean = writableDatabase.update(
        "messages",                                                     // таблица сообщений
        // новый статус и новое время
        ContentValues().apply { put("status", Status.PENDING.ordinal); put("time", System.currentTimeMillis()) },
        // только неотправленное
        "id=? AND status=?", arrayOf(messageId.toString(), Status.FAILED.ordinal.toString())
    ) > 0                                                               // true, если строка изменилась

    // [86] markFailed: длинная SMS идёт частями, одна неудачная часть портит всё сообщение
    // вызывается из [85] SmsSentReceiver.onReceive и [75] ChatActivity.transmit
    // [88] setStatus
    fun markFailed(messageId: Long) = setStatus(Status.FAILED, "id=?", arrayOf(messageId.toString()))

    // [87] markSent: отмечаем отправку, только пока статус "отправляется"
    // вызывается из [85] SmsSentReceiver.onReceive
    fun markSent(messageId: Long) = setStatus(                          // [88] setStatus
        Status.SENT, "id=? AND status=?", arrayOf(messageId.toString(), Status.PENDING.ordinal.toString())
    )

    // [88] setStatus: пишем статус в строки по условию
    // вызывается из [86] markFailed и [87] markSent
    // статус, условие и значения
    private fun setStatus(status: Status, where: String, args: Array<String>) {
        writableDatabase.update("messages", ContentValues().apply { put("status", status.ordinal) }, where, args)
    }

    // [28] toContact: строка таблицы превращается в Contact
    // вызывается из [27] allContacts и [46] contact
    private fun android.database.Cursor.toContact() = Contact(          // функция для курсора
        getLong(getColumnIndexOrThrow("id")),                           // номер
        getString(getColumnIndexOrThrow("first_name")),                 // имя
        getString(getColumnIndexOrThrow("last_name")),                  // фамилия
        getString(getColumnIndexOrThrow("phone")),                      // телефон
        getString(getColumnIndexOrThrow("email")),                      // почта
        getString(getColumnIndexOrThrow("address")),                    // адрес
        getString(getColumnIndexOrThrow("photo")),                      // фото
    )

    companion object {                                                  // общее для класса
        @Volatile private var instance: Db? = null                      // единственный экземпляр, виден всем потокам

        // [26] get: отдаём общий объект базы, при первом обращении создаём
        // synchronized не даёт двум потокам создать два объекта
        fun get(ctx: Context): Db = instance ?: synchronized(this) {
            // контекст всего приложения
            instance ?: Db(ctx.applicationContext).also { instance = it }
        }

        // [83] digitsOnly: из строки оставляем только цифры
        private fun String.digitsOnly() = filter { it.isDigit() }       // вызывается из [81] findByPhone и [82] samePhone
    }
}

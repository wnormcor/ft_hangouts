// файл Models.kt: данные приложения, контакт и сообщение

package com.wnormcor.fthangouts                                         // пакет приложения

// один контакт, строка таблицы contacts
data class Contact(                                                     // data class добавляет сравнение, копирование и печать
    val id: Long = 0,                                                   // номер в базе, 0 у ещё не сохранённого
    val firstName: String,                                              // имя, обязательное поле
    val lastName: String,                                               // фамилия
    val phone: String,                                                  // телефон, обязательное поле
    val email: String,                                                  // электронная почта
    val address: String,                                                // адрес
    val photo: String = "",                                             // [bonus_1] имя файла с фото, пустая строка значит без фото
) {
    val displayName: String                                             // имя для списка и заголовков
        // непустые части через пробел
        get() = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ")
}

// состояние исходящей SMS: отправляется, отправлена, не отправлена
// у входящих всегда SENT, в базе хранится порядковый номер
enum class Status { PENDING, SENT, FAILED }

// одно сообщение, строка таблицы messages
data class Message(                                                     // неизменяемая запись переписки
    val id: Long,                                                       // номер в базе
    val contactId: Long,                                                // номер контакта, с которым идёт переписка
    val body: String,                                                   // текст сообщения
    val incoming: Boolean,                                              // true: входящее, false: исходящее
    val time: Long,                                                     // время в миллисекундах от 1970 года
    val status: Status,                                                 // состояние отправки
)

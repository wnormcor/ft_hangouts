// файл ChatActivity.kt: экран 4, переписка с контактом

package com.wnormcor.fthangouts                                         // пакет приложения

import android.Manifest                                                 // названия разрешений
import android.app.AlertDialog                                          // окно вопроса о повторной отправке
import android.content.pm.PackageManager                                // проверка разрешений
import android.graphics.Color                                           // готовые цвета
import android.os.Bundle                                                // сохранённое состояние экрана
import android.telephony.SmsManager                                     // отправка SMS
import android.view.Gravity                                             // прижимаем влево или вправо
import android.view.View                                                // любой элемент экрана
import android.view.ViewGroup                                           // контейнер элементов
import android.widget.BaseAdapter                                       // поставщик строк для списка
import android.widget.EditText                                          // поле ввода
import android.widget.LinearLayout                                      // контейнер в ряд или в столбец
import android.widget.ListView                                          // прокручиваемый список
import android.widget.TextView                                          // надпись
import android.widget.Toast                                             // всплывающее сообщение
import java.text.DateFormat                                             // дата и время в формате языка телефона
import java.util.Date                                                   // момент времени

// история сообщений с отправителем и временем, внизу поле ввода
class ChatActivity : BaseActivity() {                                   // получаем тему и меню цвета от BaseActivity
    private var contact: Contact? = null                                // собеседник
    private var messages: List<Message> = emptyList()                   // сообщения на экране
    private lateinit var list: ListView                                 // список сообщений
    private lateinit var input: EditText                                // поле ввода
    // короткие дата и время
    private val timeFormat = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)

    // адаптер превращает список messages в пузыри на экране
    private val adapter = object : BaseAdapter() {                      // объект без имени класса
        override fun getCount() = messages.size                         // [69] getCount: сколько строк
        override fun getItem(position: Int) = messages[position]        // [70] getItem: данные строки
        override fun getItemId(position: Int) = messages[position].id   // [71] getItemId: id строки это id сообщения
        // [68] getView: рисуем одно сообщение, вызывается списком
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            // повторно используем ушедшую с экрана строку, а если такой нет, создаём из разметки
            val v = convertView ?: layoutInflater.inflate(R.layout.item_message, parent, false)
            val m = messages[position]                                  // сообщение этой строки
            val bubble = v.findViewById<LinearLayout>(R.id.bubble)      // пузырь
            // отправитель: имя контакта у входящих, подпись "Me" у исходящих
            val sender = if (m.incoming) contact?.displayName.orEmpty() else getString(R.string.me)
            v.findViewById<TextView>(R.id.sender).text = sender         // кто написал
            v.findViewById<TextView>(R.id.body).text = m.body           // текст
            // время
            v.findViewById<TextView>(R.id.time).text = timeFormat.format(Date(m.time))
            val status = v.findViewById<TextView>(R.id.status)          // строка состояния
            // у входящих состояния нет
            status.visibility = if (m.incoming) View.GONE else View.VISIBLE
            status.setText(                                             // подпись по состоянию отправки
                when (m.status) {                                       // выбираем строку
                    Status.PENDING -> R.string.status_sending           // отправляется
                    Status.SENT -> R.string.status_sent                 // отправлено
                    Status.FAILED -> R.string.status_failed             // не отправлено, можно повторить
                }
            )
            // неудача красным
            status.setTextColor(if (m.status == Status.FAILED) Color.RED else Color.DKGRAY)
            // [bonus_3] разный цвет пузыря у входящих и исходящих
            bubble.setBackgroundResource(if (m.incoming) R.drawable.bubble_in else R.drawable.bubble_out)
            // входящие слева, исходящие справа
            (bubble.layoutParams as LinearLayout.LayoutParams).gravity =
                if (m.incoming) Gravity.START else Gravity.END
            // то же для всей строки
            (v as LinearLayout).gravity = if (m.incoming) Gravity.START else Gravity.END
            return v                                                    // отдаём готовую строку
        }
    }

    // [66] reload: по событию перечитываем переписку, если событие про этого собеседника
    private val listener: (Long) -> Unit = { id -> if (id == contact?.id) reload() }

    // [64] onCreate: создаём экран, открывается кнопкой "сообщение" на экране 2
    override fun onCreate(savedInstanceState: Bundle?) {                // сохранённое состояние или null
        super.onCreate(savedInstanceState)                              // [11] BaseActivity.onCreate: тема и стандартная подготовка
        setContentView(R.layout.activity_chat)                          // разметка экрана
        actionBar?.setDisplayHomeAsUpEnabled(true)                      // стрелка назад в шапке
        // [46] Db.contact: собеседник
        contact = Db.get(this).contact(intent.getLongExtra(MainActivity.EXTRA_ID, 0L))
        if (contact == null) { finish(); return }                       // контакта нет: закрываем экран
        title = contact!!.displayName                                   // имя в шапке, здесь contact точно не null
        list = findViewById(R.id.list)                                  // находим список
        input = findViewById(R.id.input)                                // находим поле ввода
        list.adapter = adapter                                          // подключаем поставщика строк
        findViewById<View>(R.id.send).setOnClickListener { send() }     // [72] send: кнопка отправки
        list.setOnItemClickListener { _, _, position, _ ->              // нажатие на сообщение
            val m = messages[position]                                  // какое нажато
            // [77] confirmResend: повторить можно только неотправленное исходящее
            if (!m.incoming && m.status == Status.FAILED) confirmResend(m)
        }
    }

    // [65] onStart: экран стал виден
    override fun onStart() {                                            // вызывается системой
        super.onStart()                                                 // стандартная часть
        Events.listen(listener)                                         // [23] Events.listen: подписываемся на новые сообщения
        reload()                                                        // [66] reload: показываем накопившееся
    }

    // [79] onStop: экран скрылся
    override fun onStop() {                                             // вызывается системой
        super.onStop()                                                  // стандартная часть
        Events.unlisten(listener)                                       // [41] Events.unlisten: отписываемся
    }

    // [66] reload: читаем переписку и перерисовываем список
    // вызывается из [65] onStart, [75] transmit и по событию [84] Events.messagesChanged
    private fun reload() {                                              // без параметров
        val c = contact ?: return                                       // без собеседника читать нечего
        messages = Db.get(this).messages(c.id)                          // [67] Db.messages: сообщения по времени
        adapter.notifyDataSetChanged()                                  // просим список перерисоваться
        // надпись "сообщений пока нет" только для пустой переписки
        findViewById<View>(R.id.empty).visibility = if (messages.isEmpty()) View.VISIBLE else View.GONE
        list.setSelection(messages.size - 1)                            // прокручиваем к последнему
    }

    // [72] send: отправляем набранный текст, вызывается из [64] onCreate
    private fun send() {                                                // без параметров
        val text = input.text.toString().trim()                         // текст без пробелов по краям
        if (text.isEmpty() || !hasSendPermission()) return              // [73] hasSendPermission: пусто или нельзя
        val c = contact ?: return                                       // без собеседника отправлять некому
        // [74] Db.addMessage: сначала сохраняем со статусом "отправляется"
        val id = Db.get(this).addMessage(c.id, text, incoming = false, status = Status.PENDING)
        transmit(c, id, text)                                           // [75] transmit: передаём модему
        input.setText("")                                               // очищаем поле
    }

    // [77] confirmResend: спрашиваем, отправить ли ещё раз, вызывается из [64] onCreate
    private fun confirmResend(m: Message) {                             // неотправленное сообщение
        val c = contact ?: return                                       // без собеседника отправлять некому
        // номер показываем, потому что после первой попытки номер могли изменить
        AlertDialog.Builder(this)                                       // конструктор окна
            .setMessage(getString(R.string.resend_confirm, c.phone))    // вопрос с номером
            .setPositiveButton(R.string.send) { _, _ ->                 // согласие
                // [78] Db.restartSending: false значит, что сообщение уже не в состоянии "не отправлено"
                if (hasSendPermission() && Db.get(this).restartSending(m.id)) transmit(c, m.id, m.body)
            }
            .setNegativeButton(R.string.cancel, null)                   // отмена просто закрывает окно
            .show()                                                     // показываем окно
    }

    // [73] hasSendPermission: можно ли отправлять, а если нельзя, просим разрешение
    // вызывается из [72] send и [77] confirmResend
    private fun hasSendPermission(): Boolean {                          // true: отправлять можно
        if (checkSelfPermission(Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED) return true
        requestPermissions(arrayOf(Manifest.permission.SEND_SMS), 2)    // окно системы с запросом
        // объясняем причину
        Toast.makeText(this, R.string.sms_permission_needed, Toast.LENGTH_SHORT).show()
        return false                                                    // в этот раз не отправляем
    }

    // [75] transmit: передаём модему сохранённое сообщение, ответ придёт в [85] SmsSentReceiver.onReceive
    // вызывается из [72] send и [77] confirmResend
    private fun transmit(c: Contact, messageId: Long, text: String) {   // кому, номер записи и текст
        try {                                                           // отправка может бросить ошибку, например при пустом номере
            // служба отправки SMS, getSystemService для неё есть только с Android 12, поэтому getDefault
            @Suppress("DEPRECATION")
            val sms = SmsManager.getDefault()
            val parts = sms.divideMessage(text)                         // длинный текст делим на части
            // [76] SmsSentReceiver.intents: ответы по частям
            val sent = SmsSentReceiver.intents(this, c.id, messageId, parts.size)
            // отправляем, отчёт о доставке не просим
            sms.sendMultipartTextMessage(c.phone, null, parts, sent, null)
        } catch (e: Exception) {                                        // отправить не получилось
            Db.get(this).markFailed(messageId)                          // [86] Db.markFailed: отмечаем неудачу
            // сообщаем
            Toast.makeText(this, R.string.sms_failed, Toast.LENGTH_SHORT).show()
        }
        reload()                                                        // [66] reload: показываем новое состояние
    }
}

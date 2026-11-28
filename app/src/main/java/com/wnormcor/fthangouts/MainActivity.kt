// файл MainActivity.kt: экран 1, список контактов

package com.wnormcor.fthangouts                                         // пакет приложения

import android.Manifest                                                 // названия разрешений
import android.content.Intent                                           // просьба открыть экран
import android.content.pm.PackageManager                                // проверка разрешений
import android.net.Uri                                                  // адрес приложения для экрана настроек
import android.os.Bundle                                                // сохранённое состояние экрана
import android.provider.Settings                                        // системные настройки
import android.view.View                                                // любой элемент экрана
import android.view.ViewGroup                                           // контейнер элементов
import android.widget.BaseAdapter                                       // поставщик строк для списка
import android.widget.ListView                                          // прокручиваемый список
import android.widget.TextView                                          // надпись

// открывается при запуске приложения
class MainActivity : BaseActivity() {                                   // получаем тему и меню цвета от BaseActivity
    private lateinit var list: ListView                                 // список, назначаем в onCreate
    private lateinit var empty: TextView                                // надпись для пустого списка
    private lateinit var warning: TextView                              // жёлтая полоса про разрешение
    private var contacts: List<Contact> = emptyList()                   // контакты, которые показываем

    // адаптер превращает список contacts в строки на экране
    private val adapter = object : BaseAdapter() {                      // объект без имени класса
        override fun getCount() = contacts.size                         // [30] getCount: сколько строк
        override fun getItem(position: Int) = contacts[position]        // [31] getItem: данные строки
        override fun getItemId(position: Int) = contacts[position].id   // [32] getItemId: id строки это id контакта
        // [33] getView: рисуем одну строку, вызывается списком
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            // повторно используем ушедшую с экрана строку, а если такой нет, создаём из разметки
            val v = convertView ?: layoutInflater.inflate(R.layout.item_contact, parent, false)
            val c = contacts[position]                                  // контакт этой строки
            v.findViewById<TextView>(R.id.name).text = c.displayName    // имя
            v.findViewById<TextView>(R.id.phone).text = c.phone         // телефон
            // [34] Photos.show: аватар
            Photos.show(v.findViewById(R.id.photo), c.photo, c.displayName)
            return v                                                    // отдаём готовую строку
        }
    }

    // [19] onCreate: создаём экран
    override fun onCreate(savedInstanceState: Bundle?) {                // null при первом создании
        super.onCreate(savedInstanceState)                              // [11] BaseActivity.onCreate: тема и стандартная подготовка
        setContentView(R.layout.activity_main)                          // разметка экрана
        title = getString(R.string.contacts)                            // заголовок в шапке
        list = findViewById(R.id.list)                                  // находим список
        empty = findViewById(R.id.empty)                                // находим надпись пустого списка
        list.adapter = adapter                                          // подключаем поставщика строк
        list.setOnItemClickListener { _, _, _, id ->                    // нажатие на строку, id это номер контакта
            // открываем экран 2, номер контакта передаём внутри Intent
            startActivity(Intent(this, DetailActivity::class.java).putExtra(EXTRA_ID, id))
        }
        // [bonus_3] круглая кнопка "+" внизу списка
        findViewById<View>(R.id.action_add).setOnClickListener {
            startActivity(Intent(this, EditActivity::class.java))       // экран 3 без номера: новый контакт
        }
        warning = findViewById(R.id.sms_warning)                        // находим жёлтую полосу
        // [20] requestSmsPermissions: нажатие на полосу: просим разрешения ещё раз
        warning.setOnClickListener { requestSmsPermissions(REQUEST_FROM_WARNING) }
        // [20] requestSmsPermissions: при первом создании просим сразу, после поворота не повторяем
        if (savedInstanceState == null) requestSmsPermissions(REQUEST_AT_START)
    }

    // [20] requestSmsPermissions: окно системы с запросом разрешений на SMS
    // вызывается из [19] onCreate
    private fun requestSmsPermissions(requestCode: Int) {               // код помогает различить ответы
        requestPermissions(arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.SEND_SMS), requestCode)
    }

    // [29] canReceiveSms: разрешён ли приём SMS
    // вызывается из [24] onResume и [21] onRequestPermissionsResult
    private fun canReceiveSms() =
        // true: разрешён
        checkSelfPermission(Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED

    // [21] onRequestPermissionsResult: ответ на запрос разрешений
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        // после повторных отказов окно системы не появляется, помогают только настройки
        if (requestCode == REQUEST_FROM_WARNING && grantResults.isNotEmpty() && !canReceiveSms() &&
            // false: окно больше не покажут
            !shouldShowRequestPermissionRationale(Manifest.permission.RECEIVE_SMS)
        ) {
            val uri = Uri.fromParts("package", packageName, null)       // адрес этого приложения
            // открываем настройки приложения
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri))
        }
    }

    // [bonus_2] SMS с незнакомого номера добавляет контакт, пока список на экране
    private val listener: (Long) -> Unit = { reload() }                 // [25] reload: на любое событие перечитываем список

    // [22] onStart: экран стал виден
    override fun onStart() {                                            // вызывается системой
        super.onStart()                                                 // стандартная часть
        Events.listen(listener)                                         // [23] Events.listen: подписываемся на новые сообщения
    }

    // [40] onStop: экран скрылся
    override fun onStop() {                                             // вызывается системой
        super.onStop()                                                  // стандартная часть
        Events.unlisten(listener)                                       // [41] Events.unlisten: отписываемся
    }

    // [25] reload: читаем контакты и перерисовываем список
    // вызывается из [24] onResume и по событию [84] Events.messagesChanged
    private fun reload() {                                              // без параметров
        contacts = Db.get(this).allContacts()                           // [26] Db.get [27] Db.allContacts: свежий список из базы
        adapter.notifyDataSetChanged()                                  // просим список перерисоваться
        // надпись только для пустого списка
        empty.visibility = if (contacts.isEmpty()) View.VISIBLE else View.GONE
    }

    // [24] onResume: экран снова перед пользователем
    override fun onResume() {                                           // вызывается системой
        super.onResume()                                                // [13] BaseActivity.onResume: проверяем цвет
        reload()                                                        // [25] reload: контакты могли измениться
        // сюда попадаем и после окна разрешений, и после возврата из настроек
        // [29] canReceiveSms
        warning.visibility = if (canReceiveSms()) View.GONE else View.VISIBLE
    }

    companion object {                                                  // общие константы
        const val EXTRA_ID = "contact_id"                               // ключ номера контакта при переходе между экранами
        private const val REQUEST_AT_START = 1                          // запрос при запуске
        private const val REQUEST_FROM_WARNING = 3                      // запрос по нажатию на полосу
    }
}

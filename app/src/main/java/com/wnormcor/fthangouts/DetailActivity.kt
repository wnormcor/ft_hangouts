// файл DetailActivity.kt: экран 2, карточка одного контакта

package com.wnormcor.fthangouts                                         // пакет приложения

import android.Manifest                                                 // названия разрешений
import android.app.AlertDialog                                          // окно подтверждения
import android.content.ActivityNotFoundException                        // ошибка: нет программы для действия
import android.content.Intent                                           // просьба открыть экран или позвонить
import android.content.pm.PackageManager                                // проверка разрешений
import android.net.Uri                                                  // адрес вида tel:номер
import android.os.Bundle                                                // сохранённое состояние экрана
import android.view.Menu                                                // меню в шапке
import android.view.MenuItem                                            // пункт меню
import android.widget.Button                                            // кнопка
import android.widget.TextView                                          // надпись
import android.widget.Toast                                             // всплывающее сообщение

// показываем поля контакта, отсюда пишем, звоним, изменяем и удаляем
class DetailActivity : BaseActivity() {                                 // получаем тему и меню цвета от BaseActivity
    private var contactId = 0L                                          // номер показываемого контакта
    private var contact: Contact? = null                                // данные контакта, null до чтения из базы

    // [42] onCreate: создаём экран, открывается из [19] MainActivity.onCreate: нажатием на контакт
    override fun onCreate(savedInstanceState: Bundle?) {                // сохранённое состояние или null
        super.onCreate(savedInstanceState)                              // [11] BaseActivity.onCreate: тема и стандартная подготовка
        setContentView(R.layout.activity_detail)                        // разметка экрана
        actionBar?.setDisplayHomeAsUpEnabled(true)                      // стрелка назад в шапке
        contactId = intent.getLongExtra(MainActivity.EXTRA_ID, 0L)      // номер из Intent
        findViewById<Button>(R.id.message).setOnClickListener {         // кнопка "сообщение"
            // открываем экран 4 для этого контакта
            startActivity(Intent(this, ChatActivity::class.java).putExtra(MainActivity.EXTRA_ID, contactId))
        }
        findViewById<Button>(R.id.call).setOnClickListener {            // [bonus_4] кнопка "позвонить"
            if (checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
                openPhone(Intent.ACTION_CALL)                           // [43] openPhone: разрешение есть, звоним сразу
            } else {                                                    // разрешения нет
                // просим разрешение
                requestPermissions(arrayOf(Manifest.permission.CALL_PHONE), REQUEST_CALL)
            }
        }
    }

    // [44] onRequestPermissionsResult: [bonus_4] ответ на запрос звонков
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        // чужой или прерванный запрос
        if (requestCode != REQUEST_CALL || grantResults.isEmpty()) return
        // без разрешения всё равно открываем набор номера с готовым номером
        // разрешили или нет
        val granted = grantResults[0] == PackageManager.PERMISSION_GRANTED
        // [43] openPhone
        openPhone(if (granted) Intent.ACTION_CALL else Intent.ACTION_DIAL)
    }

    // [43] openPhone: [bonus_4] ACTION_CALL начинает звонок, ACTION_DIAL только показывает номер
    // вызывается из [42] onCreate и [44] onRequestPermissionsResult
    private fun openPhone(action: String) {                             // получаем действие
        // читаем из базы: ответ про разрешение может прийти раньше onResume
        val c = Db.get(this).contact(contactId) ?: return               // [46] Db.contact: контакта нет: выходим
        try {                                                           // на устройстве может не быть телефона
            // отдаём номер системе
            startActivity(Intent(action, Uri.fromParts("tel", c.phone, null)))
        } catch (e: ActivityNotFoundException) {                        // звонить нечем
            // сообщаем об этом
            Toast.makeText(this, R.string.call_failed, Toast.LENGTH_SHORT).show()
        }
    }

    // [45] onResume: показываем свежие данные, в том числе после изменения контакта
    override fun onResume() {                                           // вызывается системой
        super.onResume()                                                // [13] BaseActivity.onResume: проверяем цвет
        val c = Db.get(this).contact(contactId)                         // [46] Db.contact: читаем контакт
        if (c == null) { finish(); return }                             // контакта больше нет: закрываем экран
        contact = c                                                     // запоминаем для удаления
        title = c.displayName                                           // имя в шапке
        Photos.show(findViewById(R.id.photo), c.photo, c.displayName)   // [34] Photos.show [bonus_1] фото
        findViewById<TextView>(R.id.first_name).text = c.firstName      // имя
        // фамилия или прочерк
        findViewById<TextView>(R.id.last_name).text = c.lastName.ifEmpty { "—" }
        findViewById<TextView>(R.id.phone).text = c.phone               // телефон
        // почта или прочерк
        findViewById<TextView>(R.id.email).text = c.email.ifEmpty { "—" }
        // адрес или прочерк
        findViewById<TextView>(R.id.address).text = c.address.ifEmpty { "—" }
    }

    // [47] onCreateOptionsMenu: пункты "изменить" и "удалить"
    override fun onCreateOptionsMenu(menu: Menu): Boolean {             // получаем меню
        menuInflater.inflate(R.menu.detail, menu)                       // пункты из res/menu/detail.xml
        return super.onCreateOptionsMenu(menu)                          // [14] BaseActivity.onCreateOptionsMenu: добавляем общий пункт цвета
    }

    // [48] onOptionsItemSelected: нажатие в шапке
    // смотрим, что нажато
    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.action_edit -> {                                           // пункт "изменить"
            // открываем экран 3 с номером контакта
            startActivity(Intent(this, EditActivity::class.java).putExtra(MainActivity.EXTRA_ID, contactId)); true
        }
        R.id.action_delete -> { confirmDelete(); true }                 // [49] confirmDelete: пункт "удалить"
        else -> super.onOptionsItemSelected(item)                       // [15] BaseActivity.onOptionsItemSelected: цвет и стрелка назад
    }

    // [49] confirmDelete: переспрашиваем перед удалением
    // вызывается из [48] onOptionsItemSelected
    private fun confirmDelete() {                                       // без параметров
        val c = contact ?: return                                       // удалять нечего
        AlertDialog.Builder(this)                                       // конструктор окна
            // вопрос с именем
            .setMessage(getString(R.string.delete_confirm, c.displayName))
            // согласие: [50] Db.delete: удаляем контакт и закрываем экран
            .setPositiveButton(R.string.delete) { _, _ -> Db.get(this).delete(c.id); finish() }
            .setNegativeButton(R.string.cancel, null)                   // отмена просто закрывает окно
            .show()                                                     // показываем окно
    }

    companion object { private const val REQUEST_CALL = 4 }             // код запроса разрешения на звонки
}

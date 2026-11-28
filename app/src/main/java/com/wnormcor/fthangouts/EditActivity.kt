// файл EditActivity.kt: экран 3, создание и изменение контакта

package com.wnormcor.fthangouts                                         // пакет приложения

import android.content.ActivityNotFoundException                        // ошибка: нет программы выбора файла
import android.content.Intent                                           // просьба открыть выбор файла
import android.os.Bundle                                                // сохранённое состояние экрана
import android.text.InputType                                           // вид клавиатуры
import android.view.View                                                // любой элемент экрана
import android.widget.Button                                            // кнопка
import android.widget.EditText                                          // поле ввода
import android.widget.ImageView                                         // картинка
import android.widget.Toast                                             // всплывающее сообщение

// один экран на два случая: без номера контакта создаём новый, с номером изменяем
class EditActivity : BaseActivity() {                                   // получаем тему и меню цвета от BaseActivity
    private var contactId = 0L                                          // 0 значит новый контакт

    // [bonus_1] имена файлов: сохранённое в базе фото и показанное сейчас, до "сохранить" могут различаться
    private var originalPhoto = ""
    private var photo = ""                                              // фото на экране
    private var saved = false                                           // нажали ли "сохранить"

    // [52] onCreate: создаём экран, открывается кнопкой "+" или пунктом "изменить"
    override fun onCreate(savedInstanceState: Bundle?) {                // сохранённое состояние или null
        super.onCreate(savedInstanceState)                              // [11] BaseActivity.onCreate: тема и стандартная подготовка
        setContentView(R.layout.activity_edit)                          // разметка экрана
        actionBar?.setDisplayHomeAsUpEnabled(true)                      // стрелка назад в шапке
        contactId = intent.getLongExtra(MainActivity.EXTRA_ID, 0L)      // номер из Intent или 0
        // заголовок зависит от случая: добавить или изменить
        title = getString(if (contactId == 0L) R.string.add_contact else R.string.edit_contact)

        val first = findViewById<EditText>(R.id.first_name)             // поле имени
        val last = findViewById<EditText>(R.id.last_name)               // поле фамилии
        // поле телефона с цифровой клавиатурой
        val phone = findViewById<EditText>(R.id.phone).apply { inputType = InputType.TYPE_CLASS_PHONE }
        val email = findViewById<EditText>(R.id.email)                  // поле почты
        val address = findViewById<EditText>(R.id.address)              // поле адреса

        // [46] Db.contact: что изменяем
        val existing = if (contactId != 0L) Db.get(this).contact(contactId) else null
        originalPhoto = existing?.photo.orEmpty()                       // фото из базы
        // после поворота берём выбранное
        photo = savedInstanceState?.getString(STATE_PHOTO) ?: originalPhoto
        if (savedInstanceState == null) existing?.let {                 // заполняем только при первом создании
            // имя, фамилия, телефон
            first.setText(it.firstName); last.setText(it.lastName); phone.setText(it.phone)
            email.setText(it.email); address.setText(it.address)        // почта и адрес
        }

        showPhoto()                                                     // [53] showPhoto: рисуем аватар
        // [57] choosePhoto: по картинке
        findViewById<ImageView>(R.id.photo).setOnClickListener { choosePhoto() }
        // [57] choosePhoto: по кнопке
        findViewById<Button>(R.id.choose_photo).setOnClickListener { choosePhoto() }
        // [60] replacePhoto: убрать
        findViewById<Button>(R.id.remove_photo).setOnClickListener { replacePhoto("") }

        findViewById<Button>(R.id.save).setOnClickListener {            // кнопка "сохранить"
            val c = Contact(                                            // собираем контакт из полей, пробелы по краям убираем
                contactId, first.text.toString().trim(), last.text.toString().trim(),
                phone.text.toString().trim(), email.text.toString().trim(), address.text.toString().trim(),
                photo,
            )
            if (c.firstName.isEmpty() || c.phone.isEmpty()) {           // имя и телефон обязательны
                // подсказываем
                Toast.makeText(this, R.string.required_fields, Toast.LENGTH_SHORT).show()
            } else {                                                    // всё нужное заполнено
                val db = Db.get(this)                                   // [26] Db.get: открываем базу
                if (contactId == 0L) db.insert(c) else db.update(c)     // [54] Db.insert или [55] Db.update
                // [51] Photos.delete: старое фото
                if (originalPhoto != photo) Photos.delete(this, originalPhoto)
                saved = true                                            // новое фото теперь нужно оставить
                finish()                                                // закрываем экран
            }
        }
    }

    // [62] onRestoreInstanceState: введённое имя возвращается после onCreate,
    // а от имени зависит буква на аватаре, поэтому рисуем ещё раз
    override fun onRestoreInstanceState(savedInstanceState: Bundle) {   // вызывается системой после поворота
        super.onRestoreInstanceState(savedInstanceState)                // система возвращает тексты полей
        showPhoto()                                                     // [53] showPhoto
    }

    // [61] onSaveInstanceState: перед поворотом запоминаем выбранное фото
    override fun onSaveInstanceState(outState: Bundle) {                // вызывается системой
        super.onSaveInstanceState(outState)                             // тексты полей система сохраняет без участия кода
        outState.putString(STATE_PHOTO, photo)                          // [bonus_1] имя файла
    }

    // [63] onDestroy: экран уничтожается
    override fun onDestroy() {                                          // вызывается системой и при закрытии, и при повороте
        // [bonus_1] выход без "сохранить": новая копия фото не нужна
        // [51] Photos.delete
        if (isFinishing && !saved && photo != originalPhoto) Photos.delete(this, photo)
        super.onDestroy()                                               // стандартная часть
    }

    // [57] choosePhoto: [bonus_1] системный выбор файла
    // разрешение не нужно: доступ дают только к выбранной картинке, вызывается из [52] onCreate
    private fun choosePhoto() {                                         // без параметров
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT)                // просим открыть документ
            .addCategory(Intent.CATEGORY_OPENABLE)                      // только файлы, которые можно прочитать
            .setType("image/*")                                         // только картинки
        try {                                                           // программы выбора может не быть
            startActivityForResult(intent, REQUEST_PHOTO)               // ответ придёт в [58] onActivityResult
        } catch (e: ActivityNotFoundException) {                        // выбирать нечем
            // сообщаем
            Toast.makeText(this, R.string.photo_failed, Toast.LENGTH_SHORT).show()
        }
    }

    // [58] onActivityResult: [bonus_1] получаем выбранный файл
    // вызывается системой
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)           // стандартная часть
        // отмена или чужой ответ
        if (requestCode != REQUEST_PHOTO || resultCode != RESULT_OK) return
        val uri = data?.data ?: return                                  // адрес выбранной картинки
        val name = Photos.import(this, uri)                             // [59] Photos.import: делаем уменьшенную копию
        // не прочиталась
        if (name == null) Toast.makeText(this, R.string.photo_failed, Toast.LENGTH_SHORT).show()
        else replacePhoto(name)                                         // [60] replacePhoto: показываем новую
    }

    // [60] replacePhoto: [bonus_1] меняем фото на экране, пустое имя убирает фото
    // вызывается из [52] onCreate и [58] onActivityResult
    private fun replacePhoto(name: String) {                            // новое имя файла
        if (photo != originalPhoto) Photos.delete(this, photo)          // [51] Photos.delete: прошлая несохранённая копия
        photo = name                                                    // запоминаем новое имя
        showPhoto()                                                     // [53] showPhoto
    }

    // [53] showPhoto: рисуем аватар и прячем лишнюю кнопку
    // вызывается из [52] onCreate, [62] onRestoreInstanceState, [60] replacePhoto
    private fun showPhoto() {                                           // без параметров
        // имя из поля
        val name = findViewById<EditText>(R.id.first_name).text.toString().trim()
        Photos.show(findViewById(R.id.photo), photo, name)              // [34] Photos.show
        // кнопка "удалить фото" нужна, только когда фото есть
        findViewById<View>(R.id.remove_photo).visibility = if (photo.isEmpty()) View.GONE else View.VISIBLE
    }

    companion object {                                                  // общие константы
        private const val REQUEST_PHOTO = 5                             // код запроса выбора фото
        private const val STATE_PHOTO = "photo"                         // ключ имени фото в сохранённом состоянии
    }
}

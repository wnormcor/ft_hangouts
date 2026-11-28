// файл App.kt: объект всего приложения
// следим, когда приложение уходит в фон и возвращается, и показываем время ухода в Toast

package com.wnormcor.fthangouts                                         // пакет приложения, все классы лежат в одном пакете

import android.app.Activity                                             // базовый класс экрана
import android.app.Application                                          // базовый класс всего приложения
import android.os.Bundle                                                // сохранённое состояние экрана
import android.widget.Toast                                             // всплывающее сообщение внизу экрана
import java.text.DateFormat                                             // дата и время в формате языка телефона
import java.util.Date                                                   // момент времени

// карта работы приложения
//
// запуск приложения
//   [1] App.onCreate: подписываемся на события всех экранов
//     [2] App.onActivityStarted: после возврата из фона показываем Toast
//         -> [3] Prefs.backgroundTime -> [4] Prefs.setBackgroundTime
//     [5] App.onActivityStopped: приложение ушло в фон, запоминаем время
//         -> [4] Prefs.setBackgroundTime
//     пустые обязательные методы: [6] onActivityCreated, [7] onActivityResumed,
//         [8] onActivityPaused, [9] onActivitySaveInstanceState, [10] onActivityDestroyed
//
// общее для всех экранов
//   [11] BaseActivity.onCreate: выбираем тему по цвету шапки -> [12] Prefs.headerColor
//   [13] BaseActivity.onResume: цвет изменился на другом экране, пересоздаём экран
//   [14] BaseActivity.onCreateOptionsMenu: меню "цвет заголовка"
//     [15] BaseActivity.onOptionsItemSelected: нажатие на пункт меню или стрелку назад
//       -> [16] BaseActivity.showColorDialog -> [17] Prefs.setHeaderColor
//   функции Prefs открывают файл настроек через [18] Prefs.sp
//
// экран 1: список контактов
//   [19] MainActivity.onCreate
//     -> [20] requestSmsPermissions -> [21] onRequestPermissionsResult
//   [22] MainActivity.onStart -> [23] Events.listen
//   [24] MainActivity.onResume
//     -> [25] reload -> [26] Db.get -> [27] Db.allContacts -> [28] toContact
//     -> [29] canReceiveSms: показываем или прячем жёлтую полосу
//   адаптер списка: [30] getCount, [31] getItem, [32] getItemId
//   [33] MainActivity.getView: строка списка -> [34] Photos.show -> [35] Photos.file
//       -> [36] LetterDrawable.draw
//       прочие обязательные методы: [37] setAlpha, [38] setColorFilter,
//       [39] getOpacity
//   [40] MainActivity.onStop -> [41] Events.unlisten
//   нажатие на контакт -> экран 2, кнопка "+" -> экран 3
//
// экран 2: карточка контакта
//   [42] DetailActivity.onCreate: кнопки "сообщение" (экран 4) и "позвонить"
//     [bonus_4] -> [43] openPhone, без разрешения сначала запрос
//         и [44] onRequestPermissionsResult
//   [45] DetailActivity.onResume -> [46] Db.contact -> [34] Photos.show
//   [47] DetailActivity.onCreateOptionsMenu: меню "изменить" (экран 3) и "удалить"
//     [48] onOptionsItemSelected -> [49] confirmDelete
//       -> [50] Db.delete -> [bonus_1] [51] Photos.delete
//
// экран 3: создание и изменение контакта
//   [52] EditActivity.onCreate -> [46] Db.contact -> [53] showPhoto
//     кнопка "сохранить" -> [54] Db.insert или [55] Db.update -> [56] values
//   [bonus_1] фото: [57] choosePhoto -> системный выбор файла
//       -> [58] onActivityResult -> [59] Photos.import
//       -> [60] replacePhoto -> [53] showPhoto
//   [61] EditActivity.onSaveInstanceState и [62] EditActivity.onRestoreInstanceState: фото и буква переживают поворот
//   [63] EditActivity.onDestroy: выход без сохранения, лишнюю копию фото удаляем
//
// экран 4: переписка
//   [64] ChatActivity.onCreate -> [46] Db.contact
//   [65] onStart -> [23] Events.listen -> [66] reload
//       -> [67] Db.messages -> [68] ChatActivity.getView: строка переписки
//       адаптер списка: [69] getCount, [70] getItem, [71] getItemId
//   кнопка отправки -> [72] send -> [73] hasSendPermission
//       -> [74] Db.addMessage -> [75] transmit
//       -> [76] SmsSentReceiver.intents
//   нажатие на неотправленное -> [77] confirmResend
//       -> [78] Db.restartSending -> [75] transmit
//   [79] onStop -> [41] Events.unlisten
//
// входящая SMS (приложение может быть закрыто)
//   [80] SmsReceiver.onReceive -> [81] Db.findByPhone -> [82] samePhone
//       -> [83] digitsOnly
//       -> [bonus_2] номер незнаком: [54] Db.insert
//       -> [74] Db.addMessage -> [84] Events.messagesChanged
//       -> открытый экран перерисовывается: [25] MainActivity.reload или [66] ChatActivity.reload
//
// ответ модема на отправку
//   [85] SmsSentReceiver.onReceive -> [86] Db.markFailed
//       или [87] Db.markSent -> [88] setStatus -> [84] Events.messagesChanged
//
// база данных, создаётся при первом обращении
//   [89] Db.onConfigure -> [90] Db.onCreate (новая база)
//       или [91] Db.onUpgrade (обновление старой)
//       -> [92] addStatusColumn, [93] addPhotoColumn
//
// бонусы
//   [bonus_1] фото контакта
//   [bonus_2] новый контакт при SMS с незнакомого номера
//   [bonus_3] оформление в стиле Material, без теней
//   [bonus_4] звонок контакту из приложения

// считаем запущенные экраны: ноль значит, что приложение не видно
// поворот экрана уходом в фон не считаем
class App : Application(), Application.ActivityLifecycleCallbacks {     // приложение получает события всех экранов
    private var started = 0                                             // сколько экранов сейчас видно

    // [1] onCreate: вызывается системой один раз при запуске, раньше любого экрана
    override fun onCreate() {                                           // начало работы приложения
        super.onCreate()                                                // стандартная подготовка
        registerActivityLifecycleCallbacks(this)                        // просим сообщать о событиях всех экранов
    }

    // [2] onActivityStarted: экран стал виден
    override fun onActivityStarted(activity: Activity) {                // вызывается системой для каждого экрана
        if (started == 0) {                                             // до этого видимых экранов не было, значит приложение вернулось
            val t = Prefs.backgroundTime(this)                          // [3] Prefs.backgroundTime: читаем, когда ушли в фон
            if (t > 0) {                                                // ноль значит, что время не записано
                // превращаем число в дату и время на языке телефона
                val text = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.MEDIUM).format(Date(t))
                // показываем сообщение со временем ухода в фон
                Toast.makeText(this, getString(R.string.last_background, text), Toast.LENGTH_LONG).show()
                Prefs.setBackgroundTime(this, 0L)                       // [4] Prefs.setBackgroundTime: второй раз не показываем
            }
        }
        started++                                                       // видимых экранов стало больше
    }

    // [5] onActivityStopped: экран перестал быть виден
    override fun onActivityStopped(activity: Activity) {                // вызывается системой для каждого экрана
        started--                                                       // видимых экранов стало меньше
        // видимых не осталось, и причина не в повороте экрана
        if (started == 0 && !activity.isChangingConfigurations) {
            Prefs.setBackgroundTime(this, System.currentTimeMillis())   // [4] Prefs.setBackgroundTime: запоминаем время
        }
    }

    // остальные события обязательны по интерфейсу, но здесь не нужны, поэтому тела пустые
    override fun onActivityCreated(a: Activity, s: Bundle?) {}          // [6] onActivityCreated: экран создан
    override fun onActivityResumed(a: Activity) {}                      // [7] onActivityResumed: экран получил управление
    override fun onActivityPaused(a: Activity) {}                       // [8] onActivityPaused: экран теряет управление
    // [9] onActivitySaveInstanceState: экран сохраняет состояние
    override fun onActivitySaveInstanceState(a: Activity, s: Bundle) {}
    override fun onActivityDestroyed(a: Activity) {}                    // [10] onActivityDestroyed: экран уничтожен
}

# ft_hangouts, только Linux, без root. Список команд: make help
#
# make печатает каждую команду перед запуском => руками:
# 	один раз в терминале:
# 			eval "$(make env)"
# 	или:	source <(make env))

# выполняем в bash
SHELL               := /bin/bash

# 	-u				обращение к незаданной переменной - ошибка
# 	-o pipefail		a | b - неудачная, если хоть что-то упало
# 	-с				выполни команду из переданной строки
.SHELLFLAGS         := -u -o pipefail -c

# Linux или Darwin (macOS)
OS_NAME := $(shell uname -s)

# папка для крупных файлов: ~/goinfre того, кто запускает make; другую можно задать: make install GOINFRE=/путь
# пишем $(HOME), а не ~: внутри переменных знак ~ не раскрывается
GOINFRE ?= $(HOME)/goinfre

# Переменные окружения => передаем каждой команде, только на Linux
# (комментарии только отдельной строкой: пробелы перед # попали бы в значение)
ifeq ($(OS_NAME),Linux)

# JDK 17                       Java 17 для Gradle и инструментов Android
export JAVA_HOME                := $(GOINFRE)/jdk

# Android SDK                   adb, эмулятор, образ телефона
export ANDROID_HOME             := $(GOINFRE)/Android/Sdk

# Android (ключи и настройки)   чтобы не занимать home
export ANDROID_USER_HOME        := $(GOINFRE)/android-user

# AVD                           виртуальные телефоны
export ANDROID_AVD_HOME         := $(GOINFRE)/android-user/avd

# GRADLE                        сам Gradle и библиотеки
export GRADLE_USER_HOME         := $(GOINFRE)/gradle

# старая переменная => значение конфликтует с ANDROID_HOME
unexport ANDROID_SDK_ROOT

# TOOLS_PATH                    чтобы работали java, sdkmanager, avdmanager, adb, emulator
TOOLS_PATH                      := $(GOINFRE)/jdk/bin:$(GOINFRE)/Android/Sdk/cmdline-tools/latest/bin:$(GOINFRE)/Android/Sdk/platform-tools:$(GOINFRE)/Android/Sdk/emulator
export PATH := $(TOOLS_PATH):$(PATH)

# IPV6FIX                       библиотека для модема эмулятора (tools/ipv6fix.c), с ней запускаем эмулятор
IPV6FIX                         := $(GOINFRE)/ipv6fix/ipv6fix.so
EMULATOR_PRELOAD                := LD_PRELOAD=$(IPV6FIX)

# на macOS берутся переменные терминала (~/.zshrc)
endif

# выводим по умолчанию
.DEFAULT_GOAL := help

# это команды, а не файлы
.PHONY: help env install check jdk sdk-tools packages ipv6fix build avd recreate emulator run lang EN RU FR sms sent inbox show_sms clean

help: ## Show help
	@awk -F':.*## ' '/^[a-z0-9_-]+:.*## /{printf "  make %-10s %s\n", $$1, $$2}' $(firstword $(MAKEFILE_LIST))

# make не может изменить ваш терминал, поэтому печатает команды, а выполняет их ваш shell.
# eval выполняет весь вывод: здесь только export и unset, все строки с @,
# а подсказка идёт в stderr и в eval не попадает
env:  ## Set variables for shell => eval "$(make env)"
    # в stderr:
	@echo >&2
	@echo '== To set in this terminal => eval "$$(make env)"' >&2
	@echo >&2
ifeq ($(OS_NAME),Linux)
	@echo 'export JAVA_HOME=$(JAVA_HOME)'
	@echo 'export ANDROID_HOME=$(ANDROID_HOME)'
	@echo 'export ANDROID_USER_HOME=$(ANDROID_USER_HOME)'
	@echo 'export ANDROID_AVD_HOME=$(ANDROID_AVD_HOME)'
	@echo 'export GRADLE_USER_HOME=$(GRADLE_USER_HOME)'
	@echo 'unset ANDROID_SDK_ROOT'
	@echo 'export PATH="$(TOOLS_PATH):$$PATH"'
	@echo
else
    # в stderr:
	@echo 'macOS: variables of this terminal are used, nothing to set' >&2
endif
    # в stderr:
	@echo >&2

# build в конце: Gradle и библиотеки скачиваются заранее, а не на защите
install: check jdk sdk-tools packages ipv6fix avd build  ## Download missing and build (check => jdk => sdk => packages => ipv6fix => avd => build):

check:  ##  > Check tools and KVM
	@echo
	@echo '== [1/7] Check required programs / KVM'
	@echo
	@type curl unzip tar sha256sum setsid gcc
	@echo
	@test -r /dev/kvm -a -w /dev/kvm && echo 'OK: KVM' || echo 'WARNING: /dev/kvm is not usable (эмулятор не запустится)'
	@echo

# jdk => нужны curl и tar
jdk:  ##  > Install JDK 17
	@echo
	@echo '== [2/7] JDK 17: download if javac does not work'
	@echo
	@"$$JAVA_HOME/bin/javac" -version || ( \
	  mkdir -p "$$JAVA_HOME" && \
	  curl -fL --retry 3 https://api.adoptium.net/v3/binary/latest/17/ga/linux/x64/jdk/hotspot/normal/eclipse \
	    | tar -xz -C "$$JAVA_HOME" --strip-components=1 \
	)
	@echo

# sdk-tools => нужны curl, sha256sum и unzip
sdk-tools:  ##  > Install sdkmanager (android tools)
	@echo
	@echo '== [3/7] Android command-line tools 20.0: download if missing => sdkmanager и avdmanager'
	@echo
	@test -x "$$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" || ( \
	  mkdir -p "$$ANDROID_HOME/cmdline-tools" && cd "$$ANDROID_HOME/cmdline-tools" && \
	  rm -rf latest cmdline-tools && \
	  curl -fL --retry 3 -o clt.zip https://dl.google.com/android/repository/commandlinetools-linux-14742923_latest.zip && \
	  echo '04453066b540409d975c676d781da1477479dde3761310f1a7eb92a1dfb15af7  clt.zip' | sha256sum -c && \
	  unzip -q clt.zip && mv cmdline-tools latest && rm clt.zip )
	@echo

# packages => нужны jdk и sdk-tools => запускает sdkmanager, которому нужна Java
# < <(yes): на вопросы о лицензиях отвечаем y без участия человека; не через "yes |",
# потому что с pipefail прерванный yes сделал бы всю команду неудачной
packages:  ##  > Install SDK packages (packages & phone image)
	@echo
	@echo '== [4/7] SDK packages: install if any is missing, licenses are accepted automatically [Ставим пакеты, если чего-то нет -> лицензии принимаются сами]'
	@echo
	test -f "$$ANDROID_HOME/platform-tools/adb" \
	  -a -f "$$ANDROID_HOME/platforms/android-36/android.jar" \
	  -a -f "$$ANDROID_HOME/build-tools/35.0.0/aapt" \
	  -a -f "$$ANDROID_HOME/emulator/emulator" \
	  -a -f "$$ANDROID_HOME/system-images/android-34/default/x86_64/system.img" \
	  || ( sdkmanager --licenses < <(yes) && sdkmanager \
	    "platform-tools" \
	    "platforms;android-36" \
	    "build-tools;35.0.0" \
	    "emulator" \
	    "system-images;android-34;default;x86_64" )
	@echo

# ipv6fix => нужен gcc. Без библиотеки на Linux, где из IPv6 есть только ::1,
# эмулятор остаётся без SIM и SMS не ходят. Пересобирается, только если изменился .c
ipv6fix:  ##  > Build the emulator modem fix [библиотека для SMS в эмуляторе]
ifeq ($(OS_NAME),Linux)
	@echo
	@echo '== [5/7] Emulator modem fix: build if missing or changed [Собираем библиотеку, чтобы в эмуляторе работали SMS]'
	@echo
	test $(IPV6FIX) -nt tools/ipv6fix.c || ( \
	  mkdir -p $(dir $(IPV6FIX)) && \
	  gcc -shared -fPIC -Wall -o $(IPV6FIX) tools/ipv6fix.c -ldl )
	@echo
else
	@echo 'macOS: emulator modem fix is not needed [на Mac не нужно]'
endif

# avd => нужны packages (нужен образ телефона)
# настройки как в install_env; hw.keyboard=yes => можно печатать с клавиатуры компьютера
avd:  ##  > Create the virtual phone [создать виртуальный телефон ft34]
	@echo
	@echo '== [6/7] Virtual phone ft34 (Android 14, no Google services): create if missing [Создаем ft34, если нет]'
	@echo
	test -f "$$ANDROID_AVD_HOME/ft34.avd/config.ini" || ( \
	  mkdir -p "$$ANDROID_AVD_HOME" && \
	  echo no | avdmanager create avd --force --name ft34 --device medium_phone \
	    --package "system-images;android-34;default;x86_64" && \
	  sed -i -E '/^(hw\.keyboard|hw\.ramSize|hw\.cpu\.ncore|vm\.heapSize|hw\.lcd\.width|hw\.lcd\.height|hw\.lcd\.density|disk\.dataPartition\.size|hw\.gpu\.enabled|hw\.gpu\.mode|hw\.initialOrientation) *=/d' \
	    "$$ANDROID_AVD_HOME/ft34.avd/config.ini" && \
	  printf '%s\n' hw.keyboard=yes hw.ramSize=2048 hw.cpu.ncore=4 vm.heapSize=256 \
	    hw.lcd.width=1080 hw.lcd.height=2400 hw.lcd.density=420 disk.dataPartition.size=6G \
	    hw.gpu.enabled=yes hw.gpu.mode=auto hw.initialOrientation=portrait \
	    >> "$$ANDROID_AVD_HOME/ft34.avd/config.ini" )
	@echo

# build	=> нужны jdk и packages
# Gradle -> скачивает всё нужное заранее
build:  ##  > Build the debug APK
	@echo
	@echo '== [7/7] Build [Собираем приложение]'
	@echo
	./gradlew assembleDebug
	@echo
	@echo 'APK: app/build/outputs/apk/debug/app-debug.apk'
	@echo

# телефон из коробки: удаляем ft34 со всеми приложениями и данными и создаем заново (цель avd)
# только Linux: цель avd ставит образ x86_64, на Mac телефон удалился бы и не создался
recreate:  ## Delete ft34 with all data and create it again [пересоздать телефон ft34 с нуля]
ifeq ($(OS_NAME),Linux)
	@echo
	@echo '== Recreate ft34: all apps, contacts and SMS on it will be lost [Все на телефоне ft34 пропадёт]'
	@echo
	@echo '== Stop ft34 if it is running [Выключаем ft34, если запущен]'
	@echo
	adb -e emu avd name | tr -d '\r' | grep -x ft34 && { adb -e emu kill; sleep 5; } || echo 'ft34 is not running [не запущен]'
	@echo
	@echo '== Delete ft34 [Удаляем]'
	@echo
	test ! -f "$$ANDROID_AVD_HOME/ft34.avd/config.ini" || avdmanager delete avd --name ft34
	@$(MAKE) --no-print-directory avd
	@echo
	@echo 'Дальше: make emulator, then make run'
	@echo
else
	@echo 'recreate works on Linux only, ft34 is not touched [только для Linux]'
endif

# запуск эмулятора на мак:
# 
# Эмулятор работает в фоне и не закрывается вместе с терминалом:
# 		nohup ~/Library/Android/sdk/emulator/emulator -avd ft34 > /tmp/emulator.log 2>&1 &
# 
# Без фона, с журналом прямо в терминале (Ctrl+C остановит эмулятор):
# 		~/Library/Android/sdk/emulator/emulator -avd ft34
# 
# Выключить:
# 		~/Library/Android/sdk/platform-tools/adb -e emu kill

# setsid: эмулятор не закроется от Ctrl+C и закрытия терминала
# LD_PRELOAD (только Linux): библиотека ipv6fix, чтобы в телефоне была SIM
# -no-snapshot-load: полная загрузка, без восстановления сохраненного состояния
# уже запущенный эмулятор не перезапускается: сначала adb -e emu kill
emulator: avd ipv6fix  ## Start the virtual phone and wait [запустить телефон и дождаться загрузки]
	@echo
	@echo '== Start the emulator if none is running, log: $(GOINFRE)/emulator.log'
	@echo
	adb devices | grep '^emulator-' || { $(EMULATOR_PRELOAD) setsid nohup emulator -avd ft34 -no-snapshot-load > $(GOINFRE)/emulator.log 2>&1 & }
	@echo
	@echo '== Wait for Android to boot, up to 5 minutes [Ждем загрузки Android, до 5 минут]'
	@echo
	timeout --foreground 300 adb -e wait-for-device shell 'while [ "$$(getprop sys.boot_completed)" != 1 ]; do sleep 3; done' \
	  || { tail -n 15 $(GOINFRE)/emulator.log; \
	       echo 'Try software graphics [Попробуйте программную графику]: $(EMULATOR_PRELOAD) emulator -avd ft34 -gpu swiftshader_indirect'; false; }
	@echo
	@echo '== Show the on-screen keyboard too, enable auto-rotate'
	@echo
	adb -e shell settings put secure show_ime_with_hard_keyboard 1
	adb -e shell settings put system accelerometer_rotation 1
	@echo
	@echo 'Emulator is ready'
	@echo

# всегда эмулятор, даже если подключён телефон: adb -e и ANDROID_SERIAL для Gradle
# adb -e get-serialno -> имя эмулятора | installDebug -> без подписи не сможем поставить
run: ## Install and open the app on the emulator [установить и открыть приложение на эмуляторе]
	@echo
	@echo '== Build and install on the emulator only'
	@echo
	ANDROID_SERIAL="$$(adb -e get-serialno)" ./gradlew installDebug
	@echo
	@echo '== Open the app'
	@echo
	adb -e shell am start -n com.wnormcor.fthangouts/.MainActivity
	@echo

# язык системы, как при смене в настройках телефона; только эмулятор (-e)
# нужен adb root (наш образ без Google services это позволяет): настройка => перезапуск оболочки Android
# sleep 3: настройка записывается с задержкой, без паузы она теряется при перезапуске
# свой язык приложения сбрасываем (уже без root), иначе приложение не будет следовать за системой
# make lang RU: для make слово RU - вторая цель, поэтому ниже есть пустые цели EN RU FR
LANGS       := EN RU FR
LANG_CHOICE := $(filter $(LANGS),$(MAKECMDGOALS))

$(LANGS):
	@:

lang: ## Set the system language [язык системы]: make lang EN|RU|FR
	@echo
	@echo '== System language, Android restarts for some seconds [Язык системы, Android перезапустится, подождите]'
	@echo
	@case '$(LANG_CHOICE)' in \
	  EN) tag=en-US ;; \
	  RU) tag=ru-RU ;; \
	  FR) tag=fr-FR ;; \
	  *)  echo 'Usage [Нужно выбрать один язык]: make lang EN|RU|FR'; exit 1 ;; \
	esac; \
	adb -e root && adb -e wait-for-device \
	  && adb -e shell "settings put system system_locales $$tag && setprop persist.sys.locale $$tag && sleep 3 \
	       && setprop sys.boot_completed 0 && stop && start" \
	  && adb -e shell 'for i in $$(seq 90); do [ "$$(getprop sys.boot_completed)" = 1 ] && exit 0; sleep 2; done; exit 1'; \
	status=$$?; \
	adb -e unroot; adb -e wait-for-device; \
	adb -e shell cmd locale set-app-locales com.wnormcor.fthangouts --locales > /dev/null 2>&1; \
	config="$$(adb -e shell am get-config | head -n 1)"; \
	if [ $$status = 0 ] && [[ $$config == *-$${tag%-*}-r* ]]; then echo "OK: $$tag"; \
	else echo "ERROR: the language was not changed [Язык не сменился]: $$config"; exit 1; fi
	@echo

# для sms => можно изменить: make sms NUM=5551234 TEXT="hi"
NUM  ?= 5551234
TEXT ?= Hello from make

sms:  ## Send a test SMS [отправить тестовую SMS]: make sms NUM=5551234 TEXT="hi"
	@echo
	@echo '== Send SMS to the emulator; an unknown number becomes a new contact in the app'
	@echo
	adb -e emu sms send "$(NUM)" "$(TEXT)"
	@echo

# только эмулятор (-e) => на настоящем телефоне это показало бы личную переписку
sent:  ## Show sent SMS [отправленные SMS]
	@echo
	@echo '== SMS sent by the emulator [SMS отправленные устройством]'
	@echo
	adb -e shell 'content query --uri content://sms/sent --projection address:body'
	@echo

# входящие из системного хранилища телефона: все, не только от сохранённых контактов
inbox:  ## Show received SMS [входящие SMS]
	@echo
	@echo '== SMS received by the emulator [SMS полученные устройством]'
	@echo
	adb -e shell 'content query --uri content://sms/inbox --projection address:body'
	@echo

show_sms:  ## Show all SMS [все SMS: входящие и отправленные]
	@echo
	@echo '== All SMS: type: 1=received, 2=sent, 3=draft [type: 1=входящее, 2=отправленное, 3=черновик]'
	@echo
	adb -e shell 'content query --uri content://sms --projection address:body:type'
	@echo

# только эмулятор (-e); run-as открывает данные приложения только в debug-версии
db:  ## Show the app database [показать базу данных приложения]
	@echo
	@echo '== Contacts [Контакты]'
	@echo
	adb -e shell "run-as com.wnormcor.fthangouts sqlite3 -header -column databases/fthangouts.db 'SELECT * FROM contacts'"
	@echo
	@echo '== Messages, incoming: received and sent [Сообщения: входящие и отправленные]'
	@echo
	adb -e shell "run-as com.wnormcor.fthangouts sqlite3 -header -column databases/fthangouts.db \"SELECT id, contact_id, incoming, datetime(time/1000, 'unixepoch', 'localtime') AS time, body FROM messages\""
	@echo

clean:  ## Remove build output
	@echo
	@echo '== Clean [Удалить результаты сборки]'
	@echo
	rm -rf build app/build .gradle .kotlin local.properties
	@echo

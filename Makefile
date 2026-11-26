# ft_hangouts: установка, эмулятор, сборка и запуск. Список команд: make help
#
# Linux (без root): всё скачивается в $(GOINFRE), по умолчанию ~/goinfre
# macOS: используются Android SDK и Java из установленной Android Studio

# --- виртуальный телефон, тот же, что на Mac (можно изменить: make emulator API=...)
export API       ?= 37.0
export IMAGE_TAG ?= google_apis_playstore
export DEVICE    ?= medium_phone
export AVD       ?= ft42

# --- что нужно для сборки (совпадает с app/build.gradle.kts)
export COMPILE_API ?= 36
export BUILD_TOOLS ?= 35.0.0

ifeq ($(shell uname -s),Darwin)
  export ANDROID_HOME ?= $(HOME)/Library/Android/sdk
  export JAVA_HOME    ?= /Applications/Android Studio.app/Contents/jbr/Contents/Home
else
  export GOINFRE            ?= $(HOME)/goinfre
  export ANDROID_HOME       := $(GOINFRE)/android-sdk
  export ANDROID_USER_HOME  := $(GOINFRE)/android-user
  export ANDROID_AVD_HOME   := $(GOINFRE)/android-user/avd
  export GRADLE_USER_HOME   := $(GOINFRE)/gradle
  # локальный JDK, если make install его скачал
  ifneq ($(wildcard $(GOINFRE)/jdk/bin/javac),)
    export JAVA_HOME := $(GOINFRE)/jdk
  endif
endif

.DEFAULT_GOAL := help
.PHONY: help install build emulator run sms clean

help:  ## Show this list
	@awk -F':.*## ' '/^[a-z-]+:.*## /{printf "  make %-10s %s\n", $$1, $$2}' $(firstword $(MAKEFILE_LIST))

install:  ## Download what is missing (EMULATOR=0: build tools only)
	@bash scripts/install.sh

build:  ## Build the debug APK
	./gradlew assembleDebug
	@echo 'APK: app/build/outputs/apk/debug/app-debug.apk'

emulator:  ## Create the virtual phone if needed, start it and wait
	@bash scripts/device.sh emulator

run:  ## Install and open the app (connected phone, otherwise emulator)
	@bash scripts/device.sh run

sms:  ## Send a test SMS to the emulator: make sms NUM=5551234 TEXT="hi"
	@bash scripts/device.sh sms

clean:  ## Remove build output
	rm -rf build app/build .gradle .kotlin local.properties

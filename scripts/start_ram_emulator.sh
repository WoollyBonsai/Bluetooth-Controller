#!/usr/bin/env bash
mkdir -p /dev/shm/android_avd_ram/medium_phone/snapshots
mkdir -p /dev/shm/android_avd_ram/medium_phone/data
ln -sfn /dev/shm/android_avd_ram/medium_phone/snapshots ~/.android/avd/medium_phone.avd/snapshots

export ANDROID_SDK_ROOT=/home/woolly/Development/android-sdk
export ANDROID_HOME=/home/woolly/Development/android-sdk

exec /home/woolly/Development/android-sdk/emulator/emulator \
  -avd medium_phone \
  -memory 2048 \
  -no-snapshot-save \
  -no-snapshot-load \
  -no-snapstorage \
  -gpu host \
  "$@"

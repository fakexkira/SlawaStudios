#!/bin/sh
# Baut das Windows-Programm (braucht mingw-w64: apt install mingw-w64)
cd "$(dirname "$0")" || exit 1
x86_64-w64-mingw32-gcc -O2 -Wall -Wextra -municode -mwindows -static -s fakehack.c -o fake-hack.exe -luser32 -lgdi32 \
  && cp fake-hack.exe fake-hack.scr && echo "OK: fake-hack.exe / fake-hack.scr"

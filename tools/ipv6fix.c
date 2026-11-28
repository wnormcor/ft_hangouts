/*
 * Fix for the Android emulator on Linux without IPv6 (only ::1 on loopback).
 * Исправление эмулятора на Linux, где из IPv6 есть только локальный ::1.
 *
 * Problem: the emulator connects to its modem at ::1 with the AI_ADDRCONFIG
 * flag, the system refuses the address, the phone has "No SIM", no SMS.
 * Проблема: с этим флагом система не выдаёт адрес модема, и SMS не ходят.
 *
 * This library calls the system getaddrinfo() without that flag. It affects
 * only programs started with LD_PRELOAD. No root needed.
 * Библиотека убирает флаг только у программ, запущенных с LD_PRELOAD.
 *
 * Build / сборка: make ipv6fix      Use / запуск: make emulator
 */
#define _GNU_SOURCE
#include <dlfcn.h>
#include <netdb.h>
#include <sys/socket.h>
#include <sys/types.h>

typedef int (*gai_fn)(const char *, const char *, const struct addrinfo *, struct addrinfo **);

int getaddrinfo(const char *node, const char *service,
                const struct addrinfo *hints, struct addrinfo **res)
{
    gai_fn real = (gai_fn)dlsym(RTLD_NEXT, "getaddrinfo");
    struct addrinfo copy;

    if (hints) {
        copy = *hints;
        copy.ai_flags &= ~AI_ADDRCONFIG;
        hints = &copy;
    }
    return real(node, service, hints, res);
}

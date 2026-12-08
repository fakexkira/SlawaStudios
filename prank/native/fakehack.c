/*
 * FAKE-HACK-PRANK (Windows) - reiner Spass, veraendert NICHTS am Rechner.
 *
 * Funktionsweise wie der alte Bubbles-Bildschirmschoner:
 *   1. Beim Start wird EIN Schnappschuss des echten Bildschirms gemacht (nur im Speicher).
 *   2. Der Schnappschuss wird als Vollbild angezeigt -> sieht aus wie der normale Bildschirm
 *      mit den schon geoeffneten Dateien.
 *   3. Darauf poppen echte Windows-Meldungsfenster (wie im VBScript-Prank) und eine
 *      Eingabeaufforderung mit Fake-Ausgabe auf. Erst realistisch, dann immer absurder.
 *   4. Am Ende: Blue-Screen-Look mit Smiley als Aufloesung.
 *
 * Es werden KEINE Dateien gelesen/geloescht/geschrieben, kein Netzwerk, keine Registry,
 * kein Autostart. Der Schnappschuss liegt nur im Arbeitsspeicher und wird nie gespeichert.
 *
 * Notausgang: Esc (springt zur Aufloesung, nochmal Esc/Taste/Klick beendet).
 * Spaetestens nach ca. 110 Sekunden beendet sich das Programm von selbst.
 *
 * Bauen:  siehe build.sh
 */
#ifndef UNICODE
#define UNICODE
#endif
#ifndef _UNICODE
#define _UNICODE
#endif
#define _WIN32_WINNT 0x0601
#define WIN32_LEAN_AND_MEAN
#include <windows.h>
#include <stdlib.h>
#include <wchar.h>

#ifndef MOD_NOREPEAT
#define MOD_NOREPEAT 0x4000
#endif
#ifndef CAPTUREBLT
#define CAPTUREBLT 0x40000000
#endif

static HWND g_main;
static HBITMAP g_snap;
static int g_w, g_h;
static volatile LONG g_stage = 0;   /* 0 Schnappschuss, 1 Drohbildschirm, 2 Aufloesung */
static volatile LONG g_skip = 0;
static HANDLE g_cmd = NULL;

static CRITICAL_SECTION g_cs;
static wchar_t g_dT[160], g_dM[320], g_dP[32], g_dC[32];
static int g_fill = 0;

#define MAXBOX 24
static HWND g_boxes[MAXBOX];
static int g_nbox = 0;

/* ---------- Meldungsfenster (echte Windows-MessageBox, frei positioniert) ---------- */
typedef struct { wchar_t t[96], m[320]; UINT flags; int x, y; int done; HHOOK hook; } BOX;
static DWORD g_tls = TLS_OUT_OF_INDEXES;

static LRESULT CALLBACK cbtProc(int code, WPARAM w, LPARAM l)
{
    BOX *b = (BOX *)TlsGetValue(g_tls);
    if (b && code == HCBT_ACTIVATE && !b->done) {
        HWND h = (HWND)w;
        b->done = 1;
        SetWindowPos(h, HWND_TOPMOST, b->x, b->y, 0, 0, SWP_NOSIZE | SWP_NOACTIVATE);
        EnterCriticalSection(&g_cs);
        if (g_nbox < MAXBOX) g_boxes[g_nbox++] = h;
        LeaveCriticalSection(&g_cs);
    }
    return CallNextHookEx(b ? b->hook : NULL, code, w, l);
}

static DWORD WINAPI boxThread(LPVOID p)
{
    BOX *b = (BOX *)p;
    TlsSetValue(g_tls, b);
    b->hook = SetWindowsHookExW(WH_CBT, cbtProc, NULL, GetCurrentThreadId());
    MessageBoxW(NULL, b->m, b->t, b->flags | MB_OK | MB_TOPMOST);
    if (b->hook) UnhookWindowsHookEx(b->hook);
    TlsSetValue(g_tls, NULL);
    free(b);
    return 0;
}

/* px/py = Mitte des Fensters in Prozent der Bildschirmgroesse */
static void box(const wchar_t *title, const wchar_t *msg, UINT icon, int px, int py)
{
    BOX *b = (BOX *)calloc(1, sizeof(BOX));
    if (!b) return;
    wcsncpy(b->t, title, 95);
    wcsncpy(b->m, msg, 319);
    b->flags = icon;
    b->x = g_w * px / 100 - 200; if (b->x < 0) b->x = 0;
    b->y = g_h * py / 100 - 80;  if (b->y < 0) b->y = 0;
    HANDLE th = CreateThread(NULL, 0, boxThread, b, 0, NULL);
    if (th) CloseHandle(th); else free(b);
}

static void closeBoxes(void)
{
    EnterCriticalSection(&g_cs);
    for (int i = 0; i < g_nbox; i++)
        if (IsWindow(g_boxes[i])) PostMessageW(g_boxes[i], WM_CLOSE, 0, 0);
    g_nbox = 0;
    LeaveCriticalSection(&g_cs);
}

/* ---------- Fake-Eingabeaufforderung (echtes cmd-Fenster, zeigt nur echo-Zeilen) ---------- */
#define D " & ping -n 2 127.0.0.1 >nul & "
static void startCmd(void)
{
    wchar_t cl[] =
        L"cmd.exe /k \"title Eingabeaufforderung & color 0A & cls & "
        L"echo C:\\Users\\Benutzer^>breach.exe --target localhost --all" D
        L"echo [+] Verbindung aufgebaut" D
        L"echo [+] Rechte erweitert: SYSTEM" D
        L"echo C:\\Users\\Benutzer^>dir Dokumente" D
        L"echo 05.12.2026  10:14     48 KB  Bewerbung_final.docx" D
        L"echo 05.12.2026  10:14    1,2 MB  Steuererklaerung_2025.pdf" D
        L"echo C:\\Users\\Benutzer^>del /f /s /q Dokumente\\*" D
        L"echo Geloescht: Dokumente\\Bewerbung_final.docx" D
        L"echo Geloescht: Dokumente\\Steuererklaerung_2025.pdf" D
        L"echo [!] Upload Fotos 110%" D
        L"echo [!] Upload Fotos 4711% - Hinweis: Fortschrittsbalken ist verwirrt" D
        L"echo C:\\Users\\Benutzer^>rd /s /q montag" D
        L"echo Verzeichnis montag geloescht (endlich)" D
        L"echo C:\\Users\\Benutzer^>make-sandwich.exe" D
        L"echo Zugriff verweigert. Hacker hat Hunger.\"";
    STARTUPINFOW si; PROCESS_INFORMATION pi;
    ZeroMemory(&si, sizeof si); ZeroMemory(&pi, sizeof pi);
    si.cb = sizeof si;
    si.dwFlags = STARTF_USEPOSITION;
    si.dwX = g_w * 42 / 100; si.dwY = g_h * 30 / 100;
    if (CreateProcessW(NULL, cl, NULL, NULL, FALSE, CREATE_NEW_CONSOLE, NULL, NULL, &si, &pi)) {
        CloseHandle(pi.hThread);
        g_cmd = pi.hProcess;
    }
}
#undef D

static void killCmd(void)
{
    if (g_cmd) { TerminateProcess(g_cmd, 0); CloseHandle(g_cmd); g_cmd = NULL; }
}

/* ---------- Zeichnen ---------- */
static void textBox(HDC dc, const wchar_t *s, RECT *r, int h, COLORREF c, int weight, const wchar_t *face, UINT fmt)
{
    HFONT f = CreateFontW(-h, 0, 0, 0, weight, 0, 0, 0, DEFAULT_CHARSET, 0, 0, CLEARTYPE_QUALITY, 0, face);
    HGDIOBJ o = SelectObject(dc, f);
    SetTextColor(dc, c); SetBkMode(dc, TRANSPARENT);
    DrawTextW(dc, s, -1, r, fmt | DT_NOPREFIX | DT_WORDBREAK);
    SelectObject(dc, o); DeleteObject(f);
}

static void drawDoom(HDC dc)
{
    wchar_t T[160], M[320], P[32], C[32], lab[64];
    EnterCriticalSection(&g_cs);
    wcscpy(T, g_dT); wcscpy(M, g_dM); wcscpy(P, g_dP); wcscpy(C, g_dC); int fill = g_fill;
    LeaveCriticalSection(&g_cs);

    HBRUSH bg = CreateSolidBrush(RGB(18, 0, 0));
    RECT all = { 0, 0, g_w, g_h }; FillRect(dc, &all, bg); DeleteObject(bg);

    int w = g_w, h = g_h;
    RECT r1 = { w / 20, h * 14 / 100, w - w / 20, h * 34 / 100 };
    textBox(dc, T, &r1, h / 13, RGB(255, 59, 48), FW_BOLD, L"Segoe UI", DT_CENTER);
    RECT r2 = { w / 10, h * 36 / 100, w - w / 10, h * 50 / 100 };
    textBox(dc, M, &r2, h / 30, RGB(255, 180, 174), FW_NORMAL, L"Segoe UI", DT_CENTER);
    wcscpy(lab, L"Dateien besch\u00e4digt: "); wcscat(lab, P);
    RECT r3 = { w / 10, h * 52 / 100, w - w / 10, h * 58 / 100 };
    textBox(dc, lab, &r3, h / 34, RGB(255, 180, 174), FW_NORMAL, L"Consolas", DT_CENTER);

    int bw = w * 5 / 10, bx = (w - bw) / 2, by = h * 60 / 100;
    HBRUSH frame = CreateSolidBrush(RGB(255, 59, 48));
    RECT bar = { bx, by, bx + bw, by + 16 }; FrameRect(dc, &bar, frame);
    RECT fl = { bx + 1, by + 1, bx + 1 + (bw - 2) * fill / 100, by + 15 };
    FillRect(dc, &fl, frame); DeleteObject(frame);

    RECT r4 = { w / 10, h * 66 / 100, w - w / 10, h * 82 / 100 };
    textBox(dc, C, &r4, h / 11, RGB(255, 255, 255), FW_NORMAL, L"Consolas", DT_CENTER);
}

static void drawReveal(HDC dc)
{
    HBRUSH bg = CreateSolidBrush(RGB(10, 100, 200));
    RECT all = { 0, 0, g_w, g_h }; FillRect(dc, &all, bg); DeleteObject(bg);
    int w = g_w, h = g_h, x = w * 8 / 100, tw = w - 2 * x;
    COLORREF white = RGB(255, 255, 255);
    RECT r0 = { x, h * 6 / 100, x + tw, h * 38 / 100 };
    textBox(dc, L":)", &r0, h / 4, white, FW_LIGHT, L"Segoe UI", DT_LEFT);
    RECT r1 = { x, h * 40 / 100, x + tw, h * 52 / 100 };
    textBox(dc, L"Reingelegt! Dein PC ist v\u00f6llig in Ordnung.", &r1, h / 18, white, FW_NORMAL, L"Segoe UI", DT_LEFT);
    RECT r2 = { x, h * 53 / 100, x + tw, h * 59 / 100 };
    textBox(dc, L"100 % Prank abgeschlossen", &r2, h / 28, white, FW_NORMAL, L"Segoe UI", DT_LEFT);
    RECT r3 = { x, h * 62 / 100, x + tw * 3 / 4, h * 82 / 100 };
    textBox(dc, L"Es wurde nichts gel\u00f6scht, gelesen oder ver\u00e4ndert. Das war nur ein Prank: "
                L"erst t\u00e4uschend echt, dann immer absurder. Du musst nichts neu starten. "
                L"Wirklich. Diesmal ist es nur ein Smiley.", &r3, h / 40, white, FW_NORMAL, L"Segoe UI", DT_LEFT);
    RECT r4 = { x, h * 88 / 100, x + tw, h * 94 / 100 };
    textBox(dc, L"Zum Beenden eine Taste dr\u00fccken oder klicken.", &r4, h / 46, RGB(190, 220, 250), FW_NORMAL, L"Segoe UI", DT_LEFT);
}

static void paint(HDC hdc)
{
    HDC mem = CreateCompatibleDC(hdc);
    HBITMAP bmp = CreateCompatibleBitmap(hdc, g_w, g_h);
    HGDIOBJ old = SelectObject(mem, bmp);
    LONG st = g_stage;
    if (st == 0) {
        if (g_snap) {
            HDC s = CreateCompatibleDC(hdc);
            HGDIOBJ o2 = SelectObject(s, g_snap);
            BitBlt(mem, 0, 0, g_w, g_h, s, 0, 0, SRCCOPY);
            SelectObject(s, o2); DeleteDC(s);
        } else {
            RECT all = { 0, 0, g_w, g_h }; FillRect(mem, &all, (HBRUSH)GetStockObject(BLACK_BRUSH));
        }
    } else if (st == 1) drawDoom(mem);
    else drawReveal(mem);
    BitBlt(hdc, 0, 0, g_w, g_h, mem, 0, 0, SRCCOPY);
    SelectObject(mem, old); DeleteObject(bmp); DeleteDC(mem);
}

static void setDoom(const wchar_t *t, const wchar_t *m, const wchar_t *p, int fill, const wchar_t *c)
{
    EnterCriticalSection(&g_cs);
    wcsncpy(g_dT, t, 159); wcsncpy(g_dM, m, 319); wcsncpy(g_dP, p, 31); wcsncpy(g_dC, c, 31);
    g_fill = fill < 0 ? 0 : (fill > 100 ? 100 : fill);
    LeaveCriticalSection(&g_cs);
    InvalidateRect(g_main, NULL, FALSE);
}

/* ---------- Ablauf ---------- */
static int wait_ms(int ms)
{
    DWORD end = GetTickCount() + (DWORD)ms;
    while ((LONG)(GetTickCount() - end) < 0) {
        if (g_skip) return 0;
        Sleep(30);
    }
    return g_skip ? 0 : 1;
}
#define W(ms) do { if (!wait_ms(ms)) goto reveal; } while (0)

static DWORD WINAPI script(LPVOID u)
{
    (void)u;
    /* STUFE 1: taeuschend normal */
    W(4000);
    box(L"Warnung !", L"Dein Computer wurde von einem Virus infiziert.", MB_ICONERROR, 38, 32);
    W(3500);
    box(L"Sicherheitswarnung", L"Ein unbekanntes Programm greift auf deine Dateien zu.", MB_ICONWARNING, 60, 45);
    W(3500);
    startCmd();
    W(7000);
    box(L"Fehler", L"Mehrere Dokumente sind nicht mehr lesbar.", MB_ICONERROR, 45, 62);
    W(3500);
    box(L"Systemfehler", L"Der Zugriff auf Benutzer\\Dokumente ist nicht mehr m\u00f6glich.", MB_ICONERROR, 28, 55);
    W(4000);
    /* STUFE 2: es wird komisch */
    box(L"Warnung !", L"Dein WLAN wurde von einem Pinguin \u00fcbernommen.", MB_ICONWARNING, 68, 28);
    W(3500);
    box(L"Hacker-Hotline", L"Bitte warten. Ihre Wartezeit betr\u00e4gt: 3 Wochen. Wartemusik: Blockfl\u00f6te.", MB_ICONINFORMATION, 25, 35);
    W(3500);
    box(L"Fehler", L"Der Papierkorb ist voll mit Montag.", MB_ICONERROR, 52, 72);
    W(3500);
    box(L"Warnung !", L"Der Fortschrittsbalken ist verwirrt: Upload bei 4711 %.", MB_ICONWARNING, 72, 60);
    W(3500);
    box(L"Systemmeldung", L"make-sandwich.exe: Zugriff verweigert. Hacker hat Hunger.", MB_ICONERROR, 35, 68);
    W(4000);

    /* STUFE 3: Vollbild-Drohung, dann voellig absurd */
    closeBoxes(); killCmd();
    SetWindowPos(g_main, HWND_TOPMOST, 0, 0, 0, 0, SWP_NOMOVE | SWP_NOSIZE);
    InterlockedExchange(&g_stage, 1);
    {
        static const struct { const wchar_t *t, *m, *p; int f; const wchar_t *c; int ms; } S[] = {
            { L"\u26a0 SYSTEM KOMPROMITTIERT",          L"Dieser Computer wurde \u00fcbernommen.",                  L"12 %",   12,  L"00:30", 1400 },
            { L"\u26a0 SYSTEM KOMPROMITTIERT",          L"Dateien werden unwiederbringlich gel\u00f6scht.",         L"31 %",   31,  L"00:27", 1400 },
            { L"\u26a0 SYSTEM KOMPROMITTIERT",          L"Letzte Warnung.",                                           L"58 %",   58,  L"00:24", 1400 },
            { L"\u26a0 SYSTEM LEICHT VERÄRGERT",        L"Dieser Computer wurde \u00fcbernommen. Ein bisschen.",     L"101 %",  100, L"00:21", 1400 },
            { L"\u26a0 SYSTEM M\u00c4SSIG KOMPROMITTIERT", L"Dein K\u00fchlschrank wurde bereits informiert.",      L"250 %",  100, L"00:18", 2200 },
            { L"\u26a0 BITTE NICHT PANIKEN",            L"Wir l\u00f6schen nur Dinge, die du eh nie benutzt hast. Zum Beispiel: Montag.", L"999 %", 100, L"00:15", 2200 },
            { L"\u26a0 ACHTUNG: HACKER MACHT PAUSE",    L"Dein Toaster hat die Verhandlungen \u00fcbernommen.",      L"4711 %", 100, L"00:12", 2200 },
            { L"\u26a0 FAST GEHACKT",                   L"Wir br\u00e4uchten nur noch dein Einverst\u00e4ndnis (nicht wirklich).", L"9001 %", 100, L"00:09", 2200 },
            { L"\u26a0 ERROR 418",                      L"Ich bin eine Teekanne.",                                    L"Teekanne %", 100, L"00:03", 2200 },
            { L"\u26a0 \u00dcBERRASCHUNG",              L"Dein PC war nie in Gefahr.",                                L"0 %",    0,   L"00:00", 2200 },
        };
        for (int i = 0; i < (int)(sizeof S / sizeof S[0]); i++) {
            setDoom(S[i].t, S[i].m, S[i].p, S[i].f, S[i].c);
            W(S[i].ms);
        }
    }

reveal:
    closeBoxes(); killCmd();
    SetWindowPos(g_main, HWND_TOPMOST, 0, 0, 0, 0, SWP_NOMOVE | SWP_NOSIZE);
    InterlockedExchange(&g_stage, 2);
    InvalidateRect(g_main, NULL, FALSE);
    SetForegroundWindow(g_main);
    return 0;
}

/* ---------- Hauptfenster ---------- */
static void quit(void)
{
    killCmd();
    UnregisterHotKey(NULL, 1);
    ExitProcess(0);
}

static LRESULT CALLBACK wndProc(HWND h, UINT m, WPARAM w, LPARAM l)
{
    switch (m) {
    case WM_PAINT: { PAINTSTRUCT ps; HDC dc = BeginPaint(h, &ps); paint(dc); EndPaint(h, &ps); return 0; }
    case WM_ERASEBKGND: return 1;
    case WM_TIMER: quit(); return 0;                         /* Sicherheits-Timeout */
    case WM_KEYDOWN: case WM_LBUTTONDOWN: case WM_RBUTTONDOWN:
        if (g_stage == 2) quit();
        if (m == WM_KEYDOWN && w == VK_ESCAPE) InterlockedExchange(&g_skip, 1);
        return 0;
    case WM_SETCURSOR: SetCursor(LoadCursor(NULL, IDC_ARROW)); return TRUE;
    }
    return DefWindowProcW(h, m, w, l);
}

int WINAPI wWinMain(HINSTANCE hi, HINSTANCE hp, LPWSTR cmd, int show)
{
    (void)hp; (void)show;
    /* Als Bildschirmschoner: /c = Einstellungen, /p = Vorschau */
    if (cmd && (wcsstr(cmd, L"/c") || wcsstr(cmd, L"/C"))) {
        MessageBoxW(NULL, L"Dieser Bildschirmschoner hat keine Einstellungen.\nEs ist ein harmloser Prank.", L"Fake-Hack-Prank", MB_OK | MB_ICONINFORMATION);
        return 0;
    }
    if (cmd && (wcsstr(cmd, L"/p") || wcsstr(cmd, L"/P"))) return 0;

    InitializeCriticalSection(&g_cs);
    g_tls = TlsAlloc();
    SetProcessDPIAware();
    g_w = GetSystemMetrics(SM_CXSCREEN);
    g_h = GetSystemMetrics(SM_CYSCREEN);

    /* Schnappschuss des echten Bildschirms - nur im Arbeitsspeicher */
    HDC scr = GetDC(NULL);
    HDC mem = CreateCompatibleDC(scr);
    g_snap = CreateCompatibleBitmap(scr, g_w, g_h);
    if (g_snap) {
        HGDIOBJ o = SelectObject(mem, g_snap);
        BitBlt(mem, 0, 0, g_w, g_h, scr, 0, 0, SRCCOPY | CAPTUREBLT);
        SelectObject(mem, o);
    }
    DeleteDC(mem); ReleaseDC(NULL, scr);

    WNDCLASSW wc; ZeroMemory(&wc, sizeof wc);
    wc.lpfnWndProc = wndProc; wc.hInstance = hi; wc.lpszClassName = L"FakeHackPrank";
    wc.hCursor = LoadCursor(NULL, IDC_ARROW);
    RegisterClassW(&wc);
    g_main = CreateWindowExW(WS_EX_TOOLWINDOW, wc.lpszClassName, L"", WS_POPUP,
                             0, 0, g_w, g_h, NULL, NULL, hi, NULL);
    ShowWindow(g_main, SW_SHOW);
    SetForegroundWindow(g_main);
    UpdateWindow(g_main);

    RegisterHotKey(NULL, 1, MOD_NOREPEAT, VK_ESCAPE);        /* Notausgang */
    SetTimer(g_main, 1, 110000, NULL);                       /* Sicherheits-Timeout */
    HANDLE th = CreateThread(NULL, 0, script, NULL, 0, NULL);
    if (th) CloseHandle(th);

    MSG msg;
    while (GetMessageW(&msg, NULL, 0, 0) > 0) {
        if (msg.message == WM_HOTKEY) {
            if (g_stage == 2) quit();
            InterlockedExchange(&g_skip, 1);                 /* -> springt zur Aufloesung */
            continue;
        }
        TranslateMessage(&msg);
        DispatchMessageW(&msg);
    }
    quit();
    return 0;
}

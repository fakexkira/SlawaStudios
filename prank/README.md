# Fake-Hack-Prank

Eine einzelne HTML-Datei (`fake-hack.html`), die eine Hacker-Szene vorspielt:
Auf einem Fake-Desktop öffnen sich **sechs Terminals an verschiedenen Stellen des Bildschirms** (weiße Schrift, viel Text, viele Fehlermeldungen) (eines „hackt“, eines lädt Dateien hoch,
eines löscht Programme, eines beschädigt Dateien/System), dazu poppen **elf realistische Windows-Meldungen** auf.
Am Ende wird der Bildschirm schwarz und es kommt der **Windows-10-Blue-Screen**: die Auflösung steht im
unteren Textfeld mit eigenem Stoppcode `PRANK_ERFOLGREICH_DURCHGEFUEHRT (0xFA4E0001)`.

**Sie verändert nichts:** kein Netzwerk, keine Installation, nichts wird gespeichert.
Es ist nur Anzeige im Browserfenster.

**Echte Dateinamen (optional):** Mit der Taste `O` wählst du einen Ordner; nur dessen *Namen* (nur lesen, bleibt im Speicher) tauchen dann in den „Lösch“-Terminals auf. Ohne Auswahl werden ausgedachte Namen genutzt. Braucht Chrome/Edge.

## Benutzung
1. `fake-hack.html` per Doppelklick im Browser öffnen (Chrome/Edge/Firefox). **Der Prank startet sofort von selbst.**
2. Die Hauptansicht ist ein Fake-Desktop mit Symbolen und Taskleiste. Dort öffnen sich "von allein" Fenster, Tabs und das Terminal.
3. Für den vollen Effekt `F11` drücken (oder einmal irgendwo klicken: dann geht er ins Vollbild).
4. Nach ca. 65 Sekunden: schwarz, dann Blue Screen mit Prozentzähler und der Auflösung im unteren Textfeld. Auf dem Blue Screen beendet eine Taste das Vollbild, `R` startet den Prank neu.

## Notausgang
`Esc` oder `Q` (oder Vollbild verlassen) springt sofort zum Blue Screen mit der Auflösung.

## Fair bleiben
Nur bei Leuten, die den Spaß verstehen und denen du es direkt danach erklärst.
Kein Geld, keine Telefonnummern, keine echten Firmenlogos – so bleibt es ein Spaß und keine Betrugsmasche.

---

## Windows-Programm: der Prank direkt auf dem echten Bildschirm (`native/`)

`native/fake-hack.exe` (identisch als `fake-hack.scr`) arbeitet wie der alte **Bubbles-Bildschirmschoner**:

1. Beim Start macht es **einen Schnappschuss deines echten Bildschirms** (nur im Arbeitsspeicher, wird nie gespeichert).
2. Der Schnappschuss wird als Vollbild gezeigt, es sieht aus wie dein normaler Bildschirm mit den **schon geöffneten Dateien**.
3. Darauf öffnen sich **sechs echte Eingabeaufforderungs-Fenster an verschiedenen Stellen** (weiße Schrift) (hacken / hochladen / Programme löschen / Dateien beschädigen, nur `echo`-Zeilen) und **elf echte Windows-Meldungsfenster** („Warnung ! – Dein Computer wurde von einem Virus infiziert.“ u. a.).
4. Zum Schluss wird der Bildschirm schwarz, dann kommt der **Blue Screen im Win10-Look**; die Auflösung steht im unteren Textfeld mit dem Stoppcode `PRANK_ERFOLGREICH_DURCHGEFUEHRT (0xFA4E0001)`.

**Benutzen:** Doppelklick auf `fake-hack.exe` (oder die `.scr` per Rechtsklick → *Testen*). Kein Installieren nötig.
**Notausgang:** `Esc` springt zur Auflösung; dort beendet eine Taste oder ein Klick das Programm. Nach spätestens ca. 150 s beendet es sich selbst.
**Dauer:** ca. 75 Sekunden.

**Harmlos:** Es werden nur Dateinamen gelesen (`FindFirstFile`), damit die Fake-Löschmeldungen echte Namen deiner Ordner und Programme zeigen; nichts wird geöffnet, gelöscht, geschrieben oder gesendet. Kein Netzwerk, keine Registry, kein Autostart (importiert nur `user32`, `gdi32`, `kernel32`, `msvcrt`, ohne Lösch-/Schreib-/Netzwerkfunktionen). Die Eingabeaufforderungs-Fenster geben nur `echo`-Zeilen aus.

**Hinweise**
- Die Datei ist **nicht digital signiert**. Windows SmartScreen / Defender kann warnen („Unbekannter Herausgeber“), dann *Weitere Informationen → Trotzdem ausführen*. Der komplette Quellcode liegt in `native/fakehack.c`.
- Das Programm wurde unter Linux für Windows **cross-kompiliert**. Ein Lauf auf echtem Windows war in der Entwicklungsumgebung nicht möglich. Teste es also zuerst selbst.
- Neu bauen: `native/build.sh` (braucht `mingw-w64`).
- Nur bei Leuten einsetzen, die den Spaß verstehen, und danach sofort erklären.

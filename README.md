# GFN Queue Overlay

Aplikacja Android napisana w Kotlinie z małą nakładką nad **GeForce NOW**. Wyświetla pozycję w kolejce, szacowany czas oczekiwania (ETA), lokalizację serwera oraz odległość od Polski.

Nazwa pakietu aplikacji: **`pl.xadix0wy.gfnqueue`**.

![Zrzut ekranu aplikacji GFN Queue Overlay](telefon-screen.png)

## Autorstwo

Aplikacja została napisana w całości przez **Mistral 5 Nano**.

## Funkcje

- ogólne regiony: Europa, Ameryka i Azja oraz osobny wybór krajów;
- automatyczne wykrywanie kraju użytkownika z alternatywą na podstawie regionu telefonu;
- dla regionów ogólnych wybór najszybszego serwera według ETA;
- przy zbliżonej kolejce preferowanie serwera bliżej Polski;
- nazwy lokalizacji zamiast identyfikatorów serwerów, w tym rozróżnienie France 1 i France 2;
- odległość geograficzna od Warszawy;
- nakładka wyłącznie w GeForce NOW;
- automatyczne chowanie podczas kolejki, ładowania i streamu gry;
- działanie usługi w tle i automatyczne włączanie nakładki po konfiguracji;
- odświeżanie danych co **90 sekund (1,5 minuty)** oraz natychmiastowe pobranie po pokazaniu nakładki;
- ręczne ukrywanie i pokazywanie nakładki;
- język polski i angielski z automatycznym wykrywaniem oraz ręcznym wyborem.

## Wymagania

- Android 8.0 lub nowszy (minSdk 26);
- Android 15 i targetSdk 35 dla najnowszych zabezpieczeń;
- połączenie z internetem do pobierania danych z PrintedWaste.

## Kompilacja

```bash
cd ~/GFNQueueOverlay
bash build.sh
```

Wynik kompilacji:

```text
~/GFNQueueOverlay/GFNQueueOverlay-debug.apk
```

Skrypt `build.sh` korzysta z narzędzi zapisanych w `~/.cache/pauza`:

- JDK 17,
- Gradle 8.9,
- Android SDK 35.

Projekt można również otworzyć w Android Studio i skompilować przez Gradle.

## Instalacja przez Android Debug Bridge

Przykład dla telefonu o numerze `ZT322QT8PF`:

```bash
cd ~/GFNQueueOverlay
adb -s ZT322QT8PF install -r GFNQueueOverlay-debug.apk
```

Jeśli podłączony jest tylko jeden telefon, parametr `-s` można pominąć.

**Ważne:** `pl.xadix0wy.gfnqueue` jest nową nazwą pakietu. Instalacja nie jest aktualizacją starszej aplikacji o pakiecie `pl.prywatna.gfnqueue`.

## Pierwsza konfiguracja

1. Zainstaluj i otwórz aplikację **GFN Queue**.
2. Przyciskiem **Zezwól na nakładkę** otwórz systemowy ekran **Wyświetlanie nad innymi aplikacjami** i przyznaj zgodę.
3. Włącz usługę **GFN Queue** w **Ustawieniach dostępności**.
4. Aplikacja automatycznie wykrywa kraj. Można go zmienić ręcznie na liście rozwijanej regionu; ręczny wybór wyłącza automatyczne nadpisywanie.
5. Opcjonalnie wybierz język i otwórz **GeForce NOW**.

Po nadaniu obu uprawnień nakładka włącza się automatycznie. Jeśli wcześniej została ręcznie ukryta, użyj przycisku **Pokaż nakładkę**.

## Korzystanie

- Nakładka pojawia się tylko wtedy, gdy GeForce NOW jest na pierwszym planie.
- Znika po opuszczeniu GFN, podczas kolejki, ładowania i streamu gry.
- Dane są odświeżane co 90 sekund. Zdarzenia w GFN nie powodują częstszego pobierania.
- Przycisk **Ukryj** wyłącza nakładkę ręcznie i zapobiega jej automatycznemu ponownemu włączeniu.
- Przycisk **Pokaż nakładkę** ponownie ją włącza.

### Język

Opcja **System** używa języka polskiego, gdy język telefonu to `pl`. W pozostałych przypadkach stosowany jest angielski. Można również ręcznie wybrać **Polski** lub **Angielski**. Zmiana dotyczy głównego ekranu i nakładki.

## Dane i wybór serwera

Dane pochodzą z publicznego adresu API:

```text
https://api.printedwaste.com/gfn/queue/
```

Aplikacja ignoruje wpisy starsze niż 30 minut. Regiony ogólne wybierają serwer z najkrótszym ETA, a następnie uwzględniają kolejkę i odległość. Opcje krajowe wybierają najmniejszą kolejkę, a przy małej różnicy preferują krótszą odległość od Polski.

## Debugowanie

```bash
adb -s ZT322QT8PF logcat -c
adb -s ZT322QT8PF logcat | grep -E 'GFNQueue|gfnqueue|AndroidRuntime'
```

Tag dziennika usługi nakładki to `GFNQueueDebug`.

## Prywatność i uprawnienia

- `INTERNET` — pobieranie danych o kolejkach.
- `SYSTEM_ALERT_WINDOW` — wyświetlanie nakładki nad innymi aplikacjami.
- Usługa dostępności — wykrywanie aplikacji na pierwszym planie oraz etykiet stanu GFN.
- Wykrywanie kraju korzysta z `https://ipwho.is/`. Jeśli usługa nie odpowie, wykorzystywany jest region telefonu.

Aplikacja analizuje etykiety, opisy i identyfikatory widoków. **Nie odczytuje treści gry** i nie ingeruje w rozgrywkę.

GeForce NOW i jego logo należą do NVIDIA. Aplikacja nie jest produktem ani usługą NVIDIA.

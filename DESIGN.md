# Design

## Direction

Kompaktowa, ciemna nakładka do grania wieczorem: czytelna informacja o kolejce, jeden akcent koloru statusu i jeden widoczny przycisk ukrycia. Bez dekoracyjnych efektów i ozdobnych ikon.

## Tokens

- Tło: `#101418`; powierzchnia: `#1B232B`.
- Tekst podstawowy: `#F4F7F8`; tekst pomocniczy: `#B8C4CC`.
- Akcent: `#76E4A6`; ostrzeżenie: `#FFD166`; błąd: `#FF8A80`.
- Odstępy: 8 dp; zaokrąglenia: 8–16 dp; minimalny cel dotyku: 48 dp.
- Typografia: systemowa sans, rozmiary w sp.

## Układ (2.0)

- Nakładka 228 dp: numer w kolejce, separator, ETA i serwer, przycisk ×; pod spodem odległość i godzina.
- Ekran główny: status, karta kolejki, region, język, jeden przełącznik. Przyciski uprawnień widoczne tylko, gdy czegoś brakuje.

## States

Ładowanie, dane, brak świeżych danych, błąd sieci i ukryta nakładka są osobno obsługiwane.

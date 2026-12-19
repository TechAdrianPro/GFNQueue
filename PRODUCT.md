# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Stack

Natywny Android, Kotlin + Android Views; wybór implementacyjny dla tego zadania, zgodny z lokalnym łańcuchem budowania.

## Users

Gracze GeForce NOW na Androidzie, którzy chcą szybko sprawdzić kolejkę bez wychodzenia z aplikacji.

## Product Purpose

Wyświetlać małą, kontrolną nakładkę z pozycją w kolejce i szacowanym czasem oczekiwania oraz pozwalać ją ukryć.

## Capabilities and Constraints

- Dane pochodzą z publicznego API PrintedWaste i dotyczą kolejki oraz ETA, nie obciążenia GPU/CPU.
- Nakładka wymaga zgody na wyświetlanie nad innymi aplikacjami i usługi dostępności do wykrywania pakietu na pierwszym planie.
- Automatyczne chowanie dotyczy opuszczenia GeForce NOW, ekranu kolejki, ładowania i aktywności streamu gry `RemoteVideo`.

## Product Principles

- Pokazuj tylko użyteczne, świeże dane.
- Daj użytkownikowi prostą kontrolę nad widocznością nakładki.
- Analizuj tylko etykiety stanu i identyfikatory streamu; nie odczytuj treści gry ani nie ingeruj w rozgrywkę.

## Accessibility & Inclusion

Duże obszary dotyku, etykiety przycisków i czytelny kontrast na ciemnym tle.

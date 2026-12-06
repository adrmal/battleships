# Zasady pisania kodu

- Nie dodawaj komentarzy do kodu (ani `//`, ani `/* */`, ani KDoc `/** */`).
- Funkcje w Kotlinie piszemy z ciałem w `{ }` i jawnym `return`, gdy zwracają wartość. Nie używamy formy `fun f() = ...`. Dotyczy kodu produkcyjnego i testów. Wyjątkiem jest plik kontraktu `api/Bot.kt`, którego nie zmieniamy.

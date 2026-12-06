Agent: Claude Code

LLM: Claude Opus 5.5

Wersja nr 2 - spróbowałem "pobawić się" z agentem jeszcze raz. Tym razem sam stworzyłem szkielet aplikacji ([tutaj](https://github.com/adrmal/battleships/tree/f52f5e5d2a185f0e906a50b8e4b45927fc96eb1c/src/main/kotlin/jd/mg/ships/tournament) można podejrzeć jak ten szkielet wyglądał), żeby agent nie operował na pustym projekcie (tak jak poprzednim razem), lecz miał jakieś dobrze zaprojektowane zręby architektury, a następnie zamiast prosić go o napisanie "całego kodu" za jednym zamachem (tak jak poprzednim razem), prosiłem o stopniowe implementowanie kolejnych elementów, żeby móc je na bieżąco poprawiać i mieć do przeglądania mniejszą ilość kodu:
```
W pliku zadanie-dla-agenta.md znajduje się instrukcja. Zgodnie z tą instrukcją, zaimplementuj klasy BoardService i InMemoryBoardRepository
```
(plik `zadanie-dla-agenta.md` to kopia pliku `zadanie-rekrutacyjne.md`, z której wyciąłem fragmenty niepotrzebne agentowi (m. in. sekcje "Kontekst", "Jak oddać zadanie", "FAQ" oraz wszelkie informacje o plikach `README.md` i `AI_USAGE.md`), aby nie zaciemniać obrazu tego, co ma zrobić agent)
```
napisz testy jednostkowe do klas BoardService i InMemoryBoardRepository
```
```
napisz testy jednostkowe do klasy GameLogger. Niech sprawdzają logowanie do kolekcji w pamięci a nie do prawdziwego pliku. Na razie nie implementuj klasy GameLogger
```
```
teraz zaimplementuj klasę GameLogger
```
```
zaimplementuj interfejs Bot zgodnie z założeniami
```
```
napisz testy jednostkowe do klas FleetPlanner i ShotPlanner
```
```
zaimplementuj pozostałą logikę gry
```

W międzyczasie prosiłem agenta o różne mniejsze poprawki, np.:
```
usuń metodę allShipsSunk z BoardService i dodaj ją jako pole w klasie Board
```
```
usuń komentarze z klasy BoardService i nie dodawaj ich w przyszłości
```
```
niech klasa InvalidMoveException ma dwie podklasy InvalidPlacementException i InvalidShotException
```
```
wydziel klasę BotCaller do osobnego pliku
```

A także poleciłem mu stworzyć plik z instrukcjami, z których potem będzie korzystał (w wyniku czego powstał plik `CLAUDE.md`):
```
przenieś to co masz zapisane w pamięci do instrukcji
```
Agent: Claude Code

LLM: Claude Opus 5.5

Na początek stworzyłem ręcznie pusty projekt gradle'owy i umieściłem w nim kopię pliku `zadanie-rekrutacyjne.md`, z której wyciąłem fragmenty niepotrzebne agentowi (m. in. sekcje "Kontekst", "Jak oddać zadanie", "FAQ" oraz wszelkie informacje o plikach `README.md` i `AI_USAGE.md`), aby nie zaciemniać obrazu tego, co ma zrobić agent (ma napisać kod, stworzenie plików .md i wypchnięcie zmian do repozytorium to moje zadanie).

Potem przekazałem agentowi plik z instrukcją i poprosiłem o jej wykonanie:
```
W pliku zadanie-dla-agenta.md znajduje się instrukcja. Wykonaj ją. Nie modyfikuj istniejących plików.
```

Po przejrzeniu kodu i sprawdzeniu jak działa aplikacja zlecałem agentowi kolejne, na ogół dość małe poprawki (dużo małych iteracji), które mogłem łatwo i szybko przeanalizować oraz mieć pewność, że agent zrobi je zgodnie z moim zamysłem, np.:
```
w klasie GameEngine jest użyty operator ===. To zła praktyka, zrefaktoryzuj to
```
```
wszystko co jest w while (!board.isFleetComplete) wydziel do osobnej metody nazwanej placeShip
```
```
wydziel klasę Contestant do osobnego pliku i zmodyfikuj klasę GameResult, żeby wyglądała tak:
data class GameResult(val winner: Contestant, val reason: GameEndReason)
```

Zlecałem także usunięcie kodu powstałego w pierwszej iteracji, który uznałem za niepotrzebny (realizował coś, czego nie było w założeniach), np.:
```
usuń logowanie na konsolę z klasy Main (metoda printSummary)
```
```
usuń metodę onWarning w interfejsie GameListener i klasę ConsoleWarnings
```

Zadawałem też pytania, aby lepiej zrozumieć kod, np.:
```
czy "executor.submit(Callable(move))" i "executor.submit(move)" działa tak samo?
```
```
co oznacza kod "isDaemon = true"?
```

A także prosiłem agenta o dopisywanie testów jednostkowych, np.:
```
napisz testy jednostkowe do klasy GameLogger (z użyciem Writera, który loguje do pamięci zamiast do prawdziwego pliku)
```

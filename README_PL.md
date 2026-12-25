# RayTraceAntiXray 1.18.3

RayTraceAntiXray współpracuje z mechanizmem Anti-Xray w Paper. Paper maskuje zakopane rudy, a plugin dodatkowo śledzi widoczność wybranych bloków odsłoniętych od strony jaskini.

## Wymagania

- Serwer Minecraft Java Edition z **Paper**. Wydanie sprawdzono na 26.1.1, 26.1.2, 26.2, 26.3, 26.4 i 26.4.1 z Javą 25.
- **PacketEvents 2.15.1**, wariant **Spigot/Bukkit**. Pobierz plik `packetevents-spigot-2.15.1.jar` ze [strony wydania PacketEvents](https://modrinth.com/plugin/packetevents/version/qayhOCO2).
- Dostęp do katalogu i konsoli serwera Paper. W sieci z Velocity instalację wykonaj na backendzie obsługującym świat.

## Instalacja i aktualizacja

1. Zatrzymaj serwer Paper i rozpakuj pobrany ZIP na komputerze.
2. Skopiuj `RayTraceAntiXray-1.18.3.jar` oraz JAR PacketEvents do katalogu `plugins/`. Przy aktualizacji przenieś poprzedni JAR danej wtyczki poza `plugins/`, aby serwer ładował jedną wersję każdej wtyczki. Zachowaj katalog `plugins/RayTraceAntiXray/` z dotychczasową konfiguracją.
3. W `config/paper-world-defaults.yml` odszukaj istniejącą sekcję `anticheat.anti-xray`. Ustaw poniższe wartości wewnątrz niej. Zachowaj pozostałe klucze pliku i dotychczasową listę `hidden-blocks`.

   ```yaml
   anticheat:
     anti-xray:
       enabled: true
       engine-mode: 1
   ```

4. Sprawdź `max-block-height` w tej samej sekcji. Dla ochrony zwykłego świata aż do Y=319 ustaw `max-block-height: 320`. Konfiguracja konkretnego wymiaru w `paper-world.yml` może nadpisywać ustawienia wspólne.
5. Uruchom serwer. Przy pierwszej instalacji plugin utworzy `plugins/RayTraceAntiXray/config.yml`.
6. W konsoli wpisz `version RayTraceAntiXray`, a następnie `raytraceantixray reminder`. Pierwsza komenda powinna pokazać wersję **1.18.3**, a druga zgłasza niezgodne ustawienia Paper dla światów z włączonym ray tracingiem.

## Ponowne ukrywanie rud

Aby ruda ponownie znikała po zasłonięciu linii wzroku, w istniejącej sekcji `world-settings.default.anti-xray` pliku `plugins/RayTraceAntiXray/config.yml` ustaw `rehide-blocks: true`. Domyślna wartość pluginu to `false`.

`max-ray-trace-block-count-per-chunk` ogranicza liczbę odsłoniętych bloków śledzonych w jednym chunku. Domyślna wartość to **100**. Na mapach z gęstymi złożami można ustawić **512**. Wyższy limit oznacza więcej kandydatów do sprawdzenia podczas ruchu graczy. Pusta lista `ray-trace-blocks: []` korzysta z listy `hidden-blocks` z Paper.

Po zmianie plików wykonaj pełny restart i połącz się ponownie, żeby klient pobrał chunki z nowymi ustawieniami. Działanie najlepiej sprawdzić zwykłym kontem z pozycji za ścianą, a następnie po wyjściu zza osłony.

## Diagnostyka

- **Plugin się nie uruchamia.** Sprawdź w logu pierwszą przyczynę błędu, wariant PacketEvents i wersję Paper.
- **Ruda jest widoczna za ścianą.** Sprawdź świat, wysokość, listę chronionych bloków i ustawienia danego wymiaru. Jeśli Paper ma `use-permission: true`, sprawdź też uprawnienie `paper.antixray.bypass` konta testowego.
- **Pomiar czasu.** W konsoli wpisz `raytraceantixray timings on`, a po zakończeniu pomiaru `raytraceantixray timings off`. Wyniki dotyczą czasu cyklu śledzenia.

[Konfiguracja Anti-Xray w Paper](https://docs.papermc.io/paper/anti-xray/) · [Kod źródłowy wydania](https://github.com/pantherpaykey/RayTraceAntiXray)

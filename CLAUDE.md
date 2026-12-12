# GTNH Easy Mode (easynh)

Addon do GregTech: New Horizons 2.9.0 (MC 1.7.10, Forge), zmieniający zasady gry na łatwiejsze. Repo: github.com/xKrisSx/easynh.

## Ustalenia

- **Projekt publiczny**: kod, komentarze, logi, config i teksty w grze po angielsku (tłumaczenia w `assets/gtnheasymode/lang/`, także `pl_PL`), staranne formatowanie, javadoc do nietrywialnej logiki, README PL + EN.
- Commity małe, per funkcja.
- Nowe klucze configu: domyślne wartości w `Config.java`, bez plików w `workspace/files-to-change/`.
- **Testy tylko lokalnie** (nie idą do gita).
- Bez AAAPI i Cloud Framework (to mod Forge, nie plugin).
- Mod musi działać też na serwerze dedykowanym: kod tylko-kliencki w osobnych klasach/proxy.

## Build

- Gradle wymaga JDK 25: `export JAVA_HOME=/c/Users/kkrys/.jdks/corretto-25`, potem `./gradlew spotlessApply build`.
- Spotless sprawdza formatowanie w `build`, więc po edycji odpal `spotlessApply`.
- `runServer` w dev nie wstaje z TinkersGregworks jako `devOnlyNonPublishable`. Na czas testu zmień go na `compileOnly` w `dependencies.gradle`, potem przywróć.

## Struktura

- Pakiety według funkcji: `crops/`, `tinkers/`, `quests/`, `machines/`, mixiny w `mixins/late/`.
- `machines/`: multibloki GT. ID MetaTileEntity są globalne dla wszystkich addonów GT; używamy zakresu 18500+ (wolny w GT5U). Zmiana ID psuje maszyny postawione w świecie.
- Notatki robocze i plany w `workspace/` (opis w `workspace/README.md`).

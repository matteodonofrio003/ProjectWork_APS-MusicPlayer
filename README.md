# Music Playlist Manager

Project Work Software Architecture Design per la gestione di tracce e playlist musicali con **simulazione del playback in tempo reale**, sviluppato seguendo il pattern **MVC** con JavaFX.

## Autori
- Matteo D'Onofrio
- Benedetta Lucia Dello Russo
- Luigi Cocco
- Andrea Di Lieto

## Tecnologie
- Java 17, Maven
- JavaFX 21 con FXML (GUI)
- JUnit 5 e Mockito (test)
- SLF4J + Logback (logging)

## Architettura

L'applicazione adotta il pattern architetturale **MVC (Model-View-Controller)**, con le dipendenze tra i layer mediate da interfacce astratte per garantire alta coesione e basso accoppiamento:

- **Model** — incapsula lo stato e la logica di dominio (entità, regole di business) e notifica i cambiamenti agli observer; è del tutto ignaro di View e Controller.
- **View** — si occupa esclusivamente del rendering e della raccolta dell'input, senza mantenere stato applicativo (Passive View); si aggiorna passivamente tramite il pattern Observer.
- **Controller** — fa da mediatore: traduce gli eventi della View in invocazioni sul Model e ne coordina l'aggiornamento.

![Diagramma dei package e dell'architettura del sistema](docs/diagrams/architetturaNuovaConPackageSprint2.png)

Per la trattazione completa (motivazioni, attributi di qualità e dettaglio dei design pattern) si veda il [Documento di Architettura](docs/Documento%20Architetturale.pdf).

## Struttura del Progetto
```
src/
├── main/java/com/musicmanager/
│   ├── MusicPlaylistManager.java          # Entry point JavaFX (Application)
│   ├── command/                           # Command, CommandManager, AddTrackCommand, RemoveTrackCommand,
│   │                                      # AddPlaylistCommand, RemovePlaylistCommand, DeletePlaylistCommand,
│   │                                      # GeneratePlaylistCommand (Undo/Redo — US-16/US-17)
│   ├── controller/                        # Bootstrapper, MainViewController, HomeViewController,
│   │                                      # TrackCatalogViewController, PlaylistViewController,
│   │                                      # PlaybackController, UserConfirmation
│   ├── model/                             # ICatalogModel, CatalogModelAdapter, PlaylistManager,
│   │   │                                  # CatalogObserver, StatisticsService, StatisticsObserver
│   │   ├── entities/                      # Track, TrackBase, RealTrack, ProxyTrack, Catalog, Playlist,
│   │   │                                  # TrackCollection, PlaylistIterator, SequentialPlaylistIterator, VisualTag
│   │   ├── filter_strategies/             # TrackFilterStrategy, GenreFilterStrategy, YearFilterStrategy,
│   │   │                                  # TagFilterStrategy (generazione playlist — US-19/US-21)
│   │   └── playback/                      # PlaybackEngine, PlaybackListener, PlaybackMode
│   │       ├── state/                     # PlaybackContext, PlaybackState, PlayingState, PausedState
│   │       ├── strategy/                  # PlaybackStrategy, SequentialStrategy, ShuffleStrategy,
│   │       │                              # LoopStrategy, LoopMode
│   │       └── iterator/                  # StrategyPlaylistIterator
│   ├── view/                              # PlaybackView, PlaybackControlsView,
│   │   │                                  # *.fxml (MainView, HomeView, TrackCatalogView, PlaylistView, AddTrackView)
│   │   ├── observers/                     # MainFrame, PlaybackObserver
│   │   └── util/                          # HoverEffect, TagButtonStyler
│   └── shared/                            # Constants, TimeFormatter
└── test/java/com/musicmanager/
    ├── command/                           # CommandManagerTest, AddTrackCommandTest, RemoveTrackCommandTest,
    │                                      # AddPlaylistCommandTest, RemovePlaylistCommandTest,
    │                                      # DeletePlaylistCommandTest, GeneratePlaylistCommandTest
    ├── controller/                        # PlaybackControllerTest, PlaybackControllerLoopTest
    ├── model/                             # CatalogModelAdapterTest, PlaylistManagerTest,
    │   │                                  # StatisticsServiceTest, GeneratePlaylistTest
    │   ├── entities/                      # CatalogTest, PlaylistTest, PlaylistIteratorTest,
    │   │                                  # ProxyTrackTest, TrackBaseTest
    │   ├── filter_strategies/             # TrackFilterStrategyTest, TagFilterStrategyTest
    │   └── playback/                      # PlaybackEngineTest, PlaybackEngineObserverTest
    │       ├── state/                     # PlaybackStateTest, PlaybackContextConcurrencyTest
    │       └── strategy/                  # SequentialStrategyTest, ShuffleStrategyTest, LoopStrategyTest,
    │                                      # PlaybackEngineStrategyTest
    └── shared/                            # ConstantsTest
```

## Design Patterns Utilizzati
- **MVC** — separazione rigorosa tra Model, View e Controller
- **Observer** — sincronizzazione Model → View in tempo reale (`CatalogObserver` per il catalogo, `PlaybackObserver` per l'avanzamento della riproduzione, `PlaybackListener` per la modalità attiva)
- **Adapter** — `CatalogModelAdapter` adatta il Model alla View; `StrategyPlaylistIterator` adatta una `PlaybackStrategy` all'interfaccia `PlaylistIterator`
- **Proxy** — `ProxyTrack` per il lazy loading delle tracce
- **Composite** — `TrackCollection` tratta in modo uniforme tracce singole e contenitori (`Playlist`, `Catalog`)
- **State** — `PlaybackContext` con `PlayingState`/`PausedState` per la gestione dello stato di riproduzione senza if-else
- **Strategy** — `PlaybackStrategy` per le modalità di riproduzione (`SequentialStrategy`, `ShuffleStrategy`, `LoopStrategy`)
- **Iterator** — `PlaylistIterator`/`SequentialPlaylistIterator` e `StrategyPlaylistIterator` per scorrere la coda in base alla strategia attiva
- **Command** — `Command`, `CommandManager` (stack Undo/Redo thread-safe) e i comandi concreti (`AddTrackCommand`, `RemoveTrackCommand`, `AddPlaylistCommand`, `RemovePlaylistCommand`, `DeletePlaylistCommand`, `GeneratePlaylistCommand`) per l'annullamento/ripristino delle operazioni su tracce e playlist (US-16/US-17)
- **Strategy (filtraggio)** — `TrackFilterStrategy` con `GenreFilterStrategy`, `YearFilterStrategy` e `TagFilterStrategy` per la generazione automatica di playlist tematiche (US-19/US-21), distinta dalle strategie di riproduzione in `model.playback.strategy`

## User Stories

| US     | Descrizione                                              | Sprint | Stato      |
|--------|---------------------------------------------------------|--------|------------|
| US-01  | Inserimento traccia nel catalogo                        | 1      | Completata |
| US-02  | Visualizzazione catalogo (vista tabellare)              | 1      | Completata |
| US-03  | Modifica attributi traccia                              | 1      | Completata |
| US-04  | Rimozione traccia con dialogo di conferma               | 1      | Completata |
| US-05  | Creazione playlist                                      | 1      | Completata |
| US-06  | Aggiunta traccia a playlist                             | 1      | Completata |
| US-07  | Rimozione traccia da playlist                           | 1      | Completata |
| US-05b | Eliminazione definitiva di una playlist                 | 2      | Completata |
| US-08  | Riproduzione dell'intera playlist (real-time)           | 2      | Completata |
| US-09  | Riproduzione di singole tracce (real-time)              | 2      | Completata |
| US-10  | Pausa della riproduzione dell'intera playlist           | 2      | Completata |
| US-11  | Pausa della riproduzione di singole tracce              | 2      | Completata |
| US-12  | Skip (salto) della traccia in riproduzione              | 2      | Completata |
| US-13  | Modalità di riproduzione Sequenziale                    | 2      | Completata |
| US-14  | Modalità di riproduzione Shuffle                        | 2      | Completata |
| US-15  | Modalità di riproduzione Loop (singola traccia / coda)  | 2      | Completata |
| US-16  | Undo/Redo di aggiunta/rimozione traccia (libreria o playlist) | 3 | Completata |
| US-17  | Undo/Redo di aggiunta/rimozione playlist                | 3      | Completata |
| US-18  | Home page: tracce e playlist più riprodotte (top-N)     | 3      | Completata |
| US-19  | Generazione automatica di playlist per genere o anno    | 3      | Completata |
| US-20  | Visual tag (Preferito, Esplicito, Nuova uscita) sulle tracce | 3 | Completata |
| US-21  | Generazione automatica di playlist basata sui tag       | 3      | Completata |
| US-22  | Riordino delle tracce della playlist a riproduzione ferma | 3    | Completata |
| US-23  | Riordino delle tracce della playlist durante la riproduzione | 3 | Completata |

> Tutte le User Story pianificate (US-01…US-23) risultano completate.

## Sprint 2 — Completato

**Obiettivo:** implementare il motore di riproduzione multimediale (avvio, pausa e skip con aggiornamento real-time della GUI), integrare le modalità di ascolto dinamiche (Sequenziale, Shuffle, Loop) e completare la gestione delle playlist con l'eliminazione definitiva, mantenendo la coerenza architetturale MVC e una copertura di test esaustiva.

- **Motore di riproduzione (US-08/US-09):** il `PlaybackEngine` e il `PlaybackContext` simulano la riproduzione su un thread *daemon* dedicato (non bloccante per la GUI), con avanzamento automatico alla traccia successiva.
- **Aggiornamento real-time (Observer):** il Model notifica gli `PlaybackObserver`/`PlaybackListener` registrati a ogni avanzamento e a ogni cambio di modalità; la View si aggiorna passivamente senza conservare stato locale (single source of truth nel Model).
- **Pausa con pattern State (US-10/US-11):** `PlayingState` e `PausedState` gestiscono play/pausa conservando la posizione corrente, senza variabili di stato booleane nel Controller.
- **Skip con Iterator (US-12):** l'avanzamento è delegato a un `PlaylistIterator`, indipendente dalla struttura dati interna della playlist.
- **Modalità dinamiche con Strategy (US-13/US-14/US-15):** la selezione della traccia successiva è delegata alla `PlaybackStrategy` iniettata; il bridge `StrategyPlaylistIterator` consente il cambio di modalità a caldo senza interrompere la traccia in corso.
- **Eliminazione playlist (US-05b):** incapsulata nel `DeletePlaylistCommand`, con snapshot delle tracce per il futuro supporto Undo/Redo.
- **UX Loop:** il loop sulla singola traccia è un'azione contestuale (bottone 🔂) nelle tabelle di Catalogo e Playlist, mentre il pulsante globale Loop è un toggle a due stati (Off ↔ Loop intera coda).
- **Documentazione:** commenti Javadoc allineati a uno standard uniforme su tutto il layer `model.playback` (State, Strategy, Iterator, Observer) e sul layer View-Controller.

## Sprint 3 — Completato

**Obiettivo:** implementare l'annullamento e ripristino delle operazioni (Undo/Redo) su tracce e playlist tramite il pattern Command, arricchire l'applicazione con funzionalità statistiche (tracce e playlist più ascoltate), introdurre la generazione automatica di playlist tematiche basate su metadati e tag e consentire il riordino della coda di ascolto, mantenendo una rigorosa separazione MVC e una copertura di test esaustiva.

- **Undo/Redo (US-16/US-17) — pattern Command:** il `CommandManager` gestisce due stack thread-safe (undo/redo); le operazioni costruttive e distruttive sono incapsulate in comandi concreti (`AddTrackCommand`, `RemoveTrackCommand`, `AddPlaylistCommand`, `RemovePlaylistCommand`, `GeneratePlaylistCommand`). `RemovePlaylistCommand` riusa per delega `DeletePlaylistCommand` (US-05b) evitando duplicazioni (DRY). L'azione è disponibile da pulsanti sidebar e scorciatoie **Ctrl+Z** / **Ctrl+Y** / **Ctrl+Shift+Z**.
- **Statistiche di ascolto (US-18) — Observer:** il `playCount` di tracce e playlist è incrementato dal thread di riproduzione al superamento del 50% della durata; lo `StatisticsService` estrae la top-N (soglia statistica dinamica μ+σ con fallback) e notifica la Home, che si aggiorna in tempo reale senza conservare stato locale.
- **Generazione automatica di playlist (US-19/US-21) — Strategy di filtraggio:** il criterio di selezione è incapsulato in una `TrackFilterStrategy` (`GenreFilterStrategy`, `YearFilterStrategy`, `TagFilterStrategy`), così che il Model resti aperto all'estensione (Open/Closed); la generazione è incapsulata in un `GeneratePlaylistCommand` ed è quindi annullabile.
- **Visual tag (US-20):** l'enum `VisualTag` (`FAVORITE`, `EXPLICIT`, `NEW_RELEASE`) è gestito tramite `EnumSet` in `TrackBase`; i pulsanti-toggle nelle tabelle di Catalogo e Playlist aggiornano i tag passando dal Controller al Model, che notifica entrambe le view (istanze di traccia condivise).
- **Playlist dinamiche:** una playlist generata da un tag resta sincronizzata con esso — il Model aggiunge o rimuove automaticamente la traccia dalla playlist quando il tag viene assegnato o tolto.
- **Riordino della coda (US-22/US-23):** le tracce di una playlist si riordinano via drag & drop sia a riproduzione ferma sia durante l'ascolto; in quest'ultimo caso il `PlaybackContext` riallinea "a caldo" la coda strutturale (`reorderQueue`) rispettando il nuovo ordine, senza interrompere né riavviare la traccia in corso.

## Esecuzione dell'applicazione

Avvio tramite il plugin JavaFX:
```bash
mvn javafx:run
```

Oppure tramite il fat JAR (comprensivo di tutte le dipendenze):
```bash
mvn package
java -jar target/music-playlist-manager-1.0.0-SNAPSHOT-jar-with-dependencies.jar
```

## Test

Esecuzione dell'intera suite di Unit Test (JUnit 5 + Mockito):
```bash
mvn test
```

## Documentazione Javadoc

Generazione della documentazione Javadoc dell'API:
```bash
mvn javadoc:javadoc
```
L'output HTML viene prodotto in `target/reports/apidocs/`; aprire `target/reports/apidocs/index.html` nel browser.

## Documentazione di progetto
- [Documento di Architettura](docs/Documento%20Architetturale.pdf)
- [Product Backlog](docs/Music%20Playlist%20Manager%20-%20Product%20Backlog.pdf)
- [Sprint 1](docs/Sprint%201/) — Backlog, Review, Retrospective
- [Sprint 2](docs/Sprint%202/) — Backlog, Review, Retrospective
- [Sprint 3](docs/Sprint%203/) — Backlog, Review, Retrospective
- [Diagrammi](docs/diagrams/)

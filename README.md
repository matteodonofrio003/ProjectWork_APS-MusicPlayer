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

## Struttura del Progetto
```
src/
├── main/java/com/musicmanager/
│   ├── MusicPlaylistManager.java          # Entry point JavaFX (Application)
│   ├── command/                           # Command, DeletePlaylistCommand (predisposti per Undo/Redo)
│   ├── controller/                        # Bootstrapper, MainViewController, TrackCatalogViewController,
│   │                                      # PlaylistViewController, PlaybackController, UserConfirmation
│   ├── model/                             # ICatalogModel, CatalogModelAdapter, PlaylistManager, CatalogObserver
│   │   ├── entities/                      # Track, TrackBase, RealTrack, ProxyTrack, Catalog, Playlist,
│   │   │                                  # TrackCollection, PlaylistIterator, SequentialPlaylistIterator
│   │   └── playback/                      # PlaybackEngine, PlaybackListener, PlaybackMode
│   │       ├── state/                     # PlaybackContext, PlaybackState, PlayingState, PausedState
│   │       ├── strategy/                  # PlaybackStrategy, SequentialStrategy, ShuffleStrategy,
│   │       │                              # LoopStrategy, LoopMode
│   │       └── iterator/                  # StrategyPlaylistIterator
│   ├── view/                              # PlaybackView, PlaybackControlsView,
│   │   │                                  # *.fxml (MainView, HomeView, TrackCatalogView, PlaylistView, AddTrackView)
│   │   ├── observers/                     # MainFrame, PlaybackObserver
│   │   └── util/                          # HoverEffect
│   └── shared/                            # Constants, TimeFormatter
└── test/java/com/musicmanager/
    ├── command/                           # DeletePlaylistCommandTest
    ├── controller/                        # PlaybackControllerTest, PlaybackControllerLoopTest
    ├── model/                             # CatalogModelAdapterTest, PlaylistManagerTest
    │   ├── entities/                      # CatalogTest, PlaylistTest, PlaylistIteratorTest, ProxyTrackTest
    │   └── playback/                      # PlaybackEngineTest, PlaybackEngineObserverTest
    │       ├── state/                     # PlaybackStateTest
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
- **Command** — `Command`/`DeletePlaylistCommand` per incapsulare le operazioni distruttive (predisposti per l'Undo/Redo di US-17)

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

> Le User Stories US-16…US-23 (Undo/Redo, visual tag, playlist automatiche, riordino della coda) restano nel Product Backlog e saranno pianificate negli sprint successivi.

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

## Avvio

```bash
mvn javafx:run
```

Oppure con il fat JAR:
```bash
mvn package
java -jar target/music-playlist-manager-1.0.0-SNAPSHOT-jar-with-dependencies.jar
```

## Test

```bash
mvn test
```

## Documentazione
- [Documento di Architettura](docs/diagrams/Docuemnto%20di%20Architettura2.pdf)
- [Product Backlog](docs/Music%20Playlist%20Manager%20-%20Product%20Backlog.pdf)
- [Sprint 1](docs/Sprint%201/) — Backlog, Review, Retrospective
- [Sprint 2 — Sprint Backlog](docs/Sprint%202/Sprint%20Backlog.pdf)
- [Diagrammi](docs/diagrams/)

# Music Playlist Manager

Project Work Software Architecture Design per la gestione di playlist musicali, sviluppato seguendo il pattern **MVC** con JavaFX.

## Autori
- Matteo D'Onofrio
- Benedetta Lucia Dello Russo
- Luigi Cocco
- Andrea Di Lieto

## Tecnologie
- Java 17, Maven
- JavaFX 21 con FXML (GUI)
- SLF4J + Logback (logging)
- JUnit 5 + Mockito (test)

## Struttura del Progetto
```
src/
├── main/java/com/musicmanager/
│   ├── MusicPlaylistManager.java       # Entry point
│   ├── controller/                     # MainViewController, PlaylistViewController,
│   │                                   # TrackCatalogViewController, Bootstrapper, UserConfirmation
│   ├── model/                          # ICatalogModel, CatalogModelAdapter, PlaylistManager,
│   │                                   # CatalogObserver
│   │   └── entities/                   # Track, TrackBase, RealTrack, ProxyTrack,
│   │                                   # Catalog, Playlist, TrackCollection
│   ├── view/
│   │   ├── fxml/                       # MainView, HomeView, TrackCatalogView,
│   │   │                               # PlaylistView, AddTrackView
│   │   └── observers/                  # MainFrame, PlaybackObserver
│   └── shared/                         # Constants
└── test/java/com/musicmanager/
    ├── model/                          # CatalogModelAdapterTest, PlaylistManagerTest
    └── model/entities/                 # CatalogTest, PlaylistTest, ConstantsTest
```

## Design Patterns Utilizzati
- **MVC** — separazione tra Model, View e Controller
- **Observer** — sincronizzazione Model → View (`CatalogObserver`)
- **Adapter** — `CatalogModelAdapter` adatta il modello alla view
- **Proxy** — `ProxyTrack` per lazy loading delle tracce

## User Stories

| US    | Descrizione                              | Sprint | Stato      |
|-------|------------------------------------------|--------|------------|
| US-01 | Inserimento traccia nel catalogo         | 1      | Completata |
| US-02 | Visualizzazione catalogo (vista tabellare)| 1     | Completata |
| US-03 | Modifica attributi traccia               | 1      | Completata |
| US-04 | Rimozione traccia con dialogo di conferma| 1      | Completata |
| US-05 | Creazione playlist                       | 1      | Completata |
| US-06 | Aggiunta traccia a playlist              | 1      | Completata |
| US-07 | Rimozione traccia da playlist            | 1      | Completata |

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
- [Documento di Architettura](docs/Documento%20di%20Architettura%20-%20Music%20Playlist%20Manager.pdf)
- [Product Backlog](docs/Music%20Playlist%20Manager%20-%20Product%20Backlog.pdf)
- [Sprint Backlog](docs/Sprint%20Backlog.pdf)
- [Diagrammi](docs/diagrams/)

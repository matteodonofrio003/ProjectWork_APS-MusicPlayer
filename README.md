# Music Playlist Manager

## Descrizione
Progetto di architettura software per la gestione di playlist musicali. Il sistema permette la creazione, modifica e organizzazione di playlist con interfaccia grafica Swing, sviluppato seguendo il pattern MVC.

## Autori
- Matteo D'Onofrio
- Benedetta Lucia Dello Russo
- Luigi Cocco
- Andrea Di Lieto

## Tecnologie
- Java 17, Maven
- Swing (GUI)
- JUnit 5 (test unitari)

## Struttura del Progetto
```
ProjectWork_SAD-MusicPlaylistManager/
├── src/
│   ├── main/java/com/musicmanager/
│   │   ├── controller/        # CatalogController, Bootstrapper
│   │   ├── model/             # ICatalogModel, CatalogModelAdapter, CatalogObserver
│   │   │   └── entities/      # Track, RealTrack, ProxyTrack, Catalog
│   │   ├── view/              # MainFrame, TrackCatalogView, TrackTableModel
│   │   └── shared/            # Constants
│   └── test/java/com/musicmanager/
│       ├── controller/        # CatalogControllerTest
│       ├── model/             # CatalogTest, CatalogModelAdapterTest
│       └── shared/            # ConstantsTest
├── docs/
│   ├── diagrams/
│   ├── Documento di Architettura - Music Playlist Manager.pdf
│   ├── Music Playlist Manager - Product Backlog.pdf
│   └── Sprint Backlog.pdf
└── pom.xml
```

## Sprint 1 — Stato
Implementazione della gestione base del catalogo musicale (US-01 ÷ US-04):

| US | Descrizione | Stato |
|----|-------------|-------|
| US-01 | Inserimento traccia nel catalogo | Completata |
| US-02 | Visualizzazione catalogo (vista tabellare) | Completata |
| US-03 | Modifica attributi traccia | Completata |
| US-04 | Rimozione traccia con dialogo di conferma | Completata |
| US-05 | Creazione playlist | In attesa |
| US-06 | Aggiunta traccia a playlist | In attesa |
| US-07 | Rimozione traccia da playlist | In attesa |

## Documentazione
- **Architettura**: [Documento di Architettura](docs/Documento%20di%20Architettura%20-%20Music%20Playlist%20Manager.pdf)
- **Product Backlog**: [Product Backlog](docs/Music%20Playlist%20Manager%20-%20Product%20Backlog.pdf)
- **Sprint Backlog**: [Sprint Backlog](docs/Sprint%20Backlog.pdf)
- **Diagrammi**: Vedi cartella `docs/diagrams/`

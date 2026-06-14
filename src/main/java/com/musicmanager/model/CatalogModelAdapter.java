package com.musicmanager.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.musicmanager.model.entities.Catalog;
import com.musicmanager.model.entities.Playlist;
import com.musicmanager.model.entities.ProxyTrack;
import com.musicmanager.model.entities.Track;
import com.musicmanager.model.entities.VisualTag;
import com.musicmanager.model.filter_strategies.TagFilterStrategy;
import com.musicmanager.model.filter_strategies.TrackFilterStrategy;
import com.musicmanager.model.playback.PlaybackEngine;
import com.musicmanager.model.playback.strategy.SequentialStrategy;
import com.musicmanager.model.playback.state.PlaybackContext;

/**
 * Adapter che conforma il {@link Catalog} del dominio al contratto
 * {@link ICatalogModel} atteso dal Controller e dalla View, fungendo da facade
 * centrale del Model.
 *
 * <p>Oltre all'adattamento del catalogo, questa classe:</p>
 * <ul>
 *   <li>è il <b>Subject</b> dell'Observer pattern verso le View, notificate via
 *       {@link CatalogObserver#onCatalogUpdated(List)} a ogni mutazione dello
 *       stato del catalogo;</li>
 *   <li>centralizza la gestione delle playlist delegando al {@link PlaylistManager}
 *       condiviso (creazione, eliminazione, aggiunta/rimozione tracce,
 *       generazione automatica per filtro);</li>
 *   <li>coordina le <b>playlist dinamiche</b> basate su tag: quando un
 *       {@link VisualTag} viene assegnato o rimosso da una traccia, ne aggiorna
 *       automaticamente l'appartenenza alle playlist il cui criterio coincide
 *       (vedi {@link #generatePlaylist(String, TrackFilterStrategy)} e i metodi
 *       {@code syncDynamicPlaylistsOnTag*});</li>
 *   <li>espone i servizi condivisi di riproduzione ({@link PlaybackContext},
 *       {@link PlaybackEngine}) e di statistiche ({@link StatisticsService}).</li>
 * </ul>
 */
public class CatalogModelAdapter implements ICatalogModel {

    private static final Logger logger = LoggerFactory.getLogger(CatalogModelAdapter.class);

    private final Catalog catalog;
    private final CopyOnWriteArrayList<CatalogObserver> observers = new CopyOnWriteArrayList<>();
    private final PlaylistManager playlistManager;
    private final PlaybackContext playbackContext = new PlaybackContext();
    private final PlaybackEngine playbackEngine;
    private final StatisticsService statisticsService;

    /**
     * Costruisce l'adapter attorno al catalogo di dominio e al
     * {@link PlaylistManager} centralizzato (condiviso col Bootstrapper), e
     * inizializza il motore di riproduzione e il servizio di statistiche.
     *
     * @param catalog         il catalogo di dominio da adattare
     * @param playlistManager il gestore delle playlist condiviso
     * @throws NullPointerException se {@code catalog} o {@code playlistManager} è null
     */
    public CatalogModelAdapter(Catalog catalog, PlaylistManager playlistManager) {
        this.catalog = Objects.requireNonNull(catalog, "catalog must not be null");
        this.playlistManager = Objects.requireNonNull(playlistManager, "playlistManager must not be null");
        this.playbackEngine = new PlaybackEngine(new SequentialStrategy());
        this.statisticsService = new StatisticsService(this);
    }

    /**
     * Restituisce il contesto di riproduzione.
     *
     * @return il contesto di riproduzione corrente
     */
    public PlaybackContext getPlaybackContext() {
        return playbackContext;
    }

    /**
     * Restituisce il servizio di statistiche.
     *
     * @return il servizio di statistiche
     */
    public StatisticsService getStatisticsService() {
        return statisticsService;
    }

    /**
     * Restituisce il motore di riproduzione (Context dello Strategy pattern e
     * Subject dell'Observer per i cambi di modalità).
     *
     * @return il motore di riproduzione condiviso
     */
    public PlaybackEngine getPlaybackEngine() {
        return playbackEngine;
    }

    @Override
    public List<Track> getAllTracks() {
        return Collections.unmodifiableList(new ArrayList<>(catalog.getTracks()));
    }

    /**
     * Crea una nuova traccia dai metadati forniti, la inserisce nel catalogo e
     * notifica gli observer.
     *
     * @param title    il titolo della traccia
     * @param author   l'autore della traccia
     * @param duration la durata in secondi
     * @param genre    il genere musicale
     * @param year     l'anno di pubblicazione
     * @throws IllegalArgumentException se i metadati non sono validi o la traccia
     *                                  è già presente nel catalogo
     */
    public void addTrack(String title, String author, int duration, String genre, int year) {
        catalog.addTrack(title, author, duration, genre, year);
        logger.debug("Traccia aggiunta al catalogo: \"{}\" — {}", title, author);
        notifyObservers();
    }

    /**
     * Crea una traccia validata <b>senza</b> inserirla nel catalogo.
     *
     * <p>Permette al Controller di ottenere un'istanza di {@link Track} (la cui
     * validazione rigorosa degli attributi avviene già in costruzione) da
     * incapsulare in un {@code AddTrackCommand}, senza dipendere dalle classi
     * concrete delle entità. L'inserimento effettivo avviene poi tramite
     * {@link #addTrackToCatalog(Track)} all'esecuzione del comando (US-16).</p>
     *
     * @return la traccia creata, non ancora presente nel catalogo
     * @throws IllegalArgumentException se uno o più attributi non sono validi
     */
    public Track createTrack(String title, String author, int duration, String genre, int year) {
        return new ProxyTrack(title, author, duration, genre, year, null);
    }

    /**
     * Reinserisce nel catalogo un'istanza di traccia già esistente e notifica
     * gli observer.
     *
     * <p>Operazione speculare a {@link #removeTrack(Track)}, usata per il
     * ripristino (Undo, US-16) di una traccia rimossa dalla libreria.</p>
     *
     * @param track la traccia da reinserire
     * @throws NullPointerException     se {@code track} è null
     * @throws IllegalArgumentException se la traccia è già presente nel catalogo
     */
    public void addTrackToCatalog(Track track) {
        Objects.requireNonNull(track, "track must not be null");
        catalog.addTrack(track);
        logger.debug("Traccia reinserita nel catalogo: \"{}\" — {}", track.getTitle(), track.getAuthor());
        notifyObservers();
    }

    @Override
    public void removeTrack(Track track) {
        if (catalog.removeTrack(track)) {
            logger.debug("Traccia rimossa dal catalogo: \"{}\"", track.getTitle());
            
            // Rimuovi la traccia da tutte le playlist
            for (Playlist playlist : playlistManager.getAllPlaylists()) {
                playlist.removeTrack(track);
            }

            // Se la traccia rimossa è quella in riproduzione, resetta il playback
            resetPlaybackIfCurrent(track);

            notifyObservers();
        }
    }

    @Override
    public void updateTrack(Track oldTrack, String newTitle, String newAuthor, int newDuration, String newGenre, int newYear) {
        catalog.updateTrack(oldTrack, newTitle, newAuthor, newDuration, newGenre, newYear);
        logger.debug("Traccia aggiornata: \"{}\" — {}", newTitle, newAuthor);
        
        Track currentTrack = playbackContext.getCurrentTrack();
        if (currentTrack != null && currentTrack == oldTrack) {
            playbackContext.notifyObservers();
        }

        notifyObservers();
    }

    /**
     * {@inheritDoc}
     *
     * <p><b>Nota d'implementazione:</b> se l'assegnazione modifica lo stato, oltre
     * a notificare gli observer questo adapter propaga il tag alle <b>playlist
     * dinamiche</b>: la traccia viene aggiunta a tutte e sole quelle il cui
     * criterio coincide con {@code tag} (vedi {@link #syncDynamicPlaylistsOnTagAdded}).</p>
     */
    @Override
    public boolean addTagToTrack(Track track, VisualTag tag) {
        Objects.requireNonNull(track, "track must not be null");
        // La validazione di 'tag' (null) è delegata all'entità di dominio (Track.addTag).
        boolean changed = track.addTag(tag);
        if (changed) {
            logger.debug("Tag {} aggiunto alla traccia: \"{}\"", tag, track.getTitle());
            syncDynamicPlaylistsOnTagAdded(track, tag);
            notifyObservers();
        }
        return changed;
    }

    /**
     * {@inheritDoc}
     *
     * <p><b>Nota d'implementazione:</b> se la rimozione modifica lo stato, oltre a
     * notificare gli observer questo adapter aggiorna le <b>playlist dinamiche</b>:
     * la traccia viene tolta da tutte e sole quelle il cui criterio coincide con
     * {@code tag} (vedi {@link #syncDynamicPlaylistsOnTagRemoved}), mantenendole
     * coerenti col tag che le definisce.</p>
     */
    @Override
    public boolean removeTagFromTrack(Track track, VisualTag tag) {
        Objects.requireNonNull(track, "track must not be null");
        // La validazione di 'tag' (null) è delegata all'entità di dominio (Track.removeTag).
        boolean changed = track.removeTag(tag);
        if (changed) {
            logger.debug("Tag {} rimosso dalla traccia: \"{}\"", tag, track.getTitle());
            syncDynamicPlaylistsOnTagRemoved(track, tag);
            notifyObservers();
        }
        return changed;
    }

    @Override
    public void addObserver(CatalogObserver observer) {
        Objects.requireNonNull(observer, "observer must not be null");
        if (observers.addIfAbsent(observer)) {
            logger.debug("Observer registrato: {}", observer.getClass().getSimpleName());
        }
    }

    @Override
    public void removeObserver(CatalogObserver observer) {
        Objects.requireNonNull(observer, "observer must not be null");
        if (observers.remove(observer)) {
            logger.debug("Observer de-registrato: {}", observer.getClass().getSimpleName());
        }
    }

    private void notifyObservers() {
        List<Track> snapshot = getAllTracks();
        for (CatalogObserver observer : observers) {
            observer.onCatalogUpdated(snapshot);
        }
    }

    /**
     * Se la traccia indicata è quella attualmente in riproduzione (identità per
     * titolo + autore), resetta il contesto di riproduzione. Centralizza il
     * controllo condiviso tra la rimozione dal catalogo e quella da una playlist.
     *
     * @param track la traccia appena rimossa
     */
    private void resetPlaybackIfCurrent(Track track) {
        if (Track.sameIdentity(playbackContext.getCurrentTrack(), track)) {
            playbackContext.reset();
        }
    }

    // =========================================================================
    // Gestione Playlist (Sincronizzata con lo stesso PlaylistManager)
    // =========================================================================

    /**
     * Crea una nuova playlist vuota delegando al {@link PlaylistManager}.
     *
     * @param name il nome della nuova playlist
     * @throws IllegalArgumentException se il nome è nullo, vuoto o già in uso
     *                                  (case-insensitive)
     */
    public void createPlaylist(String name) {
        playlistManager.createPlaylist(name);
        logger.info("Playlist creata nel manager: {}", name);
    }

    /**
     * Restituisce i nomi di tutte le playlist esistenti.
     *
     * @return lista non modificabile dei nomi delle playlist; mai {@code null}
     */
    public List<String> getAllPlaylistNames() {
        List<String> names = new ArrayList<>();
        for (Playlist p : playlistManager.getAllPlaylists()) {
            names.add(p.getName());
        }
        return Collections.unmodifiableList(names);
    }

    /**
     * Restituisce le tracce contenute nella playlist indicata.
     *
     * @param playlistName il nome della playlist
     * @return copia non modificabile delle tracce della playlist; lista vuota se
     *         la playlist non esiste (mai {@code null})
     */
    public List<Track> getTracksFromPlaylist(String playlistName) {
        Playlist playlist = playlistManager.findPlaylistByName(playlistName);
        if (playlist != null) {
            return Collections.unmodifiableList(new ArrayList<>(playlist.getTracks()));
        }
        return Collections.emptyList();
    }

    /**
     * Aggiunge un insieme di tracce a una playlist, saltando i duplicati e i
     * valori {@code null}.
     *
     * @param playlistName il nome della playlist bersaglio
     * @param tracksToAdd  le tracce da aggiungere
     * @return la lista degli elementi <b>ignorati</b> — tracce già presenti nella
     *         playlist ed eventuali {@code null} — nell'ordine in cui sono stati
     *         incontrati; vuota se sono state aggiunte tutte
     * @throws IllegalArgumentException se la playlist non esiste
     */
    public List<Track> addTracksToPlaylist(String playlistName, List<Track> tracksToAdd) {
        Playlist playlist = playlistManager.findPlaylistByName(playlistName);
        if (playlist == null) {
            throw new IllegalArgumentException("Playlist non trovata: " + playlistName);
        }

        List<Track> ignored = new ArrayList<>();
        List<Track> currentTracks = playlist.getTracks();

        for (Track track : tracksToAdd) {
            if (track == null) {
                ignored.add(null);
                continue;
            }

            if (currentTracks.contains(track)) {
                ignored.add(track);
                continue;
            }

            playlist.addTrack(track);
        }
        return ignored;
    }

    /**
     * Cerca una playlist per nome (case-insensitive).
     *
     * @param playlistName il nome della playlist
     * @return la playlist se esiste, {@code null} altrimenti
     */
    public Playlist getPlaylistByName(String playlistName) {
        return playlistManager.findPlaylistByName(playlistName);
    }

    /**
     * Elimina definitivamente una playlist dalla collezione.
     *
     * @param playlistName il nome della playlist da eliminare
     * @throws IllegalArgumentException se {@code playlistName} è null
     * @throws IllegalArgumentException se la playlist non esiste
     */
    public void deletePlaylist(String playlistName) {
        if (playlistName == null) {
            throw new IllegalArgumentException("Il nome della playlist non può essere null");
        }

        Playlist playlist = playlistManager.findPlaylistByName(playlistName);
        if (playlist == null) {
            throw new IllegalArgumentException("Playlist non trovata: " + playlistName);
        }

        playlistManager.removePlaylist(playlist);
        logger.info("Playlist eliminata dalla collezione: {}", playlistName);
    }

    /**
     * Rimuove una traccia da una playlist.
     *
     * @param playlistName il nome della playlist
     * @param track        la traccia da rimuovere
     * @return true se la traccia era presente ed è stata rimossa, false altrimenti
     * @throws IllegalArgumentException se playlistName è null o la playlist non esiste
     */
    public boolean removeTrackFromPlaylist(String playlistName, Track track) {
        if (playlistName == null) {
            throw new IllegalArgumentException("Il nome della playlist non può essere null");
        }
        if (track == null) {
            return false;
        }

        Playlist playlist = playlistManager.findPlaylistByName(playlistName);
        if (playlist == null) {
            throw new IllegalArgumentException("Playlist non trovata: " + playlistName);
        }

        boolean removed = playlist.removeTrack(track);
        if (removed) {
            logger.debug("Traccia \"{}\" rimossa dalla playlist \"{}\"", track.getTitle(), playlistName);

            // Se la traccia rimossa è quella in riproduzione, resetta il playback
            resetPlaybackIfCurrent(track);
        }
        return removed;
    }

    /**
     * Riordina la traccia spostandola da fromIndex a toIndex nella playlist.
     *
     * @param playlistName il nome della playlist
     * @param fromIndex    l'indice di origine
     * @param toIndex      l'indice di destinazione
     */
    public void reorderTrackInPlaylist(String playlistName, int fromIndex, int toIndex) {
        if (playlistName == null) {
            throw new IllegalArgumentException("Il nome della playlist non può essere null");
        }
        Playlist playlist = playlistManager.findPlaylistByName(playlistName);
        if (playlist == null) {
            throw new IllegalArgumentException("Playlist non trovata: " + playlistName);
        }
        playlist.reorderTrack(fromIndex, toIndex);
        
        // Se questa è la playlist in esecuzione, riordiniamo anche la coda strutturale
        if (playbackContext.getCurrentPlaylist() != null && playbackContext.getCurrentPlaylist().getName().equals(playlistName)) {
            playbackContext.reorderQueue(fromIndex, toIndex);
        }
        
        logger.debug("Riordinamento completato nella playlist: {}", playlistName);
    }

    // =========================================================================
    // Generazione Automatica Playlist (Strategy Pattern — Filtraggio)
    // =========================================================================

    /**
     * Genera automaticamente una playlist filtrando i brani del catalogo
     * secondo la strategia di selezione fornita.
     *
     * <p>Applica il pattern <em>Strategy</em>: il criterio di filtraggio
     * (genere, anno, ecc.) è incapsulato nell'oggetto {@code strategy},
     * rendendo il metodo indipendente dal criterio concreto e aperto
     * all'estensione (principio Open/Closed).</p>
     *
     * <p>Se la strategia è una {@link TagFilterStrategy}, la playlist risultante
     * viene marcata come <b>dinamica</b> sul relativo tag (vedi
     * {@link Playlist#setTagCriterion(VisualTag)}): da quel momento la sua
     * appartenenza resta sincronizzata col tag tramite
     * {@link #addTagToTrack(Track, VisualTag)} /
     * {@link #removeTagFromTrack(Track, VisualTag)}. Gli altri criteri (genere,
     * anno) producono invece playlist statiche.</p>
     *
     * @param playlistName il nome della nuova playlist
     * @param strategy     la strategia di filtraggio da applicare
     * @return la playlist creata e popolata con i brani filtrati (dinamica se il
     *         criterio è basato su tag)
     * @throws IllegalArgumentException se il nome è duplicato, o se
     *         nessun brano del catalogo soddisfa il filtro
     */
    public Playlist generatePlaylist(String playlistName, TrackFilterStrategy strategy) {
        Objects.requireNonNull(strategy, "La strategia di filtraggio non può essere null");

        List<Track> filtered = strategy.filter(getAllTracks());

        if (filtered.isEmpty()) {
            throw new IllegalArgumentException(
                "Nessun brano nel catalogo corrisponde al criterio di filtraggio selezionato."
            );
        }

        // Crea la playlist tramite il PlaylistManager (unicità del nome già garantita)
        Playlist playlist = playlistManager.createPlaylist(playlistName);

        // Popola la playlist con i brani filtrati (condivisione delle istanze)
        for (Track track : filtered) {
            playlist.addTrack(track);
        }

        // Se il criterio è un tag, la playlist diventa "dinamica": resterà
        // sincronizzata col tag man mano che questo viene assegnato o rimosso
        // dalle tracce (vedi syncDynamicPlaylistsOnTag*). Gli altri criteri
        // (genere, anno) producono invece playlist statiche.
        if (strategy instanceof TagFilterStrategy) {
            playlist.setTagCriterion(((TagFilterStrategy) strategy).getTargetTag());
            logger.info("Playlist \"{}\" marcata come dinamica sul tag {}",
                    playlistName, playlist.getTagCriterion());
        }

        logger.info("Playlist \"{}\" generata automaticamente con {} brani", playlistName, filtered.size());
        return playlist;
    }

    // =========================================================================
    // Sincronizzazione Playlist Dinamiche (appartenenza guidata dai tag)
    // =========================================================================

    /**
     * Propaga l'assegnazione di un tag alle playlist dinamiche: la traccia viene
     * aggiunta a tutte e sole le playlist il cui criterio coincide con
     * {@code tag}. L'inserimento è idempotente, poiché {@link Playlist#addTrack(Track)}
     * ignora i duplicati.
     *
     * @param track la traccia appena marcata col tag
     * @param tag   il tag assegnato (mai {@code null} quando invocato)
     */
    private void syncDynamicPlaylistsOnTagAdded(Track track, VisualTag tag) {
        for (Playlist playlist : playlistManager.getAllPlaylists()) {
            if (tag.equals(playlist.getTagCriterion())) {
                playlist.addTrack(track);
                logger.debug("Traccia \"{}\" aggiunta dinamicamente alla playlist \"{}\"",
                        track.getTitle(), playlist.getName());
            }
        }
    }

    /**
     * Propaga la rimozione di un tag alle playlist dinamiche: la traccia viene
     * tolta da tutte e sole le playlist il cui criterio coincide con {@code tag},
     * mantenendole coerenti col tag che le definisce.
     *
     * @param track la traccia a cui è stato tolto il tag
     * @param tag   il tag rimosso (mai {@code null} quando invocato)
     */
    private void syncDynamicPlaylistsOnTagRemoved(Track track, VisualTag tag) {
        for (Playlist playlist : playlistManager.getAllPlaylists()) {
            if (tag.equals(playlist.getTagCriterion()) && playlist.removeTrack(track)) {
                logger.debug("Traccia \"{}\" rimossa dinamicamente dalla playlist \"{}\"",
                        track.getTitle(), playlist.getName());
            }
        }
    }
}
package com.musicmanager.model.playback.state;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.musicmanager.model.entities.PlaylistIterator;
import com.musicmanager.model.entities.SequentialPlaylistIterator;
import com.musicmanager.model.entities.Track;
import com.musicmanager.model.playback.iterator.StrategyPlaylistIterator;
import com.musicmanager.model.playback.strategy.PlaybackStrategy;
import com.musicmanager.view.observers.PlaybackObserver;

/**
 * Contesto del pattern State per la gestione della riproduzione.
 */
public class PlaybackContext {

    private static final Logger logger = LoggerFactory.getLogger(PlaybackContext.class);

    private PlaybackState currentState;
    private final List<Track> tracks;

    /**
     * Iteratore di avanzamento corrente. {@code volatile} perché può essere
     * sostituito dal thread della UI (al cambio di modalità) mentre il thread di
     * riproduzione lo legge al termine di una traccia.
     */
    private volatile PlaylistIterator currentIterator;

    /**
     * Strategia (modalità) che decide il brano successivo: Sequenziale, Shuffle
     * o Loop. Quando è {@code null} l'avanzamento usa l'iteratore sequenziale di
     * default; quando è impostata, l'iteratore corrente è uno
     * {@link StrategyPlaylistIterator} che la incapsula.
     */
    private volatile PlaybackStrategy currentStrategy;

    private Track currentTrack;

    /** Secondo corrente della riproduzione (preservato alla pausa). */
    private volatile int currentSecond;

    /** Flag che controlla il ciclo del thread di riproduzione. */
    private volatile boolean playing;

    /** Thread daemon dedicato alla riproduzione. */
    private Thread playbackThread;

    /** Lista thread-safe degli observer registrati (pattern Observer). */
    private final CopyOnWriteArrayList<PlaybackObserver> observers = new CopyOnWriteArrayList<>();

    /**
     * Costruisce un nuovo contesto di riproduzione nello stato iniziale
     * {@link PausedState}, senza tracce caricate.
     */
    public PlaybackContext() {
        this.currentState = new PausedState();
        this.tracks = new ArrayList<>();
        this.currentIterator = null;
        this.currentTrack = null;
        this.currentSecond = 0;
        this.playing = false;
    }

    //Registra un observer che verrà notificato ad ogni avanzamento della riproduzione.
    public void addObserver(PlaybackObserver observer) {
        Objects.requireNonNull(observer, "L'observer non può essere null");
        if (observers.addIfAbsent(observer)) {
            logger.debug("PlaybackObserver registrato: {}", observer.getClass().getSimpleName());
        }
    }

    public void removeObserver(PlaybackObserver observer) {
        Objects.requireNonNull(observer, "L'observer non può essere null");
        if (observers.remove(observer)) {
            logger.debug("PlaybackObserver rimosso: {}", observer.getClass().getSimpleName());
        }
    }

    //notifica gli observer ad ogni avanzamento del secondo durante la riproduzione.
    public void notifyObservers() {
        Track track = getCurrentTrack();
        int second = currentSecond;
        for (PlaybackObserver observer : observers) {
            observer.update(track, second);
        }
    }
    // Gestione dello stato (pattern State)
    /**
     * Imposta il nuovo stato di riproduzione.
     *
     * <p>Metodo invocato dagli stati concreti per effettuare la transizione.</p>
     *
     * @param state il nuovo stato; non deve essere {@code null}
     * @throws NullPointerException se {@code state} è {@code null}
     */
    public void setState(PlaybackState state) {
        Objects.requireNonNull(state, "Lo stato non può essere null");
        logger.debug("Transizione di stato: {} → {}", this.currentState, state);
        this.currentState = state;
    }

    /**
     * Restituisce lo stato di riproduzione corrente.
     *
     * @return lo stato corrente, mai {@code null}
     */
    public PlaybackState getState() {
        return currentState;
    }

    /**
     * Avvia o riprende la riproduzione della traccia corrente.
     * L'operazione è delegata allo stato corrente.
     *
     * @throws IllegalStateException se la traccia è già in riproduzione
     *                               o se nessuna traccia è stata caricata
     */
    public void play() {
        currentState.play(this);
    }

    /**
     * Mette in pausa la riproduzione della traccia corrente.
     * L'operazione è delegata allo stato corrente.
     *
     * @throws IllegalStateException se la traccia è già in pausa
     */
    public void pause() {
        currentState.pause(this);
    }

    // Thread di riproduzione
    /**
     * Avvia il thread di riproduzione non bloccante.
     *
     * <p>Il thread è un daemon che incrementa {@link #currentSecond} ogni
     * secondo. Quando il contatore raggiunge la durata della traccia, il
     * thread si arresta automaticamente, il secondo viene reimpostato a 0
     * e lo stato transiziona a {@link PausedState}.</p>
     *
     * <p>Se un thread precedente è ancora attivo, viene prima fermato.</p>
     */
    public void startPlayback() {
        stopPlayback();
        playing = true;

        notifyObservers();

        playbackThread = new Thread(() -> {
            logger.debug("Thread di riproduzione avviato per: \"{}\" dal secondo {}",
                    getCurrentTrack().getTitle(), currentSecond);

            while (playing && !Thread.currentThread().isInterrupted()) {
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }

                if (!playing) {
                    break;
                }

                Track track = getCurrentTrack();
                if (track != null && currentSecond < track.getDuration()) {
                    currentSecond++;
                    logger.debug("\"{}\" — {}/{} secondi",
                            track.getTitle(), currentSecond, track.getDuration());
                    notifyObservers();

                    // Traccia terminata: arresta il thread e torna in pausa
                    if (currentSecond >= track.getDuration()) {
                        logger.info("Riproduzione completata: \"{}\"", track.getTitle());
                        
                        if (currentIterator != null && currentIterator.hasNext()) {
                            currentTrack = currentIterator.next();
                            currentSecond = 0;
                            logger.info("Passaggio automatico alla traccia successiva: \"{}\"", currentTrack.getTitle());
                            notifyObservers();
                        } else {
                            playing = false;
                            currentSecond = 0;
                            currentState = new PausedState();
                            notifyObservers();
                        }
                    }
                } else {
                    break;
                }
            }

            logger.debug("Thread di riproduzione terminato.");
        }, "PlaybackThread");

        playbackThread.setDaemon(true);
        playbackThread.start();
    }

    /**
     * Ferma il thread di riproduzione preservando il secondo corrente.
     *
     * <p>Il valore di {@link #currentSecond} non viene reimpostato:
     * una successiva chiamata a {@code play()} riprenderà dal punto
     * in cui la riproduzione è stata interrotta.</p>
     */
    public void stopPlayback() {
        playing = false;
        if (playbackThread != null && playbackThread.isAlive()) {
            playbackThread.interrupt();
            try {
                playbackThread.join(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            playbackThread = null;
        }
    }

    /**
     * Restituisce il secondo corrente della riproduzione.
     *
     * @return il secondo corrente (0-based)
     */
    public int getCurrentSecond() {
        return currentSecond;
    }

    /**
     * Resetta lo stato del player, interrompendo la riproduzione e
     * svuotando la lista delle tracce. Notifica gli observer.
     */
    public void reset() {
        stopPlayback();
        this.tracks.clear();
        this.currentIterator = null;
        this.currentTrack = null;
        this.currentSecond = 0;
        this.currentState = new PausedState();
        notifyObservers();
    }

    // Gestione delle tracce
    /**
     * Carica una singola traccia nel contesto di riproduzione.
     *
     * <p>Ferma qualsiasi riproduzione in corso, reimposta il secondo
     * corrente a 0, sostituisce la lista interna con la traccia specificata
     * e reimposta lo stato a {@link PausedState}.</p>
     *
     * @param track la traccia da caricare; non deve essere {@code null}
     * @throws NullPointerException se {@code track} è {@code null}
     */
    public void loadTrack(Track track) {
        Objects.requireNonNull(track, "La traccia non può essere null");
        stopPlayback();
        this.tracks.clear();
        this.tracks.add(track);
        this.currentIterator = new SequentialPlaylistIterator(this.tracks);
        this.currentTrack = this.currentIterator.hasNext() ? this.currentIterator.next() : null;
        installStrategyIterator(); // Reinstalla l'iteratore strategico se una modalità è attiva
        this.currentSecond = 0;
        this.currentState = new PausedState();
        logger.info("Traccia caricata: \"{}\" — {}", track.getTitle(), track.getAuthor());
    }

    /**
     * Carica un contesto di tracce e imposta l'iteratore sulla traccia specificata.
     *
     * @param contextTracks la lista di tracce (playlist o catalogo intero)
     * @param startTrack la traccia da cui partire
     */
    public void loadContext(List<Track> contextTracks, Track startTrack) {
        Objects.requireNonNull(contextTracks, "Il contesto non può essere null");
        Objects.requireNonNull(startTrack, "La traccia di partenza non può essere null");
        if (contextTracks.isEmpty()) {
            throw new IllegalArgumentException("Il contesto non può essere vuoto.");
        }
        stopPlayback();
        this.tracks.clear();
        this.tracks.addAll(contextTracks);
        this.currentIterator = new SequentialPlaylistIterator(this.tracks);

        Track found = null;
        while (this.currentIterator.hasNext()) {
            Track t = this.currentIterator.next();
            if (t.getTitle().equals(startTrack.getTitle()) && t.getAuthor().equals(startTrack.getAuthor())) {
                found = t;
                break;
            }
        }

        if (found == null) {
            throw new IllegalArgumentException(
                "La traccia di partenza \"" + startTrack.getTitle() + " - " + startTrack.getAuthor()
                + "\" non è presente nel contesto fornito."
            );
        }

        this.currentTrack = found;
        installStrategyIterator(); // Reinstalla l'iteratore strategico se una modalità è attiva

        this.currentSecond = 0;
        this.currentState = new PausedState();
        logger.info("Contesto caricato con {} tracce, partenza da: \"{}\"", contextTracks.size(), startTrack.getTitle());
    }

    /**
     * Carica una playlist (lista di tracce) nel contesto di riproduzione.
     *
     * <p>Ferma qualsiasi riproduzione in corso, reimposta il secondo
     * corrente a 0, sostituisce la lista interna con una copia della lista
     * specificata e reimposta lo stato a {@link PausedState}.</p>
     *
     * @param playlist la lista di tracce da caricare; non deve essere {@code null} né vuota
     * @throws NullPointerException     se {@code playlist} è {@code null}
     * @throws IllegalArgumentException se {@code playlist} è vuota
     */
    public void loadPlaylist(List<Track> playlist) {
        Objects.requireNonNull(playlist, "La playlist non può essere null");
        if (playlist.isEmpty()) {
            throw new IllegalArgumentException("La playlist non può essere vuota.");
        }
        stopPlayback();
        this.tracks.clear();
        this.tracks.addAll(playlist);
        this.currentIterator = new SequentialPlaylistIterator(this.tracks);
        this.currentTrack = this.currentIterator.hasNext() ? this.currentIterator.next() : null;
        installStrategyIterator(); // Reinstalla l'iteratore strategico se una modalità è attiva
        this.currentSecond = 0;
        this.currentState = new PausedState();
        logger.info("Playlist caricata con {} tracce", playlist.size());
    }

    /**
     * Imposta un iteratore personalizzato per la riproduzione.
     * @param iterator l'iteratore da utilizzare
     */
    public void setIterator(PlaylistIterator iterator) {
        stopPlayback();
        this.currentIterator = iterator;
        this.currentTrack = (iterator != null && iterator.hasNext()) ? iterator.next() : null;
        this.currentSecond = 0;
        this.currentState = new PausedState();
    }

    /**
     * Applica una <strong>modalità di riproduzione</strong> (Sequenziale,
     * Shuffle, Loop) installando la {@link PlaybackStrategy} che seleziona il
     * brano successivo, <strong>senza interrompere</strong> la traccia in corso.
     *
     * <p>L'iteratore di avanzamento viene ricostruito come
     * {@link StrategyPlaylistIterator} a partire dalla posizione corrente: il
     * brano in riproduzione prosegue invariato (stato e secondo corrente non
     * vengono toccati) e solo gli avanzamenti successivi — skip manuale o fine
     * traccia — seguono la nuova modalità. La modalità resta attiva anche per i
     * caricamenti successivi di tracce o playlist.</p>
     *
     * @param strategy la strategia di modalità da applicare; non {@code null}
     * @throws NullPointerException se {@code strategy} è {@code null}
     */
    public void setPlaybackStrategy(PlaybackStrategy strategy) {
        this.currentStrategy = Objects.requireNonNull(strategy, "La strategia di riproduzione non può essere null");
        // Avvia un ciclo pulito (rilevante per le strategie stateful come Shuffle).
        strategy.reset();
        installStrategyIterator();
        logger.debug("Modalità di riproduzione applicata: {}", strategy.getClass().getSimpleName());
    }

    /**
     * (Ri)costruisce l'iteratore di avanzamento a partire dalla
     * {@link #currentStrategy}, posizionandolo sul brano attualmente
     * selezionato. È un no-op finché nessuna modalità è stata impostata, così da
     * preservare l'avanzamento sequenziale di default.
     */
    private void installStrategyIterator() {
        if (currentStrategy == null) {
            return;
        }
        int startIndex = (currentTrack != null) ? tracks.indexOf(currentTrack) : -1;
        this.currentIterator = new StrategyPlaylistIterator(tracks, currentStrategy, startIndex);
    }

    /**
     * Restituisce la traccia attualmente selezionata nel contesto.
     *
     * @return la traccia corrente, oppure {@code null} se nessuna traccia
     *         è stata caricata
     */
    public Track getCurrentTrack() {
        return currentTrack;
    }

    /**
     * Restituisce la lista non modificabile delle tracce caricate.
     *
     * @return lista immutabile delle tracce nel contesto
     */
    public List<Track> getTracks() {
        return Collections.unmodifiableList(tracks);
    }

    /**
     * Restituisce l'indice della traccia corrente nella lista.
     *
     * @return l'indice (0-based), oppure {@code -1} se nessuna traccia è caricata
     */
    public int getCurrentTrackIndex() {
        if (currentTrack == null) return -1;
        return tracks.indexOf(currentTrack);
    }

    /**
     * Passa alla traccia successiva nella playlist.
     */
    public void skipTrack() {
        boolean wasPlaying = (currentState instanceof PlayingState);
        stopPlayback();
        
        if (currentIterator != null && currentIterator.hasNext()) {
            this.currentTrack = currentIterator.next();
            this.currentSecond = 0;
            if (wasPlaying) {
                this.currentState = new PlayingState();
                startPlayback();
            } else {
                this.currentState = new PausedState();
                notifyObservers();
            }
        } else {
            this.currentTrack = null;
            this.currentSecond = 0;
            this.currentState = new PausedState();
            notifyObservers();
        }
    }
}
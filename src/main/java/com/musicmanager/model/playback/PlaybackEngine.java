package com.musicmanager.model.playback;

import com.musicmanager.model.entities.Track;
import com.musicmanager.model.playback.strategy.PlaybackStrategy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Motore di riproduzione (puramente Model) che riveste il ruolo di
 * <em>Context</em> nel pattern <em>Strategy</em> (GoF).
 *
 * <p>Il motore mantiene la coda di riproduzione e la posizione corrente, ma
 * <strong>non conosce</strong> la logica delle singole modalità di ascolto
 * (Sequenziale, Shuffle, Loop): la selezione della traccia successiva è
 * interamente delegata alla {@link PlaybackStrategy} iniettata. In questo modo
 * il Context resta privo di costrutti condizionali (if-else/switch) legati alla
 * modalità e nuove modalità possono essere introdotte senza modificarlo
 * (principio Open/Closed; High Cohesion e Low Coupling).</p>
 *
 * <p>La strategia può essere fornita tramite il costruttore (constructor
 * injection) oppure sostituita a runtime tramite
 * {@link #setStrategy(PlaybackStrategy)} (setter injection), consentendo il
 * cambio dinamico della modalità durante l'uso dell'applicazione. Il campo è
 * dichiarato {@code volatile} per garantire la corretta visibilità della
 * sostituzione anche quando avviene da un thread diverso da quello che esegue
 * l'avanzamento.</p>
 *
 * <p><strong>Ruolo Observer:</strong> oltre a essere il Context dello Strategy,
 * il motore è anche il <em>Subject</em> del pattern <em>Observer</em> per la
 * modalità di riproduzione. Mantiene la {@link PlaybackMode} attiva come
 * <strong>singola fonte di verità</strong> e, a ogni cambio, notifica i
 * {@link PlaybackListener} registrati tramite
 * {@link #setStrategy(PlaybackStrategy, PlaybackMode)}. Ciò consente alla View
 * di aggiornarsi in tempo reale senza interrogare il Model né conservare flag
 * locali di stato.</p>
 *
 * <p><strong>Vincolo MVC:</strong> questa classe appartiene al package
 * {@code model.playback} e non contiene alcun riferimento a View o
 * Controller.</p>
 *
 * <p><strong>Ambito (Sprint 2, T13.0/T13.1):</strong> questa classe predispone
 * l'infrastruttura Strategy. L'avanzamento automatico su thread dedicato
 * (US-08), la notifica Observer (US-08) e la gestione degli stati Play/Pause
 * (US-10) sono responsabilità distinte che si innesteranno su questa base nei
 * task successivi senza alterarne il ruolo di Context.</p>
 *
 * @see PlaybackStrategy
 */
public class PlaybackEngine {

    /**
     * Valore convenzionale dell'indice corrente quando la riproduzione non è
     * ancora iniziata (nessuna traccia selezionata). Evita l'uso di un
     * "magic number" sparso nel codice e nelle strategie concrete.
     */
    public static final int NO_TRACK_INDEX = -1;

    /** Coda di riproduzione corrente (struttura dati interna del motore). */
    private final List<Track> queue = new ArrayList<>();

    /**
     * Strategia di selezione della traccia successiva.
     * {@code volatile} per supportare in sicurezza il cambio dinamico a runtime.
     */
    private volatile PlaybackStrategy strategy;

    /** Indice della traccia corrente, oppure {@link #NO_TRACK_INDEX}. */
    private int currentIndex = NO_TRACK_INDEX;

    /** Traccia attualmente in riproduzione, oppure {@code null}. */
    private Track currentTrack;

    /**
     * Observer registrati, notificati a ogni cambio di {@link PlaybackMode}.
     * {@link CopyOnWriteArrayList} per consentire iterazione sicura durante la
     * notifica anche in presenza di registrazioni/de-registrazioni concorrenti.
     */
    private final CopyOnWriteArrayList<PlaybackListener> modeListeners = new CopyOnWriteArrayList<>();

    /**
     * Modalità di riproduzione attiva (singola fonte di verità per gli
     * Observer), oppure {@code null} finché non ne viene applicata una.
     * {@code volatile} per la corretta visibilità tra thread.
     */
    private volatile PlaybackMode currentMode;

    /**
     * Crea un motore privo di strategia. La modalità di riproduzione dovrà
     * essere iniettata tramite {@link #setStrategy(PlaybackStrategy)} prima di
     * invocare {@link #playNext()}.
     */
    public PlaybackEngine() {
        // Strategia assente finché non viene iniettata (setter injection).
    }

    /**
     * Crea un motore con la strategia iniziale indicata (constructor injection).
     *
     * @param strategy modalità di riproduzione iniziale; non {@code null}
     * @throws NullPointerException se {@code strategy} è {@code null}
     */
    public PlaybackEngine(PlaybackStrategy strategy) {
        this.strategy = Objects.requireNonNull(strategy, "La PlaybackStrategy non può essere null");
    }

    /**
     * Imposta (o sostituisce a runtime) la strategia di riproduzione.
     *
     * @param strategy nuova modalità di riproduzione; non {@code null}
     * @throws NullPointerException se {@code strategy} è {@code null}
     */
    public void setStrategy(PlaybackStrategy strategy) {
        this.strategy = Objects.requireNonNull(strategy, "La PlaybackStrategy non può essere null");
    }

    /**
     * Applica una modalità di riproduzione: inietta la strategia concreta
     * (riusando il meccanismo di setter injection del Context) e registra la
     * {@link PlaybackMode} corrispondente come stato corrente, notificando poi
     * tutti i {@link PlaybackListener} registrati.
     *
     * <p>È il punto d'ingresso usato dal Controller per ogni selezione di
     * modalità dell'utente: a differenza di {@link #setStrategy(PlaybackStrategy)}
     * (iniezione "grezza", senza semantica di modalità), questo overload rende il
     * motore la <strong>singola fonte di verità</strong> sulla modalità attiva e
     * garantisce il feedback real-time alla View tramite l'Observer pattern. Il
     * motore resta comunque privo di logica condizionale sulla modalità: la
     * {@code mode} è una semplice etichetta di stato, mentre la scelta della
     * traccia successiva continua a essere delegata alla {@code strategy}.</p>
     *
     * @param strategy strategia concreta da iniettare; non {@code null}
     * @param mode     modalità corrispondente da pubblicare; non {@code null}
     * @throws NullPointerException se {@code strategy} o {@code mode} è {@code null}
     */
    public void setStrategy(PlaybackStrategy strategy, PlaybackMode mode) {
        this.strategy = Objects.requireNonNull(strategy, "La PlaybackStrategy non può essere null");
        this.currentMode = Objects.requireNonNull(mode, "La PlaybackMode non può essere null");
        notifyModeChanged(mode);
    }

    /**
     * Registra un Observer interessato ai cambi di modalità. La registrazione è
     * idempotente: lo stesso listener non viene aggiunto due volte.
     *
     * @param listener Observer da registrare; non {@code null}
     * @throws NullPointerException se {@code listener} è {@code null}
     */
    public void addPlaybackListener(PlaybackListener listener) {
        Objects.requireNonNull(listener, "Il PlaybackListener non può essere null");
        modeListeners.addIfAbsent(listener);
    }

    /**
     * De-registra un Observer precedentemente aggiunto. Operazione priva di
     * effetti se il listener non è registrato.
     *
     * @param listener Observer da rimuovere; non {@code null}
     * @throws NullPointerException se {@code listener} è {@code null}
     */
    public void removePlaybackListener(PlaybackListener listener) {
        Objects.requireNonNull(listener, "Il PlaybackListener non può essere null");
        modeListeners.remove(listener);
    }

    /**
     * Restituisce la modalità di riproduzione attiva (singola fonte di verità).
     *
     * @return la {@link PlaybackMode} corrente, oppure {@code null} se non è
     *         ancora stata applicata alcuna modalità
     */
    public PlaybackMode getCurrentMode() {
        return currentMode;
    }

    /**
     * Notifica tutti gli Observer registrati del cambio di modalità.
     *
     * @param mode la nuova modalità attiva
     */
    private void notifyModeChanged(PlaybackMode mode) {
        for (PlaybackListener listener : modeListeners) {
            listener.onPlaybackModeChanged(mode);
        }
    }

    /**
     * Restituisce la strategia attualmente configurata.
     *
     * @return la strategia corrente, oppure {@code null} se non è ancora stata
     *         iniettata
     */
    public PlaybackStrategy getStrategy() {
        return strategy;
    }

    /**
     * Indica se è stata iniettata una strategia.
     *
     * @return {@code true} se una strategia è configurata, {@code false}
     *         altrimenti
     */
    public boolean hasStrategy() {
        return strategy != null;
    }

    /**
     * Carica la coda di riproduzione, ripristinando la posizione iniziale.
     *
     * @param tracks tracce da riprodurre; non {@code null} (può essere vuota).
     *               Viene effettuata una copia difensiva, quindi modifiche
     *               successive alla lista passata non influenzano il motore.
     * @throws NullPointerException se {@code tracks} è {@code null}
     */
    public void loadQueue(List<Track> tracks) {
        Objects.requireNonNull(tracks, "La coda di riproduzione non può essere null");
        queue.clear();
        queue.addAll(tracks);
        currentIndex = NO_TRACK_INDEX;
        currentTrack = null;
    }

    /**
     * Restituisce la coda di riproduzione corrente.
     *
     * @return copia in sola lettura della coda di riproduzione
     */
    public List<Track> getQueue() {
        return Collections.unmodifiableList(new ArrayList<>(queue));
    }

    /**
     * Avanza alla traccia successiva delegando la selezione alla
     * {@link PlaybackStrategy} iniettata e ne avvia la riproduzione.
     *
     * <p>Il motore non decide <em>quale</em> sia la traccia successiva: si
     * limita a interrogare la strategia (passando la coda corrente e la
     * posizione) e ad aggiornare il proprio stato in base al risultato. Se la
     * strategia non individua alcuna traccia (es. fine coda), lo stato corrente
     * resta invariato e viene restituito {@link Optional#empty()}.</p>
     *
     * @return un {@link Optional} con la traccia mandata in riproduzione, oppure
     *         {@link Optional#empty()} se non esiste una traccia successiva
     * @throws IllegalStateException se nessuna strategia è stata iniettata
     */
    public Optional<Track> playNext() {
        final PlaybackStrategy currentStrategy = this.strategy;
        if (currentStrategy == null) {
            throw new IllegalStateException(
                    "Nessuna PlaybackStrategy configurata: impossibile determinare la traccia successiva");
        }

        Optional<Track> nextTrack = currentStrategy.nextTrack(Collections.unmodifiableList(queue), currentIndex);
        nextTrack.ifPresent(this::startPlaying);
        return nextTrack;
    }

    /**
     * Aggiorna lo stato del motore e avvia la riproduzione della traccia
     * selezionata dalla strategia.
     *
     * @param track traccia individuata dalla strategia
     */
    private void startPlaying(Track track) {
        currentTrack = track;
        currentIndex = queue.indexOf(track);
        track.play();
    }

    /**
     * Restituisce la traccia attualmente in riproduzione.
     *
     * @return la traccia corrente, oppure {@code null} se la riproduzione non è
     *         ancora iniziata
     */
    public Track getCurrentTrack() {
        return currentTrack;
    }

    /**
     * Restituisce l'indice della traccia corrente nella coda.
     *
     * @return l'indice corrente, oppure {@link #NO_TRACK_INDEX} se la
     *         riproduzione non è ancora iniziata
     */
    public int getCurrentIndex() {
        return currentIndex;
    }
}

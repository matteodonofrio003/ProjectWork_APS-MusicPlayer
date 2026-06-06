package com.musicmanager.model.playback.strategy;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.musicmanager.model.entities.Track;
import com.musicmanager.model.playback.PlaybackEngine;

/**
 * Strategia concreta di riproduzione in <strong>loop</strong> (ripetizione): a
 * fine coda la riproduzione non termina, ma riprende secondo la {@link LoopMode}
 * configurata.
 *
 * <p>Supporta due comportamenti, selezionabili tramite {@link LoopMode}:</p>
 * <ul>
 *   <li>{@link LoopMode#SINGLE_TRACK} — ripete all'infinito la traccia
 *       attualmente in riproduzione;</li>
 *   <li>{@link LoopMode#ENTIRE_QUEUE} — scorre la coda come la modalità
 *       sequenziale ma, raggiunta l'ultima traccia, riparte in modo
 *       <strong>circolare</strong> dalla prima (wrap-around): a coda non vuota
 *       non restituisce mai {@link Optional#empty()}.</li>
 * </ul>
 *
 * <h2>Aritmetica circolare</h2>
 * <p>L'avanzamento in modalità {@link LoopMode#ENTIRE_QUEUE} è calcolato con
 * l'operatore modulo: {@code (currentIndex + 1) % queue.size()}. Quando
 * {@code currentIndex} è l'ultima posizione ({@code size - 1}), il successore
 * {@code size} viene ricondotto a {@code 0}, ottenendo il ciclo continuo con una
 * sola espressione e <em>senza</em> alcun ramo condizionale dedicato al "fine
 * coda". Il modulo, inoltre, normalizza un eventuale indice fuori intervallo
 * (es. coda accorciata dopo l'ultima chiamata) riconducendolo sempre in
 * {@code [0, size)}, eliminando il rischio di
 * {@link IndexOutOfBoundsException}. L'operazione è sicura perché, giunti a
 * questo punto, {@code currentIndex} è sempre {@code >= 0}: il valore sentinella
 * {@link PlaybackEngine#NO_TRACK_INDEX} è già stato intercettato a monte.</p>
 *
 * <h2>Gestione dello stato</h2>
 * <p>La strategia è <strong>puramente matematica</strong>: la traccia successiva
 * dipende esclusivamente dagli argomenti ({@code queue}, {@code currentIndex}) e
 * dalla {@link LoopMode} configurata. Non esiste alcun cursore interno né
 * sequenza pre-calcolata da far avanzare tra le chiamate. L'unico campo,
 * {@link #loopMode}, è una <em>configurazione</em> impostata dall'esterno, non
 * uno stato di ciclo: per questo {@link #reset()} è un no-op intenzionale (vedi
 * relativa documentazione).</p>
 *
 * <p>Implementa {@link PlaybackStrategy} (Task T13.0) e si aggancia al
 * {@link PlaybackEngine} tramite injection, <strong>senza richiedere alcuna
 * modifica al motore</strong> (principio Open/Closed): il Context continua a
 * delegare la scelta della traccia successiva senza conoscere la modalità
 * applicata.</p>
 *
 * <p><strong>Vincolo MVC:</strong> classe puramente Model, priva di riferimenti
 * a View o Controller.</p>
 *
 * @see PlaybackStrategy
 * @see PlaybackEngine
 * @see SequentialStrategy
 * @see LoopMode
 */
public class LoopStrategy implements PlaybackStrategy {

    /** Indice della prima traccia della coda (ordine naturale). */
    private static final int FIRST_TRACK_INDEX = 0;

    /** Modalità di loop applicata quando non ne viene indicata una esplicita. */
    private static final LoopMode DEFAULT_LOOP_MODE = LoopMode.ENTIRE_QUEUE;

    /** Modalità di loop corrente: configura il comportamento di {@link #nextTrack(List, int)}. */
    private LoopMode loopMode;

    /**
     * Crea una strategia Loop con la modalità di default
     * ({@link LoopMode#ENTIRE_QUEUE}).
     */
    public LoopStrategy() {
        this(DEFAULT_LOOP_MODE);
    }

    /**
     * Crea una strategia Loop con la modalità indicata (constructor injection).
     *
     * @param loopMode modalità di loop iniziale; non {@code null}
     * @throws NullPointerException se {@code loopMode} è {@code null}
     */
    public LoopStrategy(LoopMode loopMode) {
        this.loopMode = Objects.requireNonNull(loopMode, "La modalità di loop non può essere null");
    }

    /**
     * Restituisce la modalità di loop attualmente configurata.
     *
     * @return la {@link LoopMode} corrente
     */
    public LoopMode getLoopMode() {
        return loopMode;
    }

    /**
     * Imposta la modalità di loop. È il punto di aggancio tramite cui il
     * Controller (Task T15.2) seleziona il comportamento desiderato, senza che
     * View o Context debbano conoscere i dettagli interni della strategia.
     *
     * @param loopMode nuova modalità di loop; non {@code null}
     * @throws NullPointerException se {@code loopMode} è {@code null}
     */
    public void setLoopMode(LoopMode loopMode) {
        this.loopMode = Objects.requireNonNull(loopMode, "La modalità di loop non può essere null");
    }

    /**
     * Commuta la modalità di loop tra {@link LoopMode#SINGLE_TRACK} e
     * {@link LoopMode#ENTIRE_QUEUE}. È pensata per un comando a singolo pulsante
     * che alterni i due comportamenti con un'unica interazione.
     *
     * @return la {@link LoopMode} attiva dopo la commutazione
     */
    public LoopMode toggleMode() {
        setLoopMode(loopMode == LoopMode.SINGLE_TRACK ? LoopMode.ENTIRE_QUEUE : LoopMode.SINGLE_TRACK);
        return loopMode;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Applica la logica di loop descritta nella documentazione di classe:</p>
     * <ul>
     *   <li><em>Coda vuota</em> → {@link Optional#empty()};</li>
     *   <li><em>Riproduzione non iniziata</em> ({@code currentIndex ==}
     *       {@link PlaybackEngine#NO_TRACK_INDEX}) → la prima traccia della
     *       coda;</li>
     *   <li>{@link LoopMode#SINGLE_TRACK} → sempre la traccia corrente
     *       (all'indice {@code currentIndex});</li>
     *   <li>{@link LoopMode#ENTIRE_QUEUE} → la traccia successiva calcolata in
     *       modo circolare con {@code (currentIndex + 1) % size}.</li>
     * </ul>
     */
    @Override
    public Optional<Track> nextTrack(List<Track> queue, int currentIndex) {
        Objects.requireNonNull(queue, "La coda di riproduzione non può essere null");

        if (queue.isEmpty()) {
            // Coda vuota: nessuna traccia da ripetere.
            return Optional.empty();
        }

        if (currentIndex == PlaybackEngine.NO_TRACK_INDEX) {
            // Riproduzione non ancora iniziata: si parte dalla prima traccia.
            return Optional.of(queue.get(FIRST_TRACK_INDEX));
        }

        int size = queue.size();
        if (loopMode == LoopMode.SINGLE_TRACK) {
            // Ripete la traccia corrente; il modulo riconduce in [0, size) un
            // eventuale indice fuori intervallo (coda accorciata), restando
            // l'identità per ogni indice già valido.
            return Optional.of(queue.get(currentIndex % size));
        }

        // ENTIRE_QUEUE: successore circolare. Sull'ultima posizione (size - 1)
        // il modulo riporta l'indice a 0, riavviando il ciclo senza un ramo
        // condizionale dedicato al "fine coda".
        int nextIndex = (currentIndex + 1) % size;
        return Optional.of(queue.get(nextIndex));
    }

    /**
     * {@inheritDoc}
     *
     * <p>Override <strong>volutamente no-op</strong>: la strategia Loop è
     * puramente matematica e non possiede cursori mobili o sequenze
     * pre-calcolate da svuotare. L'unico campo, {@link #loopMode}, è una
     * <em>configurazione</em> scelta dall'utente, non uno stato di ciclo: un
     * {@code reset()} — invocato tipicamente dal Context al ricaricamento della
     * coda — <strong>non deve</strong> alterarla silenziosamente, pena un
     * cambio di comportamento inatteso. La modalità va modificata solo in modo
     * esplicito tramite {@link #setLoopMode(LoopMode)} o {@link #toggleMode()}.</p>
     */
    @Override
    public void reset() {
        // No-op intenzionale: la modalità di loop è configurazione, non stato di ciclo.
    }
}

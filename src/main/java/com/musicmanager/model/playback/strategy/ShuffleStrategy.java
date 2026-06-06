package com.musicmanager.model.playback.strategy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;

import com.musicmanager.model.entities.Track;
import com.musicmanager.model.playback.PlaybackEngine;

/**
 * Strategia concreta di riproduzione <strong>casuale</strong> (Shuffle): riproduce
 * tutte le tracce della coda in ordine pseudo-casuale, <strong>senza ripetizioni
 * all'interno dello stesso ciclo</strong> e garantendo la copertura completa di
 * ogni brano prima che il ciclo termini.
 *
 * <p>Implementa {@link PlaybackStrategy} (Task T13.0) e si aggancia al
 * {@link PlaybackEngine} tramite injection, <strong>senza richiedere alcuna
 * modifica al motore</strong> (principio Open/Closed): il Context continua a
 * delegare la scelta della traccia successiva senza conoscere la modalità
 * applicata.</p>
 *
 * <h2>Gestione dello stato interno</h2>
 * <p>A differenza di {@link SequentialStrategy} (stateless), la modalità Shuffle è
 * <strong>stateful</strong>: l'indice corrente passato dal Context
 * ({@code currentIndex}) corrisponde alla posizione <em>naturale</em> della
 * traccia nella coda e non descrive l'avanzamento all'interno della sequenza
 * permutata. Per questo motivo la strategia mantiene un proprio stato interno:</p>
 * <ul>
 *   <li>{@code shuffledIndices} — una <strong>permutazione degli indici</strong>
 *       {@code 0..n-1} della coda, generata una sola volta per ciclo. Essendo una
 *       permutazione di indici tutti distinti, scorrerla dall'inizio alla fine
 *       assicura che ogni traccia sia riprodotta <em>esattamente una volta</em>
 *       (nessuna ripetizione, copertura totale);</li>
 *   <li>{@code cursor} — il puntatore alla posizione, all'interno di
 *       {@code shuffledIndices}, dell'ultima traccia restituita: avanza a ogni
 *       chiamata e segnala la fine del ciclo quando supera l'ultimo elemento;</li>
 *   <li>{@code cycleQueueSize} — la dimensione della coda al momento della
 *       generazione del ciclo, usata per rilevare un cambiamento della coda e
 *       rigenerare di conseguenza la permutazione.</li>
 * </ul>
 *
 * <p>Un nuovo ciclo Shuffle viene inizializzato quando:</p>
 * <ul>
 *   <li>lo stato interno è stato azzerato tramite {@link #reset()} — richiesta
 *       <em>esplicita</em> del Context, robusta perché indipendente dalle
 *       euristiche su indice/dimensione; oppure</li>
 *   <li>non esiste una permutazione attiva (stato iniziale o appena resettato);
 *       oppure</li>
 *   <li>la riproduzione non è ancora iniziata
 *       ({@code currentIndex ==} {@link PlaybackEngine#NO_TRACK_INDEX}); oppure</li>
 *   <li>la coda è cambiata, rilevato confrontando la dimensione corrente con
 *       {@code cycleQueueSize} (euristica <em>best-effort</em>: non intercetta
 *       una coda sostituita con una di pari dimensione, caso coperto da
 *       {@link #reset()}).</li>
 * </ul>
 * <p>La permutazione è prodotta con {@link Collections#shuffle(List, Random)}
 * (algoritmo di Fisher-Yates, costo lineare) su una sorgente {@link Random}
 * iniettabile per consentire test deterministici.</p>
 *
 * <p><strong>Concorrenza:</strong> poiché conserva uno stato mutabile, questa
 * strategia <em>non</em> è thread-safe e non è pensata per essere condivisa tra
 * più motori in esecuzione concorrente; ogni {@link PlaybackEngine} dovrebbe
 * possedere la propria istanza, interrogata da un singolo flusso di
 * riproduzione.</p>
 *
 * <p><strong>Vincolo MVC:</strong> classe puramente Model, priva di riferimenti
 * a View o Controller.</p>
 *
 * @see PlaybackStrategy
 * @see PlaybackEngine
 * @see SequentialStrategy
 */
public class ShuffleStrategy implements PlaybackStrategy {

    /** Posizione iniziale del cursore all'avvio di un nuovo ciclo. */
    private static final int CYCLE_START = 0;

    /** Sorgente di casualità usata per permutare gli indici della coda. */
    private final Random random;

    /**
     * Permutazione degli indici della coda per il ciclo corrente, oppure
     * {@code null} se nessun ciclo è attivo. Contiene tutti gli indici
     * {@code 0..n-1} esattamente una volta: questo è ciò che impedisce le
     * ripetizioni all'interno del ciclo.
     */
    private List<Integer> shuffledIndices;

    /**
     * Posizione, all'interno di {@link #shuffledIndices}, dell'ultima traccia
     * restituita. Avanza a ogni chiamata; superato l'ultimo elemento il ciclo è
     * concluso.
     */
    private int cursor;

    /**
     * Dimensione della coda nel momento in cui è stata generata
     * {@link #shuffledIndices}. Permette di accorgersi di un cambiamento della
     * coda e di rigenerare la permutazione.
     */
    private int cycleQueueSize;

    /**
     * Crea una strategia Shuffle con una sorgente di casualità di default.
     */
    public ShuffleStrategy() {
        this(new Random());
    }

    /**
     * Crea una strategia Shuffle con la sorgente di casualità indicata
     * (constructor injection). Utile per ottenere permutazioni riproducibili,
     * ad esempio nei test.
     *
     * @param random sorgente di numeri casuali; non {@code null}
     * @throws NullPointerException se {@code random} è {@code null}
     */
    public ShuffleStrategy(Random random) {
        this.random = Objects.requireNonNull(random, "La sorgente Random non può essere null");
    }

    /**
     * {@inheritDoc}
     *
     * <p>Applica la logica Shuffle descritta nella documentazione di classe:
     * alla prima chiamata di un ciclo genera una nuova permutazione degli indici
     * della coda e ne restituisce il primo elemento; nelle chiamate successive
     * avanza lungo la permutazione pre-calcolata, restituendo
     * {@link Optional#empty()} una volta riprodotte tutte le tracce del ciclo.</p>
     */
    @Override
    public Optional<Track> nextTrack(List<Track> queue, int currentIndex) {
        Objects.requireNonNull(queue, "La coda di riproduzione non può essere null");

        if (queue.isEmpty()) {
            // Coda vuota: nessuna traccia e nessun ciclo da mantenere attivo.
            resetCycle();
            return Optional.empty();
        }

        if (isNewCycleRequired(queue, currentIndex)) {
            // Inizio di un nuovo ciclo: si parte dalla prima traccia permutata.
            startNewCycle(queue);
            return Optional.of(trackAtCursor(queue));
        }

        // Avanzamento all'interno del ciclo corrente.
        cursor++;
        if (cursor >= shuffledIndices.size()) {
            // Tutte le tracce del ciclo sono state riprodotte: ciclo terminato.
            return Optional.empty();
        }
        return Optional.of(trackAtCursor(queue));
    }

    /**
     * Reimposta lo stato interno svuotando la permutazione e azzerando il
     * cursore. Dopo questa chiamata la successiva invocazione di
     * {@link #nextTrack(List, int)} genera un nuovo ciclo Shuffle, a prescindere
     * dall'indice corrente o dalla dimensione della coda.
     */
    @Override
    public void reset() {
        resetCycle();
    }

    /**
     * Determina se occorre inizializzare un nuovo ciclo Shuffle.
     *
     * @param queue        coda di riproduzione corrente
     * @param currentIndex indice corrente fornito dal Context
     * @return {@code true} se lo stato è stato resettato (nessun ciclo attivo),
     *         se la riproduzione non è iniziata oppure se la coda è cambiata di
     *         dimensione
     */
    private boolean isNewCycleRequired(List<Track> queue, int currentIndex) {
        return !hasActiveCycle()
                || currentIndex == PlaybackEngine.NO_TRACK_INDEX
                || queue.size() != cycleQueueSize;
    }

    /**
     * Indica se è in corso un ciclo Shuffle, ossia se esiste una permutazione
     * non vuota da scorrere. Restituisce {@code false} sullo stato iniziale o
     * dopo {@link #reset()}.
     *
     * @return {@code true} se una permutazione è attiva, {@code false} altrimenti
     */
    private boolean hasActiveCycle() {
        return shuffledIndices != null && !shuffledIndices.isEmpty();
    }

    /**
     * Genera una nuova permutazione casuale degli indici della coda e azzera il
     * cursore, predisponendo un ciclo Shuffle completo e privo di ripetizioni.
     *
     * @param queue coda di riproduzione corrente
     */
    private void startNewCycle(List<Track> queue) {
        int size = queue.size();
        List<Integer> indices = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            indices.add(i);
        }
        Collections.shuffle(indices, random);

        this.shuffledIndices = indices;
        this.cycleQueueSize = size;
        this.cursor = CYCLE_START;
    }

    /**
     * Invalida il ciclo corrente, riportando lo stato interno alla condizione
     * iniziale (nessun ciclo attivo).
     */
    private void resetCycle() {
        this.shuffledIndices = null;
        this.cycleQueueSize = 0;
        this.cursor = CYCLE_START;
    }

    /**
     * Restituisce la traccia della coda indicata dal cursore corrente attraverso
     * la permutazione attiva.
     *
     * @param queue coda di riproduzione corrente
     * @return la traccia in corrispondenza della posizione puntata dal cursore
     */
    private Track trackAtCursor(List<Track> queue) {
        return queue.get(shuffledIndices.get(cursor));
    }
}

package com.musicmanager.model.playback.iterator;

import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;

import com.musicmanager.model.entities.PlaylistIterator;
import com.musicmanager.model.entities.Track;
import com.musicmanager.model.playback.PlaybackEngine;
import com.musicmanager.model.playback.strategy.PlaybackStrategy;

/**
 * Adattatore (pattern Adapter) che presenta una {@link PlaybackStrategy} come un
 * {@link PlaylistIterator}.
 *
 * <p>Permette al motore di riproduzione basato su iteratore
 * ({@link com.musicmanager.model.playback.state.PlaybackContext}) di pilotare
 * l'avanzamento dei brani secondo una qualsiasi <em>modalità</em> (Sequenziale,
 * Shuffle, Loop) senza conoscere le strategie concrete: il Context continua a
 * dipendere dalla sola astrazione {@link PlaylistIterator}, mentre la decisione
 * sul brano successivo è delegata alla {@link PlaybackStrategy} iniettata.</p>
 *
 * <h2>Semantica del lookahead</h2>
 * <p>{@link PlaylistIterator} richiede sia {@link #hasNext()} sia {@link #next()}.
 * Poiché alcune strategie sono <strong>stateful</strong> (es.
 * {@link com.musicmanager.model.playback.strategy.ShuffleStrategy}, che fa avanzare un cursore interno a ogni chiamata di
 * {@link PlaybackStrategy#nextTrack(List, int)}), questo adattatore interroga la
 * strategia <strong>una sola volta per ciascun brano prodotto</strong>: il
 * risultato viene calcolato in anticipo ({@code lookahead}) alla prima richiesta
 * e riusato sia da {@link #hasNext()} sia dal successivo {@link #next()}. Questo
 * garantisce che ogni avanzamento consumi esattamente un passo della strategia.</p>
 *
 * @see PlaybackStrategy
 * @see PlaylistIterator
 */
public class StrategyPlaylistIterator implements PlaylistIterator {

    /** Vista in sola lettura della coda di riproduzione del Context. */
    private final List<Track> queue;

    /** Strategia che decide il brano successivo (la modalità di riproduzione). */
    private final PlaybackStrategy strategy;

    /**
     * Indice (nella coda) dell'ultimo brano prodotto, ovvero la posizione
     * corrente passata alla strategia. Vale {@link PlaybackEngine#NO_TRACK_INDEX}
     * finché non è stato prodotto alcun brano.
     */
    private int currentIndex;

    /** {@code true} se {@link #lookahead} contiene un valore già calcolato. */
    private boolean peeked;

    /** Brano calcolato in anticipo, condiviso tra {@link #hasNext()} e {@link #next()}. */
    private Optional<Track> lookahead = Optional.empty();

    /**
     * Crea l'adattatore sulla coda indicata, posizionato sul brano corrente.
     *
     * @param queue      coda di riproduzione; non {@code null}. Viene esposta alla
     *                   strategia come vista in sola lettura.
     * @param strategy   strategia di selezione del brano successivo; non {@code null}
     * @param startIndex indice del brano attualmente in riproduzione, oppure
     *                   {@link PlaybackEngine#NO_TRACK_INDEX} se la riproduzione
     *                   non è ancora iniziata
     * @throws NullPointerException se {@code queue} o {@code strategy} è {@code null}
     */
    public StrategyPlaylistIterator(List<Track> queue, PlaybackStrategy strategy, int startIndex) {
        this.queue = Collections.unmodifiableList(Objects.requireNonNull(queue, "La coda non può essere null"));
        this.strategy = Objects.requireNonNull(strategy, "La strategia non può essere null");
        this.currentIndex = startIndex;
    }

    @Override
    public boolean hasNext() {
        ensurePeeked();
        return lookahead.isPresent();
    }

    @Override
    public Track next() {
        ensurePeeked();
        Track track = lookahead.orElseThrow(
                () -> new NoSuchElementException("Nessun altro brano per la modalità corrente."));
        // Aggiorna la posizione e consuma il lookahead, così che la prossima
        // interrogazione faccia avanzare la strategia di un solo passo.
        currentIndex = queue.indexOf(track);
        peeked = false;
        lookahead = Optional.empty();
        return track;
    }

    /**
     * Calcola (una sola volta) il brano successivo tramite la strategia, se non
     * è già stato pre-calcolato.
     */
    private void ensurePeeked() {
        if (!peeked) {
            lookahead = strategy.nextTrack(queue, currentIndex);
            peeked = true;
        }
    }
}

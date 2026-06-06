package com.musicmanager.model.playback.strategy;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.musicmanager.model.entities.Track;
import com.musicmanager.model.playback.PlaybackEngine;

/**
 * Strategia concreta di riproduzione <strong>sequenziale</strong>: scorre la
 * coda nell'ordine naturale dei brani, una traccia dopo l'altra, fino al
 * termine.
 *
 * <p>Implementa {@link PlaybackStrategy} (Task T13.0) e si integra nel
 * {@link PlaybackEngine} tramite injection, <strong>senza richiedere alcuna
 * modifica al motore</strong> (principio Open/Closed).</p>
 *
 * <p>La strategia è <strong>stateless</strong>: l'unico stato necessario (la
 * posizione corrente) risiede nel Context ed è passato a ogni chiamata tramite
 * {@code currentIndex}. L'assenza di stato interno la rende intrinsecamente
 * thread-safe e condivisibile tra più motori.</p>
 *
 * <p>Comportamento di {@link #nextTrack(List, int)}:</p>
 * <ul>
 *   <li><em>Coda vuota</em> → {@link Optional#empty()};</li>
 *   <li><em>Riproduzione non iniziata</em> ({@code currentIndex ==}
 *       {@link PlaybackEngine#NO_TRACK_INDEX}) → la prima traccia della coda;</li>
 *   <li><em>In riproduzione</em> (non a fine coda) → la traccia all'indice
 *       {@code currentIndex + 1};</li>
 *   <li><em>Fine coda</em> ({@code currentIndex} è l'ultima traccia) →
 *       {@link Optional#empty()}.</li>
 * </ul>
 *
 * <p><strong>Vincolo MVC:</strong> classe puramente Model, priva di riferimenti
 * a View o Controller.</p>
 *
 * @see PlaybackStrategy
 * @see PlaybackEngine
 */
public class SequentialStrategy implements PlaybackStrategy {

    /** Indice della prima traccia della coda (ordine naturale). */
    private static final int FIRST_TRACK_INDEX = 0;

    /**
     * {@inheritDoc}
     *
     * <p>Applica la logica sequenziale descritta nella documentazione di
     * classe: la traccia successiva è semplicemente quella che, nell'ordine
     * naturale della coda, segue la posizione corrente.</p>
     */
    @Override
    public Optional<Track> nextTrack(List<Track> queue, int currentIndex) {
        Objects.requireNonNull(queue, "La coda di riproduzione non può essere null");

        if (queue.isEmpty()) {
            // Coda vuota: nessuna traccia da riprodurre.
            return Optional.empty();
        }

        if (currentIndex == PlaybackEngine.NO_TRACK_INDEX) {
            // Riproduzione non ancora iniziata: si parte dalla prima traccia.
            return Optional.of(queue.get(FIRST_TRACK_INDEX));
        }

        int nextIndex = currentIndex + 1;
        if (nextIndex >= queue.size()) {
            // Fine coda: la riproduzione sequenziale è terminata.
            return Optional.empty();
        }

        return Optional.of(queue.get(nextIndex));
    }
}

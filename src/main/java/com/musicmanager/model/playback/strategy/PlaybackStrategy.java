package com.musicmanager.model.playback.strategy;

import java.util.List;
import java.util.Optional;

import com.musicmanager.model.entities.Track;

/**
 * Strategy del pattern <em>Strategy</em> (GoF) per la selezione della traccia
 * successiva durante la riproduzione.
 *
 * <p>Questa interfaccia definisce il contratto che disaccoppia la
 * <strong>modalità</strong> di riproduzione (Sequenziale, Shuffle, Loop) dal
 * motore {@link com.musicmanager.model.playback.PlaybackEngine}, che riveste il ruolo di <em>Context</em>. Ogni
 * modalità viene incapsulata in una classe concreta che implementa questa
 * interfaccia: in questo modo è possibile aggiungere nuove modalità senza
 * modificare il motore (principio Open/Closed) ed eliminare dal Context
 * qualsiasi costrutto condizionale (if-else/switch) legato alla modalità.</p>
 *
 * <p>La strategia ragiona su una <em>vista</em> della coda di riproduzione
 * fornita dal Context: resta quindi indipendente dalla struttura dati interna
 * della playlist, in coerenza con il pattern Iterator già adottato per lo
 * scorrimento della coda.</p>
 *
 * <p><strong>Vincolo MVC:</strong> le implementazioni appartengono interamente
 * al <strong>Model</strong> e non devono contenere alcun riferimento a classi
 * di View o Controller.</p>
 *
 * @see com.musicmanager.model.playback.PlaybackEngine
 */
public interface PlaybackStrategy {

    /**
     * Calcola la traccia da riprodurre dopo quella corrente.
     *
     * <p>La strategia riceve l'intera coda di riproduzione e la posizione
     * corrente e applica la propria logica di modalità per individuare la
     * traccia successiva. L'implementazione deve trattare {@code queue} come
     * sola lettura e non modificarne il contenuto.</p>
     *
     * @param queue        coda di riproduzione corrente; non {@code null}, può
     *                     essere vuota. È una vista in sola lettura della coda
     *                     del Context.
     * @param currentIndex indice (0-based) della traccia attualmente in
     *                     riproduzione all'interno di {@code queue}, oppure
     *                     {@link com.musicmanager.model.playback.PlaybackEngine#NO_TRACK_INDEX} se la
     *                     riproduzione non è ancora iniziata.
     * @return un {@link Optional} contenente la traccia successiva da
     *         riprodurre, oppure {@link Optional#empty()} se non esiste una
     *         traccia successiva (es. fine coda in modalità sequenziale, oppure
     *         coda vuota).
     */
    Optional<Track> nextTrack(List<Track> queue, int currentIndex);

    /**
     * Reimposta lo stato interno della strategia, su richiesta <em>esplicita</em>
     * del Context, così che la successiva invocazione di
     * {@link #nextTrack(List, int)} riparta da un ciclo pulito.
     *
     * <p>Le strategie <strong>stateless</strong> (es. {@link SequentialStrategy})
     * non conservano alcuno stato tra le chiamate: per esse l'operazione non ha
     * effetto. È per questo fornita come metodo {@code default} vuoto, in modo
     * da non imporre modifiche alle implementazioni esistenti (compatibilità
     * all'indietro, principio Open/Closed).</p>
     *
     * <p>Le strategie <strong>stateful</strong> (es. {@link ShuffleStrategy})
     * devono invece sovrascrivere questo metodo per azzerare il proprio stato
     * (ad esempio la sequenza casuale pre-calcolata). Ciò rende la gestione del
     * ciclo robusta e deterministica anche quando le euristiche basate
     * sull'indice corrente o sulla dimensione della coda non sarebbero
     * sufficienti (es. coda sostituita con una di pari dimensione).</p>
     */
    default void reset() {
        // No-op di default: le strategie stateless non hanno stato da reimpostare.
    }
}

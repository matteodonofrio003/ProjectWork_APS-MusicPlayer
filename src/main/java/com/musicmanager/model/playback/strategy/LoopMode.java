package com.musicmanager.model.playback.strategy;

/**
 * Modalità di ripetizione supportate dalla strategia di riproduzione in loop
 * {@link LoopStrategy}.
 *
 * <p>L'enumerazione modella in modo type-safe le due varianti del comportamento
 * di loop, evitando l'uso di flag booleani o "magic number" per distinguerle e
 * rendendo immediatamente leggibile la modalità selezionata.</p>
 *
 * <p><strong>Vincolo MVC:</strong> tipo puramente Model, privo di riferimenti a
 * View o Controller.</p>
 *
 * @see LoopStrategy
 */
public enum LoopMode {

    /**
     * Ripetizione della <strong>singola traccia</strong>: la riproduzione resta
     * indefinitamente sulla traccia attualmente in corso, riproducendola in
     * ciclo finché la modalità non viene cambiata.
     */
    SINGLE_TRACK,

    /**
     * Ripetizione <strong>circolare dell'intera coda</strong>: la riproduzione
     * scorre la coda come in modalità sequenziale e, una volta raggiunta
     * l'ultima traccia, riparte dalla prima (wrap-around), proseguendo il ciclo
     * senza mai terminare a coda non vuota.
     */
    ENTIRE_QUEUE
}

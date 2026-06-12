package com.musicmanager.model.filter_strategies;

import java.util.List;

import com.musicmanager.model.entities.Track;

/**
 * Strategy del pattern <em>Strategy</em> (GoF) per il filtraggio delle tracce
 * del catalogo in fase di generazione automatica di una playlist.
 *
 * <p>Questa interfaccia definisce il contratto che disaccoppia il
 * <strong>criterio di selezione</strong> dei brani (per genere, per anno, ecc.)
 * dalla logica di creazione della playlist nel
 * {@link com.musicmanager.model.CatalogModelAdapter}, che riveste il ruolo
 * di <em>Context</em>. Ogni criterio viene incapsulato in una classe concreta
 * che implementa questa interfaccia: in questo modo è possibile aggiungere
 * nuovi criteri senza modificare il Context (principio Open/Closed).</p>
 *
 * <p><strong>Nota:</strong> questo pacchetto ({@code model.filter_strategies})
 * è intenzionalmente separato da {@code model.playback.strategy}, che contiene
 * le strategie per le modalità di riproduzione (Sequential, Shuffle, Loop).</p>
 *
 * <p><strong>Vincolo MVC:</strong> le implementazioni appartengono interamente
 * al <strong>Model</strong> e non devono contenere alcun riferimento a classi
 * di View o Controller.</p>
 *
 * @see GenreFilterStrategy
 * @see YearFilterStrategy
 */
public interface TrackFilterStrategy {

    /**
     * Filtra una lista di tracce secondo il criterio incapsulato nella
     * strategia concreta.
     *
     * <p>L'implementazione deve trattare {@code tracks} come sola lettura
     * e restituire una <strong>nuova</strong> lista contenente solo le tracce
     * che soddisfano il criterio.</p>
     *
     * @param tracks la lista completa delle tracce del catalogo;
     *               non {@code null}, può essere vuota
     * @return una nuova lista contenente le tracce filtrate; mai {@code null},
     *         può essere vuota se nessuna traccia soddisfa il criterio
     */
    List<Track> filter(List<Track> tracks);
}

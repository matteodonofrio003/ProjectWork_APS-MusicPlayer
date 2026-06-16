package com.musicmanager.model;

import com.musicmanager.model.entities.Track;

import java.util.List;

/**
 * Interfaccia Observer per il catalogo delle tracce musicali.
 *
 * <p>Fa parte dell'implementazione del <b>pattern Observer</b> che disaccoppia
 * il Model ({@link ICatalogModel}) dalla View. Ogni componente interessato
 * agli aggiornamenti del catalogo deve implementare questa interfaccia e
 * registrarsi presso il Model tramite
 * {@link ICatalogModel#addObserver(CatalogObserver)}.</p>
 *
 * <p>Essendo annotata {@link FunctionalInterface}, può essere utilizzata
 * come lambda expression o method reference.</p>
 *
 * <p><b>Thread-safety:</b> le implementazioni devono considerare che
 * la notifica potrebbe avvenire da un thread diverso dal JavaFX Application
 * Thread (es. il thread di riproduzione). È responsabilità dell'implementazione
 * marshallare l'aggiornamento della UI sul thread grafico tramite
 * {@code Platform.runLater()} se necessario.</p>
 *
 * @version 1.0.0
 * @since Sprint 1 — US-02
 * @see ICatalogModel
 */
@FunctionalInterface
public interface CatalogObserver {

    /**
     * Invocato quando il catalogo delle tracce viene aggiornato.
     *
     * <p>Il Model chiama questo metodo su tutti gli observer registrati
     * ogni volta che lo stato del catalogo cambia (aggiunta, rimozione
     * o modifica di tracce).</p>
     *
     * @param tracks la lista aggiornata e completa delle tracce nel catalogo;
     *               mai {@code null}, può essere vuota se il catalogo è privo
     *               di tracce
     */
    void onCatalogUpdated(List<Track> tracks);
}

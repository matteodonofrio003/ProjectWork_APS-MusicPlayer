package com.musicmanager.model;

/**
 * Interfaccia Observer per ricevere notifiche quando le statistiche 
 * del catalogo o delle playlist vengono aggiornate (es. quando una 
 * traccia completa l'ascolto o il catalogo subisce modifiche).
 */
public interface StatisticsObserver {

    /**
     * Invocato ogni volta che le statistiche sottostanti (come i playCount
     * o il numero di brani) potrebbero essere cambiate.
     */
    void onStatisticsChanged();
}

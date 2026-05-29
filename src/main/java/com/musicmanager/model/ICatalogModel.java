package com.musicmanager.model;

import com.musicmanager.model.entities.Track;

import java.util.List;

/**
 * Contratto del Model per il catalogo delle tracce musicali.
 *
 * <p>Definisce le operazioni di lettura sul catalogo e la gestione
 * del ciclo di vita degli {@link CatalogObserver}. Questa interfaccia
 * è il punto di integrazione tra il Controller e il Model concreto
 * (in sviluppo parallelo).</p>
 *
 * <p><b>Pattern Observer:</b> le implementazioni devono mantenere una
 * collezione interna di observer e notificarli tramite
 * {@link CatalogObserver#onCatalogUpdated(List)} ogni volta che lo
 * stato del catalogo cambia.</p>
 *
 * <p><b>Thread-safety:</b> le implementazioni dovrebbero essere
 * thread-safe, poiché gli observer (tipicamente componenti Swing)
 * potrebbero risiedere su thread diversi rispetto al Model.</p>
 *
 * @version 1.0.0
 * @since Sprint 1 — US-02
 * @see CatalogObserver
 * @see Track
 */
public interface ICatalogModel {

    /**
     * Restituisce la lista completa di tutte le tracce presenti nel catalogo.
     *
     * <p>La lista restituita dovrebbe essere una copia difensiva per
     * evitare modifiche esterne allo stato interno del Model.</p>
     *
     * @return una lista non modificabile di {@link Track}; mai {@code null},
     *         può essere vuota se il catalogo non contiene tracce
     */
    List<Track> getAllTracks();

    /**
     * Aggiorna i metadati di una traccia esistente nel catalogo.
     * 
     * @param oldTrack la traccia da modificare
     * @param newTitle il nuovo titolo
     * @param newAuthor il nuovo autore
     * @param newDuration la nuova durata in secondi
     * @param newGenre il nuovo genere
     * @param newYear il nuovo anno di pubblicazione
     * @throws IllegalArgumentException in caso di dati non validi o se
     *                                  si genera una traccia duplicata
     */
    void updateTrack(Track oldTrack, String newTitle, String newAuthor, int newDuration, String newGenre, int newYear);

    /**
     * Rimuove la traccia specificata dal catalogo e, se la rimozione
     * modifica effettivamente lo stato, notifica tutti gli observer
     * registrati con lo snapshot aggiornato.
     *
     * <p>La traccia da rimuovere è identificata per istanza: dovrebbe essere
     * una di quelle precedentemente esposte da {@link #getAllTracks()}. Se la
     * traccia non è presente (o è {@code null}), l'implementazione non deve
     * mutare lo stato né emettere alcuna notifica.</p>
     *
     * @param track la traccia da rimuovere
     */
    void removeTrack(Track track);

    /**
     * Registra un observer che verrà notificato ad ogni aggiornamento
     * del catalogo.
     *
     * <p>Se l'observer è già registrato, l'implementazione dovrebbe
     * ignorare la richiesta per evitare notifiche duplicate.</p>
     *
     * @param observer l'observer da registrare; non deve essere {@code null}
     * @throws NullPointerException se {@code observer} è {@code null}
     */
    void addObserver(CatalogObserver observer);

    /**
     * Rimuove un observer precedentemente registrato.
     *
     * <p>Se l'observer non è registrato, l'implementazione dovrebbe
     * ignorare silenziosamente la richiesta.</p>
     *
     * @param observer l'observer da rimuovere; non deve essere {@code null}
     * @throws NullPointerException se {@code observer} è {@code null}
     */
    void removeObserver(CatalogObserver observer);
}

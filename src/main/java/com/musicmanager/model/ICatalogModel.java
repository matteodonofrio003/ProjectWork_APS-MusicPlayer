package com.musicmanager.model;

import com.musicmanager.model.entities.Track;
import com.musicmanager.model.entities.VisualTag;

import java.util.List;

/**
 * Contratto del Model per il catalogo delle tracce musicali.
 *
 * <p>Definisce le operazioni di lettura sul catalogo e la gestione
 * del ciclo di vita degli {@link CatalogObserver}. Questa interfaccia
 * è il punto di integrazione tra il Controller e il Model concreto,
 * implementato da {@link CatalogModelAdapter}.</p>
 *
 * <p><b>Pattern Observer:</b> le implementazioni devono mantenere una
 * collezione interna di observer e notificarli tramite
 * {@link CatalogObserver#onCatalogUpdated(List)} ogni volta che lo
 * stato del catalogo cambia.</p>
 *
 * <p><b>Thread-safety:</b> le implementazioni dovrebbero essere
 * thread-safe, poiché gli observer (tipicamente componenti JavaFX)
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
     * Associa un {@link VisualTag} alla traccia indicata e, se il tag non era
     * già presente, notifica tutti gli observer registrati con lo snapshot
     * aggiornato del catalogo.
     *
     * <p>La notifica è emessa <b>solo</b> quando la mutazione modifica
     * realmente lo stato della traccia, evitando aggiornamenti ridondanti
     * della View. L'operazione delega la logica di dominio a
     * {@link Track#addTag(VisualTag)}.</p>
     *
     * @param track la traccia da taggare; non deve essere {@code null}
     * @param tag   il tag da aggiungere; non deve essere {@code null}
     * @return {@code true} se il tag è stato aggiunto (stato modificato e
     *         observer notificati), {@code false} se era già presente
     * @throws NullPointerException     se {@code track} è {@code null}
     * @throws IllegalArgumentException se {@code tag} è {@code null}
     */
    boolean addTagToTrack(Track track, VisualTag tag);

    /**
     * Rimuove un {@link VisualTag} dalla traccia indicata e, se il tag era
     * presente, notifica tutti gli observer registrati con lo snapshot
     * aggiornato del catalogo.
     *
     * <p>La notifica è emessa <b>solo</b> quando la mutazione modifica
     * realmente lo stato della traccia. L'operazione delega la logica di
     * dominio a {@link Track#removeTag(VisualTag)}.</p>
     *
     * @param track la traccia da cui rimuovere il tag; non deve essere {@code null}
     * @param tag   il tag da rimuovere; non deve essere {@code null}
     * @return {@code true} se il tag è stato rimosso (stato modificato e
     *         observer notificati), {@code false} se non era presente
     * @throws NullPointerException     se {@code track} è {@code null}
     * @throws IllegalArgumentException se {@code tag} è {@code null}
     */
    boolean removeTagFromTrack(Track track, VisualTag tag);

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

package com.musicmanager.command;

import java.util.List;
import java.util.Objects;

import com.musicmanager.model.CatalogModelAdapter;
import com.musicmanager.model.entities.Track;

/**
 * Command che incapsula l'aggiunta di una traccia a un elenco — la libreria
 * (catalogo) o una specifica playlist — predisposto per l'Undo/Redo di US-16.
 *
 * <p>Il bersaglio dell'operazione è determinato dal nome della playlist
 * passato al costruttore:</p>
 * <ul>
 *   <li>{@code playlistName == null} → la traccia viene aggiunta alla
 *       <b>libreria</b> ({@link CatalogModelAdapter#addTrackToCatalog(Track)});</li>
 *   <li>{@code playlistName != null} → la traccia viene aggiunta alla
 *       <b>playlist</b> indicata.</li>
 * </ul>
 *
 * <p>Lo stato necessario al ripristino è costituito dall'istanza di
 * {@link Track} e dal nome della playlist bersaglio: {@link #undo()} rimuove la
 * traccia dallo stesso elenco. L'uguaglianza delle tracce è per titolo + autore,
 * quindi il ripristino non dipende dall'identità dell'istanza.</p>
 */
public class AddTrackCommand implements Command {

    private final CatalogModelAdapter adapter;
    private final Track track;
    private final String playlistName;
    private boolean executed = false;

    /**
     * @param adapter      il Model adapter su cui agire
     * @param track        la traccia da aggiungere
     * @param playlistName il nome della playlist bersaglio, oppure {@code null}
     *                     per operare sulla libreria
     * @throws NullPointerException se {@code adapter} o {@code track} è null
     */
    public AddTrackCommand(CatalogModelAdapter adapter, Track track, String playlistName) {
        this.adapter = Objects.requireNonNull(adapter, "adapter must not be null");
        this.track = Objects.requireNonNull(track, "track must not be null");
        this.playlistName = playlistName;
    }

    /**
     * Aggiunge la traccia all'elenco bersaglio.
     *
     * @throws IllegalStateException se il comando è già stato eseguito
     */
    @Override
    public void execute() {
        if (executed) {
            throw new IllegalStateException("Comando già eseguito");
        }
        if (playlistName == null) {
            adapter.addTrackToCatalog(track);
        } else {
            adapter.addTracksToPlaylist(playlistName, List.of(track));
        }
        executed = true;
    }

    /**
     * Rimuove la traccia precedentemente aggiunta, ripristinando lo stato
     * dell'elenco.
     *
     * <p>Dopo l'invocazione il comando torna nello stato "non eseguito", così da
     * supportare il Redo (nuova {@link #execute()}).</p>
     *
     * @throws IllegalStateException se {@link #execute()} non è stato chiamato
     */
    @Override
    public void undo() {
        if (!executed) {
            throw new IllegalStateException("Impossibile annullare: il comando non è stato eseguito");
        }
        if (playlistName == null) {
            adapter.removeTrack(track);
        } else if (adapter.getPlaylistByName(playlistName) != null) {
            adapter.removeTrackFromPlaylist(playlistName, track);
        }
        executed = false;
    }
}

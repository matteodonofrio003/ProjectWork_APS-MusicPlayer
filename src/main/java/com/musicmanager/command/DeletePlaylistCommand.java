package com.musicmanager.command;

import java.util.List;
import java.util.Objects;

import com.musicmanager.model.CatalogModelAdapter;
import com.musicmanager.model.entities.Track;

/**
 * Command che incapsula l'eliminazione definitiva di una playlist dalla collezione.
 *
 * <p>Salva uno snapshot delle tracce contenute nella playlist al momento
 * dell'esecuzione, in modo che {@link #undo()} possa ripristinarla con lo
 * stesso nome e lo stesso contenuto.</p>
 */
public class DeletePlaylistCommand implements Command {

    private final CatalogModelAdapter adapter;
    private final String playlistName;
    private List<Track> savedTracks;
    private boolean executed = false;

    /**
     * @param adapter      il Model adapter su cui agire
     * @param playlistName il nome della playlist da eliminare
     * @throws NullPointerException se {@code adapter} o {@code playlistName} è null
     */
    public DeletePlaylistCommand(CatalogModelAdapter adapter, String playlistName) {
        this.adapter = Objects.requireNonNull(adapter, "adapter must not be null");
        this.playlistName = Objects.requireNonNull(playlistName, "playlistName must not be null");
    }

    /**
     * Salva uno snapshot delle tracce della playlist e la elimina dalla collezione.
     *
     * @throws IllegalArgumentException se la playlist non esiste
     * @throws IllegalStateException    se il comando è già stato eseguito
     */
    @Override
    public void execute() {
        if (executed) {
            throw new IllegalStateException("Comando già eseguito");
        }
        this.savedTracks = adapter.getTracksFromPlaylist(playlistName);
        adapter.deletePlaylist(playlistName);
        executed = true;
    }

    /**
     * Ripristina la playlist eliminata, ricreandola con lo stesso nome e
     * reinserendo le tracce salvate in {@link #execute()}.
     *
     * <p>Dopo l'invocazione, il Command torna nello stato "non eseguito":
     * è quindi consentito invocare nuovamente {@link #execute()} (utile per
     * il supporto Redo previsto in US-17).</p>
     *
     * @throws IllegalStateException se {@link #execute()} non è stato chiamato
     */
    @Override
    public void undo() {
        if (!executed) {
            throw new IllegalStateException("Impossibile annullare: il comando non è stato eseguito");
        }
        adapter.createPlaylist(playlistName);
        if (savedTracks != null && !savedTracks.isEmpty()) {
            adapter.addTracksToPlaylist(playlistName, savedTracks);
        }
        executed = false;
    }
}

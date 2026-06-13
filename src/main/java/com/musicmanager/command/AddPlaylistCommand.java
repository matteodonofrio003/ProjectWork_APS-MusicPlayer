package com.musicmanager.command;

import java.util.Objects;

import com.musicmanager.model.CatalogModelAdapter;

/**
 * Command che incapsula la creazione di una playlist (US-17), inverso di
 * {@link RemovePlaylistCommand}.
 *
 * <p>{@link #execute()} crea una nuova playlist vuota; {@link #undo()} la
 * elimina. Nel modello a cronologia del {@link CommandManager} le eventuali
 * tracce aggiunte dopo la creazione sono incapsulate in comandi propri
 * ({@code AddTrackCommand}) e vengono annullate prima (ordine LIFO), quindi al
 * momento dell'undo la playlist è vuota: non è necessario alcuno snapshot.</p>
 */
public class AddPlaylistCommand implements Command {

    private final CatalogModelAdapter adapter;
    private final String playlistName;
    private boolean executed = false;

    /**
     * @param adapter      il Model adapter su cui agire
     * @param playlistName il nome della playlist da creare
     * @throws NullPointerException se {@code adapter} o {@code playlistName} è null
     */
    public AddPlaylistCommand(CatalogModelAdapter adapter, String playlistName) {
        this.adapter = Objects.requireNonNull(adapter, "adapter must not be null");
        this.playlistName = Objects.requireNonNull(playlistName, "playlistName must not be null");
    }

    /**
     * Crea la playlist nella collezione.
     *
     * @throws IllegalArgumentException se il nome è già in uso o non valido
     * @throws IllegalStateException    se il comando è già stato eseguito
     */
    @Override
    public void execute() {
        if (executed) {
            throw new IllegalStateException("Comando già eseguito");
        }
        adapter.createPlaylist(playlistName);
        executed = true;
    }

    /**
     * Elimina la playlist creata, riportando la collezione allo stato
     * precedente. Dopo l'invocazione il comando torna "non eseguito", così da
     * supportare il Redo.
     *
     * @throws IllegalStateException se {@link #execute()} non è stato chiamato
     */
    @Override
    public void undo() {
        if (!executed) {
            throw new IllegalStateException("Impossibile annullare: il comando non è stato eseguito");
        }
        if (adapter.getPlaylistByName(playlistName) != null) {
            adapter.deletePlaylist(playlistName);
        }
        executed = false;
    }
}

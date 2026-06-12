package com.musicmanager.command;

import com.musicmanager.model.CatalogModelAdapter;

/**
 * Command che incapsula l'eliminazione definitiva di una playlist (US-17),
 * inverso di {@link AddPlaylistCommand}.
 *
 * <p>Riutilizza {@link DeletePlaylistCommand} (introdotto in US-05b, task
 * T5b.2) tramite delega: lo snapshot delle tracce e il ripristino della
 * playlist con il suo contenuto sono già implementati e testati lì, quindi non
 * vengono duplicati (DRY). Questa classe fornisce la nomenclatura simmetrica
 * attesa dall'infrastruttura Undo/Redo di US-17.</p>
 */
public class RemovePlaylistCommand implements Command {

    private final DeletePlaylistCommand delegate;

    /**
     * @param adapter      il Model adapter su cui agire
     * @param playlistName il nome della playlist da eliminare
     * @throws NullPointerException se {@code adapter} o {@code playlistName} è null
     */
    public RemovePlaylistCommand(CatalogModelAdapter adapter, String playlistName) {
        this.delegate = new DeletePlaylistCommand(adapter, playlistName);
    }

    /**
     * Elimina la playlist, salvandone uno snapshot per il ripristino.
     *
     * @throws IllegalArgumentException se la playlist non esiste
     * @throws IllegalStateException    se il comando è già stato eseguito
     */
    @Override
    public void execute() {
        delegate.execute();
    }

    /**
     * Ripristina la playlist eliminata con lo stesso nome e contenuto.
     *
     * @throws IllegalStateException se {@link #execute()} non è stato chiamato
     */
    @Override
    public void undo() {
        delegate.undo();
    }
}

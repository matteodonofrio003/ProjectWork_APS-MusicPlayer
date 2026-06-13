package com.musicmanager.command;

import java.util.Objects;

import com.musicmanager.model.CatalogModelAdapter;
import com.musicmanager.model.filter_strategies.TrackFilterStrategy;

/**
 * Command che incapsula la generazione automatica di una playlist a partire da
 * una strategia di filtraggio ({@link TrackFilterStrategy}), predisposto per
 * l'Undo/Redo di US-16/US-17.
 *
 * <p>{@link #execute()} delega a
 * {@link CatalogModelAdapter#generatePlaylist(String, TrackFilterStrategy)},
 * che crea la playlist, la popola con i brani filtrati e — per i criteri basati
 * su tag — la marca come dinamica. {@link #undo()} elimina la playlist così
 * generata, riportando la collezione allo stato precedente.</p>
 *
 * <p>Per il Redo, {@link #execute()} è ripetibile: nel modello a cronologia LIFO
 * del {@link CommandManager} lo stato del catalogo al momento del Redo coincide
 * con quello dell'esecuzione originale, quindi ri-applicare lo stesso filtro
 * produce la medesima playlist (nessuno snapshot necessario).</p>
 */
public class GeneratePlaylistCommand implements Command {

    private final CatalogModelAdapter adapter;
    private final String playlistName;
    private final TrackFilterStrategy strategy;
    private boolean executed = false;

    /**
     * @param adapter      il Model adapter su cui agire
     * @param playlistName il nome della playlist da generare
     * @param strategy     la strategia di filtraggio da applicare
     * @throws NullPointerException se uno qualunque dei parametri è null
     */
    public GeneratePlaylistCommand(CatalogModelAdapter adapter, String playlistName, TrackFilterStrategy strategy) {
        this.adapter = Objects.requireNonNull(adapter, "adapter must not be null");
        this.playlistName = Objects.requireNonNull(playlistName, "playlistName must not be null");
        this.strategy = Objects.requireNonNull(strategy, "strategy must not be null");
    }

    /**
     * Genera la playlist filtrando il catalogo con la strategia fornita.
     *
     * @throws IllegalArgumentException se il nome è già in uso o nessun brano
     *                                  del catalogo soddisfa il filtro
     * @throws IllegalStateException    se il comando è già stato eseguito
     */
    @Override
    public void execute() {
        if (executed) {
            throw new IllegalStateException("Comando già eseguito");
        }
        adapter.generatePlaylist(playlistName, strategy);
        executed = true;
    }

    /**
     * Elimina la playlist generata, riportando la collezione allo stato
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

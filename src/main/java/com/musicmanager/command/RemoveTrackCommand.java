package com.musicmanager.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.musicmanager.model.CatalogModelAdapter;
import com.musicmanager.model.entities.Track;

/**
 * Command che incapsula la rimozione di una traccia da un elenco — la libreria
 * (catalogo) o una specifica playlist — predisposto per l'Undo/Redo di US-16.
 *
 * <p>Il bersaglio dell'operazione è determinato dal nome della playlist
 * passato al costruttore:</p>
 * <ul>
 *   <li>{@code playlistName == null} → la traccia viene rimossa dalla
 *       <b>libreria</b>. Poiché {@link CatalogModelAdapter#removeTrack(Track)}
 *       propaga la rimozione a tutte le playlist che contengono la traccia,
 *       {@link #execute()} salva lo snapshot dei nomi di quelle playlist così
 *       che {@link #undo()} possa ripristinare anche le appartenenze.</li>
 *   <li>{@code playlistName != null} → la traccia viene rimossa solo dalla
 *       <b>playlist</b> indicata.</li>
 * </ul>
 *
 * <p>Lo stato necessario al ripristino è quindi l'istanza di {@link Track}, il
 * nome della playlist bersaglio e — per la rimozione dalla libreria — l'elenco
 * delle playlist da cui la traccia è stata rimossa per propagazione.</p>
 */
public class RemoveTrackCommand implements Command {

    private final CatalogModelAdapter adapter;
    private final Track track;
    private final String playlistName;

    /** Playlist da cui la traccia è stata rimossa per propagazione (solo libreria). */
    private List<String> affectedPlaylists;
    private boolean executed = false;

    /**
     * @param adapter      il Model adapter su cui agire
     * @param track        la traccia da rimuovere
     * @param playlistName il nome della playlist bersaglio, oppure {@code null}
     *                     per operare sulla libreria
     * @throws NullPointerException se {@code adapter} o {@code track} è null
     */
    public RemoveTrackCommand(CatalogModelAdapter adapter, Track track, String playlistName) {
        this.adapter = Objects.requireNonNull(adapter, "adapter must not be null");
        this.track = Objects.requireNonNull(track, "track must not be null");
        this.playlistName = playlistName;
    }

    /**
     * Rimuove la traccia dall'elenco bersaglio.
     *
     * <p>Se l'operazione è sulla libreria, salva prima lo snapshot delle
     * playlist che contengono la traccia, per poterne ripristinare le
     * appartenenze in {@link #undo()}.</p>
     *
     * @throws IllegalStateException se il comando è già stato eseguito
     */
    @Override
    public void execute() {
        if (executed) {
            throw new IllegalStateException("Comando già eseguito");
        }
        if (playlistName == null) {
            affectedPlaylists = playlistsContaining(track);
            adapter.removeTrack(track);
        } else {
            adapter.removeTrackFromPlaylist(playlistName, track);
        }
        executed = true;
    }

    /**
     * Reinserisce la traccia nell'elenco da cui era stata rimossa.
     *
     * <p>Per la libreria, oltre a reinserire la traccia nel catalogo, ripristina
     * le appartenenze alle playlist salvate in {@link #execute()} (saltando
     * quelle nel frattempo eliminate). Dopo l'invocazione il comando torna nello
     * stato "non eseguito", così da supportare il Redo.</p>
     *
     * @throws IllegalStateException se {@link #execute()} non è stato chiamato
     */
    @Override
    public void undo() {
        if (!executed) {
            throw new IllegalStateException("Impossibile annullare: il comando non è stato eseguito");
        }
        if (playlistName == null) {
            adapter.addTrackToCatalog(track);
            if (affectedPlaylists != null) {
                for (String name : affectedPlaylists) {
                    if (adapter.getPlaylistByName(name) != null) {
                        adapter.addTracksToPlaylist(name, List.of(track));
                    }
                }
            }
        } else if (adapter.getPlaylistByName(playlistName) != null) {
            adapter.addTracksToPlaylist(playlistName, List.of(track));
        }
        executed = false;
    }

    /**
     * @return i nomi delle playlist che contengono la traccia indicata
     */
    private List<String> playlistsContaining(Track target) {
        List<String> names = new ArrayList<>();
        for (String name : adapter.getAllPlaylistNames()) {
            if (adapter.getTracksFromPlaylist(name).contains(target)) {
                names.add(name);
            }
        }
        return names;
    }
}

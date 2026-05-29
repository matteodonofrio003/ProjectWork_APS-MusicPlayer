package com.musicmanager.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import com.musicmanager.model.entities.Playlist;

/**
 * Gestisce la collezione di playlist dell'applicazione.
 * 
 * <p>Centralizza le operazioni CRUD sulle playlist e garantisce
 * l'unicità dei nomi (case-insensitive). Impedisce la creazione di
 * playlist con nomi duplicati o vuoti.</p>
 */
public class PlaylistManager {
    private final List<Playlist> playlists = new ArrayList<>();

    /**
     * Crea una nuova playlist vuota e la aggiunge al manager.
     *
     * @param name il nome della playlist
     * @return la playlist creata
     * @throws IllegalArgumentException se il nome è nullo, vuoto o duplicato
     *                                  (case-insensitive)
     */
    public Playlist createPlaylist(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Errore: Nome playlist non valido");
        }
        
        String trimmedName = name.trim();
        
        // Verifica duplicati case-insensitive
        for (Playlist playlist : playlists) {
            if (playlist.getName().equalsIgnoreCase(trimmedName)) {
                throw new IllegalArgumentException(
                    "Errore: Esiste già una playlist con il nome \"" + trimmedName + "\""
                );
            }
        }
        
        Playlist newPlaylist = new Playlist(trimmedName);
        playlists.add(newPlaylist);
        return newPlaylist;
    }

    /**
     * Rimuove una playlist dal manager.
     *
     * @param playlist la playlist da rimuovere
     * @return {@code true} se la playlist è stata rimossa, {@code false} altrimenti
     */
    public boolean removePlaylist(Playlist playlist) {
        return playlists.remove(Objects.requireNonNull(playlist, "Playlist cannot be null"));
    }

    /**
     * Restituisce una lista non modificabile di tutte le playlist.
     *
     * @return lista immutabile delle playlist
     */
    public List<Playlist> getAllPlaylists() {
        return Collections.unmodifiableList(new ArrayList<>(playlists));
    }

    /**
     * Trova una playlist per nome (case-insensitive).
     *
     * @param name il nome della playlist
     * @return la playlist se trovata, {@code null} altrimenti
     */
    public Playlist findPlaylistByName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return null;
        }
        
        String trimmedName = name.trim();
        for (Playlist playlist : playlists) {
            if (playlist.getName().equalsIgnoreCase(trimmedName)) {
                return playlist;
            }
        }
        return null;
    }

    /**
     * Restituisce il numero di playlist presenti.
     *
     * @return numero di playlist
     */
    public int getPlaylistCount() {
        return playlists.size();
    }
}

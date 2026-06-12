package com.musicmanager.model.entities;

import java.util.ArrayList;
import java.util.List;

public class Playlist implements TrackCollection {
    private final String name;
    private final List<Track> tracks;
    private int playCount = 0;

    public Playlist(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Errore: Nome playlist non valido");
        }
        this.name = name.trim();
        this.tracks = new ArrayList<>();
    }

    public String getName() {
        return name;
    }

    public int getPlayCount() {
        return playCount;
    }

    public void incrementPlayCount() {
        this.playCount++;
    }

    @Override
    public void addTrack(String title, String author, int duration, String genre, int year) {
        Track proxyTrack = new ProxyTrack(title, author, duration, genre, year, null);
        tracks.add(proxyTrack);
    }

    /**
     * Aggiunge una traccia esistente alla playlist.
     * Condivide la stessa istanza, in modo che modifiche ai metadati si riflettano ovunque.
     *
     * @param track la traccia da aggiungere
     */
    public void addTrack(Track track) {
        if (track != null && !tracks.contains(track)) {
            tracks.add(track);
        }
    }

    @Override
    public boolean removeTrack(Track track) {
        return tracks.remove(track);
    }

    @Override
    public List<Track> getTracks() {
        return new ArrayList<>(tracks);
    }

    /**
     * Riordina la traccia spostandola da fromIndex a toIndex.
     *
     * @param fromIndex l'indice di origine
     * @param toIndex   l'indice di destinazione
     */
    public void reorderTrack(int fromIndex, int toIndex) {
        if (fromIndex >= 0 && fromIndex < tracks.size() && toIndex >= 0 && toIndex < tracks.size()) {
            Track track = tracks.remove(fromIndex);
            tracks.add(toIndex, track);
        }
    }

    /**
     * Crea e restituisce un iteratore per la playlist.
     * Attualmente restituisce la modalità sequenziale predefinita.
     *
     * @return Il PlaylistIterator per scorrere i brani
     */
    public PlaylistIterator createIterator() {
        return new SequentialPlaylistIterator(getTracks());
    }
}

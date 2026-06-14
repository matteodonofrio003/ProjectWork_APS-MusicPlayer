package com.musicmanager.model.entities;

import java.util.ArrayList;
import java.util.List;

/**
 * Collezione ordinata di tracce identificata da un nome univoco.
 *
 * <p>Una playlist può essere <b>statica</b> — il contenuto cambia solo per
 * azione esplicita dell'utente — oppure <b>dinamica</b>, quando è governata da
 * un criterio di {@link VisualTag} (vedi {@link #getTagCriterion()} /
 * {@link #isDynamic()}): in tal caso rappresenta tutti e soli i brani marcati
 * con quel tag e il Model di coordinamento ({@code CatalogModelAdapter}) ne
 * mantiene aggiornata l'appartenenza.</p>
 *
 * <p>Le tracce sono condivise per istanza con il catalogo, così che le modifiche
 * ai metadati si riflettano ovunque la traccia sia presente.</p>
 */
public class Playlist implements TrackCollection {
    private final String name;
    private final List<Track> tracks;
    private int playCount = 0;

    /**
     * Criterio di appartenenza dinamica basato su un {@link VisualTag}.
     *
     * <p>Quando è {@code null} la playlist è <b>statica</b>: il suo contenuto
     * cambia solo per azione esplicita dell'utente. Quando è valorizzato la
     * playlist è <b>dinamica</b>: rappresenta tutti e soli i brani marcati con
     * quel tag, e il Model di coordinamento la mantiene sincronizzata
     * aggiungendo/rimuovendo le tracce man mano che il tag viene assegnato o
     * tolto (vedi {@code CatalogModelAdapter}).</p>
     */
    private VisualTag tagCriterion;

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

    /**
     * Restituisce il {@link VisualTag} che definisce l'appartenenza dinamica
     * della playlist, oppure {@code null} se la playlist è statica.
     *
     * @return il tag criterio, o {@code null} per le playlist statiche
     */
    public VisualTag getTagCriterion() {
        return tagCriterion;
    }

    /**
     * Imposta (o azzera) il criterio di appartenenza dinamica basato su tag.
     * Tipicamente invocato in fase di generazione automatica della playlist.
     *
     * @param tagCriterion il tag da usare come criterio, o {@code null} per
     *                     rendere la playlist statica
     */
    public void setTagCriterion(VisualTag tagCriterion) {
        this.tagCriterion = tagCriterion;
    }

    /**
     * Indica se la playlist è dinamica, ossia governata da un criterio di tag.
     *
     * @return {@code true} se esiste un tag criterio, {@code false} altrimenti
     */
    public boolean isDynamic() {
        return tagCriterion != null;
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

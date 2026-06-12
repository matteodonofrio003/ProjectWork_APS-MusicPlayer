package com.musicmanager.model;

import com.musicmanager.model.entities.Playlist;
import com.musicmanager.model.entities.Track;
import com.musicmanager.view.observers.PlaybackObserver;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

/**
 * Servizio di dominio responsabile per l'estrazione delle statistiche
 * e aggregazioni sui dati musicali, come la Top N delle tracce o delle playlist.
 * Agisce inoltre da Subject/Observer: si registra ai cambiamenti del modello
 * (riproduzioni completate, aggiunta di tracce) e notifica i propri observer
 * (la UI) quando c'è un aggiornamento alle statistiche.
 */
public class StatisticsService implements PlaybackObserver, CatalogObserver {

    private final CatalogModelAdapter modelAdapter;
    private final CopyOnWriteArrayList<StatisticsObserver> observers = new CopyOnWriteArrayList<>();

    /**
     * Costruisce il servizio di statistiche collegato al modello del catalogo.
     * 
     * @param modelAdapter l'adattatore del catalogo e playlist
     */
    public StatisticsService(CatalogModelAdapter modelAdapter) {
        this.modelAdapter = Objects.requireNonNull(modelAdapter, "CatalogModelAdapter non può essere null");
        
        // Si registra agli eventi del catalogo e della riproduzione
        this.modelAdapter.addObserver(this);
        this.modelAdapter.getPlaybackContext().addObserver(this);
    }

    /**
     * Registra un observer interessato agli aggiornamenti delle statistiche.
     * @param observer l'observer da aggiungere
     */
    public void addObserver(StatisticsObserver observer) {
        if (observer != null) {
            observers.addIfAbsent(observer);
        }
    }

    /**
     * Rimuove un observer precedentemente registrato.
     * @param observer l'observer da rimuovere
     */
    public void removeObserver(StatisticsObserver observer) {
        if (observer != null) {
            observers.remove(observer);
        }
    }

    /**
     * Notifica tutti gli observer registrati che c'è stato un aggiornamento.
     */
    private void notifyStatisticsObservers() {
        for (StatisticsObserver obs : observers) {
            obs.onStatisticsChanged();
        }
    }

    /**
     * Estrae la top N delle tracce più riprodotte dal catalogo.
     *
     * @param limit la dimensione massima della lista restituita
     * @return la lista delle N tracce più riprodotte
     */
    public List<Track> getTopTracks(int limit) {
        if (limit <= 0) {
            throw new IllegalArgumentException("Il limite deve essere maggiore di zero");
        }

        return modelAdapter.getAllTracks().stream()
                .sorted(Comparator.comparingInt(Track::getPlayCount).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }

    /**
     * Estrae la top N delle playlist più riprodotte.
     *
     * @param limit la dimensione massima della lista restituita
     * @return la lista delle N playlist più riprodotte
     */
    public List<Playlist> getTopPlaylists(int limit) {
        if (limit <= 0) {
            throw new IllegalArgumentException("Il limite deve essere maggiore di zero");
        }

        return modelAdapter.getAllPlaylistNames().stream()
                .map(modelAdapter::getPlaylistByName)
                .filter(Objects::nonNull)
                .sorted(Comparator.comparingInt(Playlist::getPlayCount).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }

    // --- Implementazione di PlaybackObserver ---

    @Override
    public void update(Track track, int time) {
        // Ignorato: gli aggiornamenti secondo per secondo non cambiano le statistiche top N
    }

    @Override
    public void onTrackCompleted(Track track) {
        // Una traccia ha completato l'ascolto, i playCount sono cambiati
        notifyStatisticsObservers();
    }

    // --- Implementazione di CatalogObserver ---

    @Override
    public void onCatalogUpdated(List<Track> snapshot) {
        // Una traccia è stata rimossa, aggiunta o aggiornata. Potrebbe influenzare la top N.
        notifyStatisticsObservers();
    }
}

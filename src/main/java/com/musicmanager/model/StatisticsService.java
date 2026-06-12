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
 * e aggregazioni sui dati musicali, come la Top N delle tracce o delle
 * playlist.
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
     * 
     * @param observer l'observer da aggiungere
     */
    public void addObserver(StatisticsObserver observer) {
        if (observer != null) {
            observers.addIfAbsent(observer);
        }
    }

    /**
     * Rimuove un observer precedentemente registrato.
     * 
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
     * Estrae i brani più riprodotti basandosi su una soglia statistica dinamica.
     * Vengono selezionati gli elementi il cui conteggio di riproduzione è maggiore
     * di μ + σ.
     *
     * @return la lista dei brani "top"
     */
    public List<Track> getTopTracks() {
        List<Track> allTracks = modelAdapter.getAllTracks();
        int n = allTracks.size();

        double mean = allTracks.stream()
                .mapToInt(Track::getPlayCount)
                .average()
                .orElse(0.0);

        double variance = allTracks.stream()
                .mapToDouble(t -> Math.pow(t.getPlayCount() - mean, 2))
                .average()
                .orElse(0.0);
        double stdDev = Math.sqrt(variance);

        double threshold = mean + stdDev;

        List<Track> topTracks = allTracks.stream()
                .filter(t -> t.getPlayCount() > threshold)
                .sorted(Comparator.comparingInt(Track::getPlayCount).reversed())
                .collect(Collectors.toList());

        if (topTracks.isEmpty()) {
            List<Track> fallback = allTracks.stream()
                    .filter(t -> t.getPlayCount() > 0)
                    .sorted(Comparator.comparingInt(Track::getPlayCount).reversed())
                    .limit(3)
                    .collect(Collectors.toList());
            if (!fallback.isEmpty()) {
                return fallback;
            }
            return allTracks.stream()
                    .sorted(Comparator.comparingInt(Track::getPlayCount).reversed())
                    .limit(3)
                    .collect(Collectors.toList());
        }

        return topTracks;
    }

    /**
     * Estrae le playlist più riprodotte basandosi su una soglia statistica
     * dinamica.
     * Vengono selezionati gli elementi il cui conteggio di riproduzione è maggiore
     * di μ + σ.
     *
     * @return la lista delle playlist "top"
     */
    public List<Playlist> getTopPlaylists() {
        List<Playlist> allPlaylists = modelAdapter.getAllPlaylistNames().stream()
                .map(modelAdapter::getPlaylistByName)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        int n = allPlaylists.size();

        double mean = allPlaylists.stream()
                .mapToInt(Playlist::getPlayCount)
                .average()
                .orElse(0.0);

        double variance = allPlaylists.stream()
                .mapToDouble(p -> Math.pow(p.getPlayCount() - mean, 2))
                .average()
                .orElse(0.0);
        double stdDev = Math.sqrt(variance);

        double threshold = mean + stdDev;

        List<Playlist> topPlaylists = allPlaylists.stream()
                .filter(p -> p.getPlayCount() > threshold)
                .sorted(Comparator.comparingInt(Playlist::getPlayCount).reversed())
                .collect(Collectors.toList());

        if (topPlaylists.isEmpty()) {
            List<Playlist> fallback = allPlaylists.stream()
                    .filter(p -> p.getPlayCount() > 0)
                    .sorted(Comparator.comparingInt(Playlist::getPlayCount).reversed())
                    .limit(3)
                    .collect(Collectors.toList());
            if (!fallback.isEmpty()) {
                return fallback;
            }
            return allPlaylists.stream()
                    .sorted(Comparator.comparingInt(Playlist::getPlayCount).reversed())
                    .limit(3)
                    .collect(Collectors.toList());
        }

        return topPlaylists;
    }

    // --- Implementazione di PlaybackObserver ---

    @Override
    public void update(Track track, int time) {
        // Ignorato: gli aggiornamenti secondo per secondo non cambiano le statistiche
        // top N
    }

    @Override
    public void onTrackCompleted(Track track) {
        // Una traccia ha completato l'ascolto, i playCount sono cambiati
        notifyStatisticsObservers();
    }

    @Override
    public void onPlaylistPlayed(Playlist playlist) {
        // Una playlist è stata riprodotta, il suo playCount è aumentato
        notifyStatisticsObservers();
    }

    // --- Implementazione di CatalogObserver ---

    @Override
    public void onCatalogUpdated(List<Track> snapshot) {
        // Una traccia è stata rimossa, aggiunta o aggiornata. Potrebbe influenzare la
        // top N.
        notifyStatisticsObservers();
    }
}

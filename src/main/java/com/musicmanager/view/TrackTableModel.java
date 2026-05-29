    package com.musicmanager.view;

import com.musicmanager.model.entities.ITrack;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * {@link javax.swing.table.TableModel} personalizzato e di sola lettura
 * per la visualizzazione delle tracce musicali in una {@code JTable}.
 *
 * <p>Questa classe gestisce il dataset delle tracce come una lista
 * immutabile interna, aggiornata in blocco dal Controller tramite
 * {@link #setTracks(List)}. Ogni cella è read-only
 * ({@link #isCellEditable(int, int)} restituisce sempre {@code false}).</p>
 *
 * <p>La durata viene formattata nel formato {@code mm:ss} nella cella
 * corrispondente, mantenendo la logica di presentazione all'interno
 * del TableModel e fuori dalla View.</p>
 *
 * @version 1.0.0
 * @since Sprint 1 — US-02
 * @see TrackTableConstants
 */
public class TrackTableModel extends AbstractTableModel {

    private static final long serialVersionUID = 1L;

    /** Numero di secondi in un minuto, usato per la formattazione della durata. */
    private static final int SECONDS_PER_MINUTE = 60;

    /** Formato stringa per la durata in mm:ss. */
    private static final String DURATION_FORMAT = "%d:%02d";

    /** Dataset corrente delle tracce — mai {@code null}. */
    private List<ITrack> tracks;

    /**
     * Crea un nuovo {@code TrackTableModel} con un dataset vuoto.
     */
    public TrackTableModel() {
        this.tracks = Collections.emptyList();
    }

    /**
     * Sostituisce l'intero dataset delle tracce e notifica la {@code JTable}
     * perché si aggiorni.
     *
     * <p>Viene effettuata una copia difensiva della lista ricevuta
     * per garantire l'immutabilità interna.</p>
     *
     * @param tracks la nuova lista di tracce; se {@code null} viene
     *               trattata come lista vuota
     */
    public void setTracks(List<ITrack> tracks) {
        this.tracks = (tracks == null)
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(tracks));
        fireTableDataChanged();
    }

    /**
     * Restituisce la traccia alla riga specificata.
     *
     * @param rowIndex l'indice di riga (0-based)
     * @return la {@link ITrack} corrispondente
     * @throws IndexOutOfBoundsException se {@code rowIndex} è fuori range
     */
    public ITrack getTrackAt(int rowIndex) {
        return tracks.get(rowIndex);
    }

    // =========================================================================
    // Implementazione AbstractTableModel
    // =========================================================================

    /**
     * {@inheritDoc}
     */
    @Override
    public int getRowCount() {
        return tracks.size();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getColumnCount() {
        return TrackTableConstants.COLUMN_COUNT;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getColumnName(int column) {
        return TrackTableConstants.COLUMN_NAMES[column];
    }

    /**
     * {@inheritDoc}
     *
     * <p>Restituisce il tipo di classe appropriato per ciascuna colonna,
     * consentendo alla {@code JTable} di applicare renderer e comparator
     * corretti.</p>
     */
    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return switch (columnIndex) {
            case TrackTableConstants.COL_INDEX_TITLE,
                 TrackTableConstants.COL_INDEX_ARTIST,
                 TrackTableConstants.COL_INDEX_DURATION,
                 TrackTableConstants.COL_INDEX_GENRE -> String.class;
            case TrackTableConstants.COL_INDEX_YEAR -> Integer.class;
            default -> Object.class;
        };
    }

    /**
     * {@inheritDoc}
     *
     * <p>La tabella è di sola lettura: restituisce sempre {@code false}.</p>
     */
    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return false;
    }

    /**
     * {@inheritDoc}
     *
     * <p>La durata viene formattata automaticamente nel formato {@code mm:ss}.</p>
     */
    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        ITrack track = tracks.get(rowIndex);

        return switch (columnIndex) {
            case TrackTableConstants.COL_INDEX_TITLE -> track.getTitle();
            case TrackTableConstants.COL_INDEX_ARTIST -> track.getArtist();
            case TrackTableConstants.COL_INDEX_DURATION -> formatDuration(track.getDurationSeconds());
            case TrackTableConstants.COL_INDEX_GENRE -> track.getGenre();
            case TrackTableConstants.COL_INDEX_YEAR -> track.getReleaseYear();
            default -> null;
        };
    }

    // =========================================================================
    // Metodi privati
    // =========================================================================

    /**
     * Converte una durata espressa in secondi nel formato leggibile {@code mm:ss}.
     *
     * @param totalSeconds la durata totale in secondi
     * @return la stringa formattata (es. "3:45" per 225 secondi)
     */
    private static String formatDuration(int totalSeconds) {
        int minutes = totalSeconds / SECONDS_PER_MINUTE;
        int seconds = totalSeconds % SECONDS_PER_MINUTE;
        return String.format(DURATION_FORMAT, minutes, seconds);
    }
}

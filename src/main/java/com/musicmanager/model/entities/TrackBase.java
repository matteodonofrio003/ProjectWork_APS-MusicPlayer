package com.musicmanager.model.entities;

import java.time.Year;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * Classe astratta base che implementa l'interfaccia Track.
 * Contiene la validazione rigorosa degli attributi della traccia.
 */
public abstract class TrackBase implements Track {
    private String title;
    private String author;
    private int duration;
    private String genre;
    private int year;
    private int playCount = 0;

    /**
     * Insieme dei tag visivi associati alla traccia.
     *
     * <p>Implementato con {@link EnumSet} per garantire l'unicità dei valori e
     * massimizzare le performance (rappresentazione interna a bit vector).
     * Il riferimento è {@code final}: la collezione viene inizializzata vuota
     * alla creazione della traccia e le mutazioni ({@link #addTag(VisualTag)} /
     * {@link #removeTag(VisualTag)}) avvengono sempre sul medesimo insieme,
     * mai tramite riassegnazione.</p>
     */
    private final EnumSet<VisualTag> tags = EnumSet.noneOf(VisualTag.class);

    public TrackBase(String title, String author, int duration, String genre, int year) {
        validateAttributes(title, author, duration, genre, year);
        this.title = title;
        this.author = author;
        this.duration = duration;
        this.genre = genre;
        this.year = year;
    }

    /**
     * Valida i parametri in input lanciando eccezioni in caso di dati non validi.
     */
    private void validateAttributes(String title, String author, int duration, String genre, int year) {
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Il titolo non può essere vuoto o nullo");
        }
        if (author == null || author.trim().isEmpty()) {
            throw new IllegalArgumentException("L'autore non può essere vuoto o nullo");
        }
        if (genre == null || genre.trim().isEmpty()) {
            throw new IllegalArgumentException("Il genere non può essere vuoto o nullo");
        }
        if (duration <= 0) {
            throw new IllegalArgumentException("La durata deve essere strettamente positiva");
        }
        int currentYear = Year.now().getValue();
        if (year <= 1800 || year > currentYear) {
            throw new IllegalArgumentException("L'anno di pubblicazione deve essere compreso tra 1800 e " + currentYear);
        }
    }

    @Override
    public String getTitle() {
        return title;
    }

    @Override
    public String getAuthor() {
        return author;
    }

    @Override
    public int getDuration() {
        return duration;
    }

    @Override
    public String getGenre() {
        return genre;
    }

    @Override
    public int getYear() {
        return year;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Restituisce una vista non modificabile dell'insieme interno tramite
     * {@link Collections#unmodifiableSet(Set)}: i chiamanti possono consultare
     * i tag ma non alterarli, salvaguardando l'incapsulamento del Model.</p>
     *
     * @return insieme non modificabile dei {@link VisualTag} della traccia
     *         (vuoto se nessun tag è associato)
     */
    @Override
    public Set<VisualTag> getTags() {
        return Collections.unmodifiableSet(tags);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Delega a {@link EnumSet#add(Object)}, che restituisce {@code true}
     * solo quando l'insieme viene effettivamente modificato: il valore di
     * ritorno costituisce quindi il segnale di "stato cambiato" su cui il Model
     * di coordinamento basa l'eventuale notifica agli observer. L'entità resta
     * volutamente ignara di View e listener (separazione MVC).</p>
     *
     * @param tag il tag da aggiungere; non può essere {@code null}
     * @return {@code true} se il tag è stato aggiunto, {@code false} se già presente
     * @throws IllegalArgumentException se {@code tag} è {@code null}
     */
    @Override
    public boolean addTag(VisualTag tag) {
        if (tag == null) {
            throw new IllegalArgumentException("Il tag da aggiungere non può essere null");
        }
        return tags.add(tag);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Delega a {@link EnumSet#remove(Object)}, che restituisce {@code true}
     * solo quando il tag era presente ed è stato rimosso: come per
     * {@link #addTag(VisualTag)}, il valore di ritorno è il segnale di "stato
     * cambiato" che abilita l'eventuale notifica agli observer a monte.</p>
     *
     * @param tag il tag da rimuovere; non può essere {@code null}
     * @return {@code true} se il tag è stato rimosso, {@code false} se non presente
     * @throws IllegalArgumentException se {@code tag} è {@code null}
     */
    @Override
    public boolean removeTag(VisualTag tag) {
        if (tag == null) {
            throw new IllegalArgumentException("Il tag da rimuovere non può essere null");
        }
        return tags.remove(tag);
    }

    @Override
    public int getPlayCount() {
        return playCount;
    }

    @Override
    public void incrementPlayCount() {
        this.playCount++;
    }

    @Override
    public void updateMetadata(String title, String author, int duration, String genre, int year) {
        validateAttributes(title, author, duration, genre, year);
        this.title = title;
        this.author = author;
        this.duration = duration;
        this.genre = genre;
        this.year = year;
        onMetadataUpdated();
    }

    /**
     * Hook invocato dopo l'aggiornamento dei metadati.
     * Consente alle sottoclassi (come ProxyTrack) di invalidare lo stato o 
     * ri-sincronizzare i componenti interni.
     */
    protected void onMetadataUpdated() {
        // Nessuna azione di default
    }

    /**
     * Confronta due tracce basandosi su titolo e autore (case-insensitive).
     * Utilizzato per identificare i duplicati nelle playlist.
     *
     * @param obj l'oggetto da confrontare
     * @return true se titolo e autore coincidono (case-insensitive)
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || !(obj instanceof Track)) return false;
        
        Track other = (Track) obj;
        return this.getTitle().equalsIgnoreCase(other.getTitle()) &&
               this.getAuthor().equalsIgnoreCase(other.getAuthor());
    }

    /**
     * Calcola l'hash code basandosi su titolo e autore (case-insensitive).
     * Coerente con equals() per l'uso in collection come HashSet.
     *
     * @return hash code della traccia
     */
    @Override
    public int hashCode() {
        return (this.getTitle().toLowerCase() + "|" + this.getAuthor().toLowerCase()).hashCode();
    }

}

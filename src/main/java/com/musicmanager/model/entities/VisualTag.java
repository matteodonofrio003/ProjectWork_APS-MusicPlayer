package com.musicmanager.model.entities;

/**
 * Tag visivi associabili a una {@link Track} per evidenziarne caratteristiche
 * salienti (preferenza dell'utente, contenuto esplicito, nuova uscita).
 *
 * <p>Appartiene esclusivamente al layer Model: rappresenta un attributo di
 * dominio della traccia e non introduce alcuna dipendenza verso View o
 * Controller. L'eventuale resa grafica (icone, colori) è responsabilità della
 * View, che interpreta questi valori senza che l'enum ne sia a conoscenza.</p>
 *
 * <p>Essendo un'enumerazione, ogni costante è un singleton: questo garantisce
 * unicità per valore e ne consente l'impiego efficiente in un
 * {@link java.util.EnumSet} all'interno di {@link TrackBase}.</p>
 */
public enum VisualTag {

    /** La traccia è marcata come preferita dall'utente. */
    FAVORITE,

    /** La traccia contiene contenuti espliciti. */
    EXPLICIT,

    /** La traccia è una nuova uscita. */
    NEW_RELEASE;
}

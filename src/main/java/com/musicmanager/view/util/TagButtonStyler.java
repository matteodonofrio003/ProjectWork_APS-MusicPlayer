package com.musicmanager.view.util;

import com.musicmanager.model.entities.VisualTag;

import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;

/**
 * Utility di View per la resa grafica dei pulsanti-tag ({@link VisualTag}),
 * condivisa tra il catalogo e le playlist per evitare duplicazioni (DRY).
 *
 * <p>Centralizza il glifo, l'etichetta descrittiva e lo stile acceso/spento dei
 * pulsanti toggle dei tag. Appartiene al layer View: traduce un valore di
 * dominio ({@link VisualTag}) nella sua rappresentazione grafica, mantenendo il
 * Model totalmente ignaro di colori e icone.</p>
 */
public final class TagButtonStyler {

    /** Stile comune (dimensioni/forma) a prescindere dallo stato del pulsante. */
    private static final String BASE_STYLE =
            "-fx-font-size: 12; "
            + "-fx-font-weight: bold; "
            + "-fx-cursor: hand; "
            + "-fx-alignment: center; "
            + "-fx-min-width: 30; -fx-max-width: 30; "
            + "-fx-min-height: 26; -fx-max-height: 26; "
            + "-fx-padding: 0; "
            + "-fx-background-radius: 6; ";

    private TagButtonStyler() {
        // Utility class: nessuna istanza.
    }

    /**
     * Glifo compatto mostrato sul pulsante-tag.
     *
     * <p>Si usano simboli testuali (non color-emoji) così che il colore del
     * glifo segua {@code -fx-text-fill}, mantenendo il contrasto sia nello stato
     * acceso sia in quello spento.</p>
     *
     * @param tag il tag da rappresentare
     * @return il glifo del pulsante
     */
    public static String glyph(VisualTag tag) {
        return switch (tag) {
            case FAVORITE -> "♥";
            case EXPLICIT -> "E";
            case NEW_RELEASE -> "N";
        };
    }

    /**
     * Etichetta descrittiva del tag (usata per tooltip e voci di menu).
     *
     * @param tag il tag da rappresentare
     * @return l'etichetta descrittiva
     */
    public static String label(VisualTag tag) {
        return switch (tag) {
            case FAVORITE -> "❤  Preferito";
            case EXPLICIT -> "🅴  Explicit";
            case NEW_RELEASE -> "🆕  Nuova uscita";
        };
    }

    /**
     * Applica lo stile a un pulsante-tag in base allo stato di selezione e gli
     * assegna (una sola volta) un tooltip descrittivo.
     *
     * <p>Se il tag è presente sulla traccia il pulsante assume il colore
     * caratteristico del tag (rosa pesca / nero / arancione); altrimenti resta
     * in uno stato neutro grigio.</p>
     *
     * @param button   il pulsante da stilizzare
     * @param tag      il tag rappresentato dal pulsante
     * @param selected {@code true} se la traccia possiede il tag
     */
    public static void apply(Button button, VisualTag tag, boolean selected) {
        if (selected) {
            button.setStyle(BASE_STYLE
                    + "-fx-background-color: " + selectedColor(tag) + "; "
                    + "-fx-text-fill: " + selectedTextColor(tag) + ";");
        } else {
            // Stato "spento": grigio scuro coerente con la palette dark.
            button.setStyle(BASE_STYLE
                    + "-fx-background-color: #5A5C5E; "
                    + "-fx-text-fill: #8A8C8E;");
        }
        if (button.getTooltip() == null) {
            button.setTooltip(new Tooltip(label(tag)));
        }
    }

    /**
     * Colore di sfondo del pulsante quando il tag è attivo.
     *
     * @param tag il tag
     * @return il colore esadecimale corrispondente
     */
    private static String selectedColor(VisualTag tag) {
        return switch (tag) {
            case FAVORITE -> "#CC5A72";    // Blush Rose
            case EXPLICIT -> "#494A4C";    // Surface (dark)
            case NEW_RELEASE -> "#15B097"; // Ocean Mist
        };
    }

    /**
     * Colore del testo/icona quando il tag è attivo, scelto per il contrasto
     * sullo sfondo caratteristico del tag.
     *
     * @param tag il tag
     * @return il colore esadecimale del testo
     */
    private static String selectedTextColor(VisualTag tag) {
        return switch (tag) {
            case FAVORITE -> "#414244";    // Gunmetal su Blush Rose
            case EXPLICIT -> "#F8F6F0";    // Porcelain su Surface
            case NEW_RELEASE -> "#414244"; // Gunmetal su Ocean Mist
        };
    }
}

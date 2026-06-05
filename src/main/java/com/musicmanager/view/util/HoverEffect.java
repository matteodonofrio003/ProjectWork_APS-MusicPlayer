package com.musicmanager.view.util;

import javafx.scene.control.Button;

/**
 * Utility per applicare un effetto hover a un pulsante senza l'accumulo
 * di dichiarazioni CSS che si verifica concatenando ripetutamente le
 * stringhe di stile.
 *
 * <p>L'effetto cattura lo stile corrente del pulsante come "stile base"
 * e lo riapplica integralmente ad ogni evento di mouse, sostituendo
 * (e non aggiungendo) la dichiarazione {@code -fx-background-color}.</p>
 */
public final class HoverEffect {

    private HoverEffect() {
        // utility class — non istanziabile
    }

    /**
     * Applica un effetto hover che scambia il colore di sfondo del pulsante
     * fra {@code defaultBg} e {@code hoverBg} a seconda dello stato del mouse.
     *
     * @param button    il pulsante a cui applicare l'effetto
     * @param defaultBg colore di sfondo a riposo (es. "#3d5a99")
     * @param hoverBg   colore di sfondo durante l'hover (es. "#2c447a")
     */
    public static void apply(Button button, String defaultBg, String hoverBg) {
        final String baseStyle = button.getStyle();
        button.setStyle(baseStyle + " -fx-background-color: " + defaultBg + ";");
        button.setOnMouseEntered(e -> button.setStyle(baseStyle + " -fx-background-color: " + hoverBg + ";"));
        button.setOnMouseExited(e -> button.setStyle(baseStyle + " -fx-background-color: " + defaultBg + ";"));
    }
}

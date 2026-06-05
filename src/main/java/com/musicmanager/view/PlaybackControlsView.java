package com.musicmanager.view;

import java.util.Objects;

import javafx.scene.control.Button;
import javafx.scene.layout.HBox;

/**
 * Implementazione JavaFX della {@link PlaybackView}: barra dei controlli di
 * riproduzione che espone la selezione della modalità Sequenziale.
 *
 * <p><strong>Passive View:</strong> non mantiene stato applicativo e non
 * contiene logica di selezione. Si limita a tradurre l'evento grafico (il click
 * sul pulsante) nell'invocazione del {@link Runnable} registrato dal
 * Controller, senza sapere quale strategia verrà applicata (nessun riferimento
 * al package {@code model.playback}).</p>
 *
 * <p>La barra è predisposta per ospitare in futuro ulteriori controlli di
 * modalità (Shuffle, Loop — US-14/US-15) seguendo lo stesso schema, senza
 * modificare il contratto della {@link PlaybackView}.</p>
 *
 * @see PlaybackView
 */
public class PlaybackControlsView extends HBox implements PlaybackView {

    /** Spaziatura tra i controlli della barra di riproduzione. */
    private static final double CONTROLS_SPACING = 10.0;

    /** Etichetta del controllo di selezione della modalità sequenziale. */
    private static final String SEQUENTIAL_MODE_LABEL = "Sequenziale";

    private final Button sequentialModeButton;

    /**
     * Costruisce la barra dei controlli di riproduzione con il pulsante per la
     * modalità Sequenziale.
     */
    public PlaybackControlsView() {
        super(CONTROLS_SPACING);
        this.sequentialModeButton = new Button(SEQUENTIAL_MODE_LABEL);
        getChildren().add(sequentialModeButton);
    }

    @Override
    public void addSequentialModeListener(Runnable action) {
        Objects.requireNonNull(action, "L'azione per la modalità sequenziale non può essere null");
        // La View inoltra soltanto l'evento: nessuna elaborazione locale.
        sequentialModeButton.setOnAction(event -> action.run());
    }
}

package com.musicmanager.view;

import java.util.Objects;

import javafx.scene.control.Button;
import javafx.scene.layout.HBox;

/**
 * Implementazione JavaFX della {@link PlaybackView}: barra dei controlli di
 * riproduzione che espone la selezione delle modalità Sequenziale e Shuffle.
 *
 * <p><strong>Passive View:</strong> non mantiene stato applicativo e non
 * contiene logica di selezione. Si limita a tradurre l'evento grafico (il click
 * sul pulsante) nell'invocazione del {@link Runnable} registrato dal
 * Controller, senza sapere quale strategia verrà applicata (nessun riferimento
 * al package {@code model.playback}).</p>
 *
 * <p>La barra è predisposta per ospitare in futuro ulteriori controlli di
 * modalità (Loop — US-15) seguendo lo stesso schema, senza modificare il
 * contratto della {@link PlaybackView}.</p>
 *
 * @see PlaybackView
 */
public class PlaybackControlsView extends HBox implements PlaybackView {

    /** Spaziatura tra i controlli della barra di riproduzione. */
    private static final double CONTROLS_SPACING = 10.0;

    /** Etichetta del controllo di selezione della modalità sequenziale. */
    private static final String SEQUENTIAL_MODE_LABEL = "Sequenziale";

    /** Etichetta del controllo di selezione della modalità Shuffle. */
    private static final String SHUFFLE_MODE_LABEL = "Shuffle";

    private final Button sequentialModeButton;
    private final Button shuffleModeButton;

    /**
     * Costruisce la barra dei controlli di riproduzione con i pulsanti per le
     * modalità Sequenziale e Shuffle.
     */
    public PlaybackControlsView() {
        super(CONTROLS_SPACING);
        this.sequentialModeButton = new Button(SEQUENTIAL_MODE_LABEL);
        this.shuffleModeButton = new Button(SHUFFLE_MODE_LABEL);
        getChildren().addAll(sequentialModeButton, shuffleModeButton);
    }

    @Override
    public void addSequentialModeListener(Runnable action) {
        Objects.requireNonNull(action, "L'azione per la modalità sequenziale non può essere null");
        // La View inoltra soltanto l'evento: nessuna elaborazione locale.
        sequentialModeButton.setOnAction(event -> action.run());
    }

    @Override
    public void addShuffleModeListener(Runnable action) {
        Objects.requireNonNull(action, "L'azione per la modalità Shuffle non può essere null");
        // La View inoltra soltanto l'evento: nessuna elaborazione locale.
        shuffleModeButton.setOnAction(event -> action.run());
    }
}

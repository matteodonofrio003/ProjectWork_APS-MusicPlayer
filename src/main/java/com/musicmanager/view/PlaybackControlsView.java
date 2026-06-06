package com.musicmanager.view;

import java.util.Objects;

import com.musicmanager.model.playback.PlaybackMode;

import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;

/**
 * Implementazione JavaFX della {@link PlaybackView}: barra dei controlli di
 * riproduzione che espone la selezione delle modalità Sequenziale, Shuffle e
 * Loop (US-15).
 *
 * <p><strong>Passive View:</strong> non mantiene <em>alcuno</em> stato
 * applicativo (nessun flag di loop o booleano di modalità) e non contiene logica
 * di selezione. Per gli eventi utente si limita a tradurre il click nel
 * {@link Runnable} registrato dal Controller; per il feedback di stato agisce da
 * <em>Observer</em> ({@link #onPlaybackModeChanged(PlaybackMode)}) e si limita a
 * <strong>riflettere visivamente</strong> la modalità spinta dal Model, senza
 * memorizzarla. La singola fonte di verità sulla modalità resta il Model.</p>
 *
 * @see PlaybackView
 * @see PlaybackMode
 */
public class PlaybackControlsView extends HBox implements PlaybackView {

    /** Spaziatura tra i controlli della barra di riproduzione. */
    private static final double CONTROLS_SPACING = 10.0;

    /** Etichetta del controllo di selezione della modalità sequenziale. */
    private static final String SEQUENTIAL_MODE_LABEL = "Sequenziale";

    /** Etichetta del controllo di selezione della modalità Shuffle. */
    private static final String SHUFFLE_MODE_LABEL = "Shuffle";

    /** Etichetta del pulsante Loop quando il ciclo è disattivato. */
    private static final String LOOP_OFF_LABEL = "🔁 Loop";

    /** Etichetta del pulsante Loop in modalità ripetizione dell'intera coda. */
    private static final String LOOP_QUEUE_LABEL = "🔁 Loop coda";

    /** Etichetta del pulsante Loop in modalità ripetizione della singola traccia. */
    private static final String LOOP_TRACK_LABEL = "🔂 Loop traccia";

    /** Stile dei pulsanti quando la modalità è attiva (evidenziato). */
    private static final String ACTIVE_MODE_STYLE = "-fx-background-color: #3498db; -fx-text-fill: white;";

    /** Stile dei pulsanti quando la modalità è inattiva (aspetto di default). */
    private static final String INACTIVE_MODE_STYLE = "";

    private final Button sequentialModeButton;
    private final Button shuffleModeButton;
    private final Button loopModeButton;

    /**
     * Costruisce la barra dei controlli di riproduzione con i pulsanti per le
     * modalità Sequenziale, Shuffle e Loop. Il pulsante Sequenziale è
     * inizialmente evidenziato perché SEQUENTIAL è la modalità di default.
     */
    public PlaybackControlsView() {
        super(CONTROLS_SPACING);
        this.sequentialModeButton = new Button(SEQUENTIAL_MODE_LABEL);
        this.shuffleModeButton = new Button(SHUFFLE_MODE_LABEL);
        this.loopModeButton = new Button(LOOP_OFF_LABEL);
        // Di default, la modalità sequenziale è attiva
        sequentialModeButton.setStyle(ACTIVE_MODE_STYLE);
        getChildren().addAll(sequentialModeButton, shuffleModeButton, loopModeButton);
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

    @Override
    public void addLoopModeListener(Runnable action) {
        Objects.requireNonNull(action, "L'azione per la modalità Loop non può essere null");
        // La View inoltra soltanto l'evento: la logica del toggle è nel Controller.
        loopModeButton.setOnAction(event -> action.run());
    }

    /**
     * {@inheritDoc}
     *
     * <p>Callback dell'Observer: aggiorna passivamente l'aspetto di tutti i
     * pulsanti (Sequenziale, Shuffle, Loop) per riflettere la modalità ricevuta
     * dal Model. Non viene memorizzato alcuno stato locale; l'aggiornamento è
     * instradato sul thread JavaFX via {@link Platform#runLater(Runnable)} per
     * essere sicuro anche se la notifica provenisse da un thread non grafico.</p>
     */
    @Override
    public void onPlaybackModeChanged(PlaybackMode mode) {
        Platform.runLater(() -> {
            renderSequentialButton(mode);
            renderShuffleButton(mode);
            renderLoopButton(mode);
        });
    }

    /**
     * Aggiorna l'aspetto del pulsante Sequenziale in base alla modalità attiva.
     * Il pulsante è evidenziato quando la modalità è SEQUENTIAL.
     *
     * @param mode modalità di riproduzione attiva spinta dal Model
     */
    private void renderSequentialButton(PlaybackMode mode) {
        if (mode == PlaybackMode.SEQUENTIAL) {
            sequentialModeButton.setStyle(ACTIVE_MODE_STYLE);
        } else {
            sequentialModeButton.setStyle(INACTIVE_MODE_STYLE);
        }
    }

    /**
     * Aggiorna l'aspetto del pulsante Shuffle in base alla modalità attiva.
     * Il pulsante è evidenziato quando la modalità è SHUFFLE.
     *
     * @param mode modalità di riproduzione attiva spinta dal Model
     */
    private void renderShuffleButton(PlaybackMode mode) {
        if (mode == PlaybackMode.SHUFFLE) {
            shuffleModeButton.setStyle(ACTIVE_MODE_STYLE);
        } else {
            shuffleModeButton.setStyle(INACTIVE_MODE_STYLE);
        }
    }

    /**
     * Traduce la modalità attiva nell'aspetto del pulsante Loop (etichetta e
     * stile). Il pulsante è "acceso" quando è attivo il loop sull'intera coda,
     * "spento" per Sequenziale e Shuffle. Se il loop sulla singola traccia è
     * attivo (attivato dalla colonna Azioni della tabella), il pulsante viene
     * mostrato con etichetta informativa ma senza alterare lo stato del toggle.
     *
     * @param mode modalità di riproduzione attiva spinta dal Model
     */
    private void renderLoopButton(PlaybackMode mode) {
        switch (mode) {
            case LOOP_ENTIRE_QUEUE -> {
                loopModeButton.setText(LOOP_QUEUE_LABEL);
                loopModeButton.setStyle(ACTIVE_MODE_STYLE);
            }
            case LOOP_SINGLE_TRACK -> {
                loopModeButton.setText(LOOP_TRACK_LABEL);
                loopModeButton.setStyle(ACTIVE_MODE_STYLE);
            }
            case SEQUENTIAL, SHUFFLE -> {
                loopModeButton.setText(LOOP_OFF_LABEL);
                loopModeButton.setStyle(INACTIVE_MODE_STYLE);
            }
        }
    }
}

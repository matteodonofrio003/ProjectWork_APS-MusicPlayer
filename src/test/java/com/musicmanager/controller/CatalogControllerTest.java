package com.musicmanager.controller;

import com.musicmanager.model.ICatalogModel;
import com.musicmanager.model.entities.ITrack;
import com.musicmanager.model.entities.ProxyTrack;
import com.musicmanager.view.TrackCatalogView;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.awt.event.ActionListener;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Test suite per {@link CatalogController}.
 *
 * <p>Verifica il corretto transito dei dati dal Model alla View,
 * la registrazione e de-registrazione dell'Observer, e i boundary
 * cases (lista vuota). Utilizza Mockito per il mocking delle
 * dipendenze.</p>
 *
 * <p>Tutti i test sono strutturati secondo il pattern AAA
 * (Arrange-Act-Assert).</p>
 *
 * @version 1.0.0
 * @since Sprint 1 — US-02
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CatalogController Test Suite")
class CatalogControllerTest {

    @Mock
    private ICatalogModel mockModel;

    @Mock
    private TrackCatalogView mockView;

    @Mock
    private UserConfirmation mockConfirmation;

    private CatalogController controller;

    // Test dati di esempio

    /**
     * Dataset di test con tracce note, usato per verifiche deterministiche.
     *
     * <p>Usa l'entità reale {@link ProxyTrack} (che implementa {@link ITrack}
     * tramite la catena {@code TrackBase → Track → ITrack}); il path del file
     * è {@code null} poiché i test non innescano la riproduzione lazy.</p>
     */
    private static final List<ITrack> SAMPLE_TRACKS = List.of(
            new ProxyTrack("Bohemian Rhapsody", "Queen", 354, "Rock", 1975, null),
            new ProxyTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982, null),
            new ProxyTrack("Smells Like Teen Spirit", "Nirvana", 301, "Grunge", 1991, null)
    );

    // =========================================================================
    // Constructor tests
    // =========================================================================

    @Nested
    @DisplayName("Constructor")
    class ConstructorTests {

        @Test
        @DisplayName("dovrebbe registrare la View come observer del Model")
        void constructor_shouldRegisterViewAsObserver() {
            // Act
            controller = new CatalogController(mockModel, mockView);

            // Assert
            verify(mockModel).addObserver(mockView);
        }

        @Test
        @DisplayName("dovrebbe lanciare NullPointerException se il Model è null")
        void constructor_shouldThrowIfModelIsNull() {
            // Act & Assert
            assertThrows(NullPointerException.class,
                    () -> new CatalogController(null, mockView));
        }

        @Test
        @DisplayName("dovrebbe lanciare NullPointerException se la View è null")
        void constructor_shouldThrowIfViewIsNull() {
            // Act & Assert
            assertThrows(NullPointerException.class,
                    () -> new CatalogController(mockModel, null));
        }
    }

    // loadCatalog tests

    @Nested
    @DisplayName("loadCatalog()")
    class LoadCatalogTests {

        @BeforeEach
        void setUp() {
            controller = new CatalogController(mockModel, mockView);
        }

        @Test
        @DisplayName("dovrebbe passare le tracce dal Model alla View")
        void loadCatalog_shouldPassTracksFromModelToView() {
            // Arrange
            when(mockModel.getAllTracks()).thenReturn(SAMPLE_TRACKS);

            // Act
            controller.loadCatalog();

            // Assert
            verify(mockModel).getAllTracks();
            verify(mockView).displayTracks(SAMPLE_TRACKS);
        }

        @Test
        @DisplayName("dovrebbe passare una lista vuota se il catalogo è vuoto")
        void loadCatalog_withEmptyList_shouldPassEmptyListToView() {
            // Arrange
            List<ITrack> emptyList = Collections.emptyList();
            when(mockModel.getAllTracks()).thenReturn(emptyList);

            // Act
            controller.loadCatalog();

            // Assert
            verify(mockModel).getAllTracks();
            verify(mockView).displayTracks(emptyList);
        }

        @Test
        @DisplayName("dovrebbe interrogare il Model esattamente una volta per invocazione")
        void loadCatalog_shouldQueryModelExactlyOnce() {
            // Arrange
            when(mockModel.getAllTracks()).thenReturn(SAMPLE_TRACKS);

            // Act
            controller.loadCatalog();

            // Assert
            verify(mockModel, times(1)).getAllTracks();
        }

        @Test
        @DisplayName("la View dovrebbe ricevere esattamente la stessa lista del Model")
        void loadCatalog_viewShouldReceiveExactSameListReference() {
            // Arrange
            when(mockModel.getAllTracks()).thenReturn(SAMPLE_TRACKS);

            // Act
            controller.loadCatalog();

            // Assert — verifica identità referenziale
            verify(mockView).displayTracks(same(SAMPLE_TRACKS));
        }
    }

    // =========================================================================
    // removeTrack flow tests (US-04)
    // =========================================================================

    @Nested
    @DisplayName("Rimozione traccia (US-04)")
    class RemoveTrackTests {

        /** Traccia selezionata simulata, restituita dalla View mockata. */
        private final ITrack selectedTrack =
                new ProxyTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982, null);

        /** Il listener catturato che il Controller registra sulla View. */
        private ActionListener removeListener;

        @BeforeEach
        void setUp() {
            // Costruttore con seam di conferma iniettabile: nessuna UI reale.
            ArgumentCaptor<ActionListener> captor = ArgumentCaptor.forClass(ActionListener.class);
            controller = new CatalogController(mockModel, mockView, mockConfirmation);

            // Il Controller deve essersi registrato sul pulsante di rimozione.
            verify(mockView).addRemoveTrackListener(captor.capture());
            removeListener = captor.getValue();
        }

        @Test
        @DisplayName("dovrebbe registrare un listener di rimozione sulla View nel costruttore")
        void constructor_registersRemoveListenerOnView() {
            // Assert (la cattura avviene in setUp)
            assertNotNull(removeListener);
        }

        @Test
        @DisplayName("alla conferma dell'utente dovrebbe invocare model.removeTrack con la traccia selezionata")
        void onRemoveClick_whenConfirmed_invokesModelRemoveTrack() {
            // Arrange
            when(mockView.getSelectedTrack()).thenReturn(selectedTrack);
            when(mockConfirmation.confirm(anyString(), anyString())).thenReturn(true);

            // Act — simula il click sul pulsante "Rimuovi Traccia"
            removeListener.actionPerformed(null);

            // Assert
            verify(mockView).getSelectedTrack();
            verify(mockConfirmation).confirm(anyString(), anyString());
            verify(mockModel).removeTrack(selectedTrack);
        }

        @Test
        @DisplayName("all'annullamento dell'utente NON dovrebbe invocare model.removeTrack")
        void onRemoveClick_whenCancelled_doesNotInvokeModelRemoveTrack() {
            // Arrange
            when(mockView.getSelectedTrack()).thenReturn(selectedTrack);
            when(mockConfirmation.confirm(anyString(), anyString())).thenReturn(false);

            // Act
            removeListener.actionPerformed(null);

            // Assert — conferma richiesta ma rimozione non eseguita
            verify(mockConfirmation).confirm(anyString(), anyString());
            verify(mockModel, never()).removeTrack(any());
        }

        @Test
        @DisplayName("senza traccia selezionata non dovrebbe chiedere conferma né rimuovere")
        void onRemoveClick_withNoSelection_doesNothing() {
            // Arrange — nessuna riga selezionata
            when(mockView.getSelectedTrack()).thenReturn(null);

            // Act
            removeListener.actionPerformed(null);

            // Assert
            verify(mockConfirmation, never()).confirm(anyString(), anyString());
            verify(mockModel, never()).removeTrack(any());
        }
    }

    // =========================================================================
    // dispose tests
    // =========================================================================

    @Nested
    @DisplayName("dispose()")
    class DisposeTests {

        @BeforeEach
        void setUp() {
            controller = new CatalogController(mockModel, mockView);
        }

        @Test
        @DisplayName("dovrebbe de-registrare la View come observer del Model")
        void dispose_shouldUnregisterViewAsObserver() {
            // Act
            controller.dispose();

            // Assert
            verify(mockModel).removeObserver(mockView);
        }

        @Test
        @DisplayName("dovrebbe poter essere chiamato più volte senza errori")
        void dispose_calledMultipleTimes_shouldNotThrow() {
            // Act & Assert
            assertDoesNotThrow(() -> {
                controller.dispose();
                controller.dispose();
            });
        }
    }
}

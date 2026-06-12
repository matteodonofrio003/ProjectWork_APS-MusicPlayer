package com.musicmanager.model.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Test suite per la gestione dei {@link VisualTag} in {@link TrackBase} (US-20).
 *
 * <p>Verifica il contratto CRUD dei tag a livello di entità di dominio:
 * aggiunta/lettura, idempotenza sui duplicati, rimozione di tag inesistenti,
 * gestione dei parametri {@code null} e incapsulamento del set restituito.
 * Include inoltre la verifica di persistenza temporanea del tag sul
 * {@link ProxyTrack}, indipendentemente dal caricamento pigro del
 * {@link RealTrack}.</p>
 */
@DisplayName("TrackBase — gestione VisualTag (US-20)")
class TrackBaseTest {

    /**
     * Test double concreto minimale: espone la logica di {@link TrackBase}
     * isolandola dalle specificità di {@link RealTrack}/{@link ProxyTrack}.
     */
    private static final class StubTrack extends TrackBase {
        StubTrack() {
            super("Bohemian Rhapsody", "Queen", 354, "Rock", 1975);
        }

        @Override
        public void play() {
            // no-op: irrilevante per i test sui tag
        }
    }

    private TrackBase track;

    @BeforeEach
    void setUp() {
        // Arrange comune: una traccia senza alcun tag associato.
        track = new StubTrack();
    }

    @Nested
    @DisplayName("addTag()")
    class AddTagTests {

        @Test
        @DisplayName("un nuovo tag viene aggiunto, restituisce true ed è leggibile via getTags()")
        void givenNewTag_whenAdded_thenReturnsTrueAndStoresTag() {
            // Act
            boolean added = track.addTag(VisualTag.FAVORITE);

            // Assert
            assertTrue(added, "L'aggiunta di un nuovo tag deve restituire true");
            assertTrue(track.getTags().contains(VisualTag.FAVORITE), "Il tag deve essere memorizzato");
            assertEquals(1, track.getTags().size(), "Deve essere presente esattamente un tag");
        }

        @Test
        @DisplayName("BOUNDARY: un tag duplicato restituisce false e mantiene un solo tag nell'EnumSet")
        void givenExistingTag_whenAddedAgain_thenReturnsFalseAndKeepsSingleTag() {
            // Arrange
            track.addTag(VisualTag.EXPLICIT);

            // Act
            boolean addedAgain = track.addTag(VisualTag.EXPLICIT);

            // Assert
            assertFalse(addedAgain, "L'aggiunta di un duplicato deve restituire false");
            assertEquals(1, track.getTags().size(), "Il duplicato non deve creare una seconda entry");
            assertTrue(track.getTags().contains(VisualTag.EXPLICIT));
        }

        @Test
        @DisplayName("EXCEPTION: addTag(null) solleva IllegalArgumentException")
        void givenNullTag_whenAdded_thenThrowsIllegalArgumentException() {
            // Act + Assert
            assertThrows(IllegalArgumentException.class, () -> track.addTag(null));
        }
    }

    @Nested
    @DisplayName("removeTag()")
    class RemoveTagTests {

        @Test
        @DisplayName("un tag presente viene rimosso, restituisce true e scompare da getTags()")
        void givenExistingTag_whenRemoved_thenReturnsTrueAndDiscardsTag() {
            // Arrange
            track.addTag(VisualTag.NEW_RELEASE);

            // Act
            boolean removed = track.removeTag(VisualTag.NEW_RELEASE);

            // Assert
            assertTrue(removed, "La rimozione di un tag presente deve restituire true");
            assertFalse(track.getTags().contains(VisualTag.NEW_RELEASE));
            assertTrue(track.getTags().isEmpty(), "L'insieme deve risultare vuoto");
        }

        @Test
        @DisplayName("BOUNDARY: rimuovere un tag inesistente restituisce false e non altera l'EnumSet")
        void givenAbsentTag_whenRemoved_thenReturnsFalseAndLeavesSetUnchanged() {
            // Arrange
            track.addTag(VisualTag.FAVORITE);

            // Act
            boolean removed = track.removeTag(VisualTag.EXPLICIT);

            // Assert
            assertFalse(removed, "La rimozione di un tag assente deve restituire false");
            assertEquals(1, track.getTags().size(), "L'insieme non deve essere modificato");
            assertTrue(track.getTags().contains(VisualTag.FAVORITE), "Il tag preesistente deve rimanere");
        }

        @Test
        @DisplayName("EXCEPTION: removeTag(null) solleva IllegalArgumentException")
        void givenNullTag_whenRemoved_thenThrowsIllegalArgumentException() {
            // Act + Assert
            assertThrows(IllegalArgumentException.class, () -> track.removeTag(null));
        }
    }

    @Nested
    @DisplayName("getTags() — incapsulamento")
    class GetTagsTests {

        @Test
        @DisplayName("una traccia appena creata espone un insieme di tag vuoto")
        void givenFreshTrack_whenGetTags_thenReturnsEmptySet() {
            // Act + Assert
            assertTrue(track.getTags().isEmpty());
        }

        @Test
        @DisplayName("l'insieme restituito è non modificabile dall'esterno")
        void givenTrack_whenMutatingReturnedSet_thenThrowsUnsupportedOperation() {
            // Arrange
            track.addTag(VisualTag.FAVORITE);
            Set<VisualTag> tags = track.getTags();

            // Act + Assert
            assertThrows(UnsupportedOperationException.class, () -> tags.add(VisualTag.EXPLICIT));
        }
    }

    @Nested
    @DisplayName("Persistenza temporanea del tag sul ProxyTrack")
    class ProxyPersistenceTests {

        @Test
        @DisplayName("il tag aggiunto a un ProxyTrack è subito disponibile senza caricare il RealTrack")
        void givenProxyTrack_whenTagAdded_thenStoredWithoutLoadingRealTrack() {
            // Arrange: catturiamo System.out per rilevare un eventuale caricamento del RealTrack.
            ByteArrayOutputStream captured = new ByteArrayOutputStream();
            PrintStream original = System.out;
            System.setOut(new PrintStream(captured));
            try {
                ProxyTrack proxy = new ProxyTrack("Imagine", "John Lennon", 183, "Soft Rock", 1971, null);

                // Act
                boolean added = proxy.addTag(VisualTag.FAVORITE);

                // Assert
                assertTrue(added, "Il tag deve essere aggiunto al proxy");
                assertTrue(proxy.getTags().contains(VisualTag.FAVORITE),
                        "Il tag deve essere immediatamente leggibile via getTags()");
                assertFalse(captured.toString().contains("Caricamento in memoria"),
                        "La gestione dei tag NON deve forzare il caricamento del RealTrack");
            } finally {
                System.setOut(original);
            }
        }

        @Test
        @DisplayName("il tag sopravvive al caricamento pigro del RealTrack (resta sul proxy)")
        void givenProxyWithTag_whenRealTrackLoadedViaPlay_thenTagStillPresent() {
            // Arrange
            ProxyTrack proxy = new ProxyTrack("Imagine", "John Lennon", 183, "Soft Rock", 1971, null);
            proxy.addTag(VisualTag.NEW_RELEASE);

            // Act: play() istanzia (lazy) il RealTrack
            proxy.play();

            // Assert: il tag resta associato al proxy, indipendente dal RealTrack
            assertTrue(proxy.getTags().contains(VisualTag.NEW_RELEASE));
            assertEquals(1, proxy.getTags().size());
        }
    }
}

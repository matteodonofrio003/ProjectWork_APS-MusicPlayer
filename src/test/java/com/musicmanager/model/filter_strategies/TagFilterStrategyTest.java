package com.musicmanager.model.filter_strategies;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import com.musicmanager.model.entities.Track;
import com.musicmanager.model.entities.VisualTag;

/**
 * Test suite per {@link TagFilterStrategy} (US-21 — Task T21.3).
 *
 * <p>Verifica in <strong>totale isolamento</strong> la logica di filtraggio per
 * {@link VisualTag}: le tracce sono mock Mockito di cui si stubba unicamente
 * {@link Track#getTags()}, così da disaccoppiare il test dalla concreta
 * implementazione dell'entità (es. {@code TrackBase}/{@code ProxyTrack}).</p>
 *
 * <p>Ogni test segue il pattern Arrange–Act–Assert (AAA).</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("TagFilterStrategy — filtraggio per VisualTag (T21.3)")
public class TagFilterStrategyTest {

    private TagFilterStrategy favoriteStrategy;

    @BeforeEach
    public void setUp() {
        // Strategia riutilizzata dalla maggior parte dei casi: filtra per FAVORITE.
        favoriteStrategy = new TagFilterStrategy(VisualTag.FAVORITE);
    }

    /**
     * Crea un mock di {@link Track} il cui {@link Track#getTags()} restituisce
     * l'insieme dei tag indicati (vuoto se non se ne passa alcuno).
     *
     * @param tags i tag da associare alla traccia mock
     * @return il mock configurato
     */
    private static Track mockTrackWithTags(VisualTag... tags) {
        Track track = mock(Track.class);
        EnumSet<VisualTag> tagSet = EnumSet.noneOf(VisualTag.class);
        Collections.addAll(tagSet, tags);
        when(track.getTags()).thenReturn(tagSet);
        return track;
    }

    // =========================================================================
    // Costruttore
    // =========================================================================

    @Nested
    @DisplayName("Costruttore")
    public class ConstructorTests {

        @Test
        @DisplayName("targetTag null → IllegalArgumentException")
        public void givenNullTag_whenConstructed_thenThrowsIllegalArgumentException() {
            // Act + Assert
            assertThrows(IllegalArgumentException.class, () -> new TagFilterStrategy(null));
        }
    }

    // =========================================================================
    // Tag multipli
    // =========================================================================

    @Nested
    @DisplayName("Tag multipli sullo stesso brano")
    public class MultipleTagsTests {

        @Test
        @DisplayName("traccia con FAVORITE+EXPLICIT filtrata per FAVORITE → inclusa")
        public void givenTrackWithMultipleTags_whenFilteredByOneOfThem_thenTrackIsIncluded() {
            // Arrange
            Track multiTagTrack = mockTrackWithTags(VisualTag.FAVORITE, VisualTag.EXPLICIT);

            // Act
            List<Track> result = favoriteStrategy.filter(List.of(multiTagTrack));

            // Assert
            assertEquals(1, result.size());
            assertTrue(result.contains(multiTagTrack));
        }

        @Test
        @DisplayName("traccia con FAVORITE+EXPLICIT filtrata per l'altro tag (EXPLICIT) → inclusa")
        public void givenTrackWithMultipleTags_whenFilteredByTheOtherTag_thenTrackIsIncluded() {
            // Arrange
            Track multiTagTrack = mockTrackWithTags(VisualTag.FAVORITE, VisualTag.EXPLICIT);
            TagFilterStrategy explicitStrategy = new TagFilterStrategy(VisualTag.EXPLICIT);

            // Act
            List<Track> result = explicitStrategy.filter(List.of(multiTagTrack));

            // Assert
            assertEquals(1, result.size());
            assertTrue(result.contains(multiTagTrack));
        }

        @Test
        @DisplayName("traccia multi-tag NON contenente il target → esclusa")
        public void givenTrackWithMultipleTags_whenFilteredByAbsentTag_thenTrackIsExcluded() {
            // Arrange
            Track multiTagTrack = mockTrackWithTags(VisualTag.FAVORITE, VisualTag.EXPLICIT);
            TagFilterStrategy newReleaseStrategy = new TagFilterStrategy(VisualTag.NEW_RELEASE);

            // Act
            List<Track> result = newReleaseStrategy.filter(List.of(multiTagTrack));

            // Assert
            assertTrue(result.isEmpty());
        }
    }

    // =========================================================================
    // Assenza di tag
    // =========================================================================

    @Nested
    @DisplayName("Assenza di tag")
    public class NoTagsTests {

        @Test
        @DisplayName("traccia senza alcun tag (EnumSet vuoto) → esclusa dal filtro")
        public void givenTrackWithoutTags_whenFiltered_thenTrackIsExcluded() {
            // Arrange
            Track untaggedTrack = mockTrackWithTags(); // nessun tag

            // Act
            List<Track> result = favoriteStrategy.filter(List.of(untaggedTrack));

            // Assert
            assertTrue(result.isEmpty());
        }
    }

    // =========================================================================
    // Filtraggio su libreria mista
    // =========================================================================

    @Nested
    @DisplayName("Filtraggio su libreria mista")
    public class MixedLibraryTests {

        @Test
        @DisplayName("seleziona solo i brani che contengono il tag target")
        public void givenMixedLibrary_whenFiltered_thenReturnsOnlyMatchingTracks() {
            // Arrange
            Track favorite = mockTrackWithTags(VisualTag.FAVORITE);
            Track favoriteAndExplicit = mockTrackWithTags(VisualTag.FAVORITE, VisualTag.EXPLICIT);
            Track explicitOnly = mockTrackWithTags(VisualTag.EXPLICIT);
            Track untagged = mockTrackWithTags();

            // Act
            List<Track> result = favoriteStrategy.filter(
                    List.of(favorite, favoriteAndExplicit, explicitOnly, untagged));

            // Assert
            assertEquals(2, result.size());
            assertTrue(result.contains(favorite));
            assertTrue(result.contains(favoriteAndExplicit));
            assertFalse(result.contains(explicitOnly));
            assertFalse(result.contains(untagged));
        }

        @Test
        @DisplayName("BOUNDARY: nessun brano possiede il tag target → lista vuota")
        public void givenNoTrackHasTargetTag_whenFiltered_thenReturnsEmptyList() {
            // Arrange
            Track t1 = mockTrackWithTags(VisualTag.FAVORITE);
            Track t2 = mockTrackWithTags(VisualTag.EXPLICIT);
            TagFilterStrategy newReleaseStrategy = new TagFilterStrategy(VisualTag.NEW_RELEASE);

            // Act
            List<Track> result = newReleaseStrategy.filter(List.of(t1, t2));

            // Assert
            assertTrue(result.isEmpty());
        }
    }

    // =========================================================================
    // Robustezza sui null
    // =========================================================================

    @Nested
    @DisplayName("Robustezza sui null")
    public class NullHandlingTests {

        @Test
        @DisplayName("libreria null → lista vuota, nessuna NPE")
        public void givenNullLibrary_whenFiltered_thenReturnsEmptyList() {
            // Act
            List<Track> result = favoriteStrategy.filter(null);

            // Assert
            assertNotNull(result);
            assertTrue(result.isEmpty());
        }
    }
}

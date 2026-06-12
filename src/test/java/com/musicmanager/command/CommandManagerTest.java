package com.musicmanager.command;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Test suite per {@link CommandManager}.
 *
 * <p>Il manager è verificato in isolamento tramite uno stub di {@link Command}
 * che conta le invocazioni di {@code execute()}/{@code undo()} e può essere
 * configurato per simulare un fallimento, così da testare anche la consistenza
 * degli stack in presenza di eccezioni.</p>
 */
@DisplayName("CommandManager Test Suite")
public class CommandManagerTest {

    private CommandManager manager;

    @BeforeEach
    public void setUp() {
        manager = new CommandManager();
    }

    /**
     * Stub di Command che registra le invocazioni e può fallire su richiesta.
     */
    private static class StubCommand implements Command {
        int executeCount = 0;
        int undoCount = 0;
        boolean failExecute = false;
        boolean failUndo = false;

        @Override
        public void execute() {
            if (failExecute) {
                throw new IllegalStateException("execute fallito");
            }
            executeCount++;
        }

        @Override
        public void undo() {
            if (failUndo) {
                throw new IllegalStateException("undo fallito");
            }
            undoCount++;
        }
    }

    // =========================================================================
    // executeCommand()
    // =========================================================================

    @Test
    @DisplayName("executeCommand() dovrebbe lanciare NullPointerException se il comando è null")
    public void executeCommand_null_shouldThrow() {
        assertThrows(NullPointerException.class, () -> manager.executeCommand(null));
    }

    @Test
    @DisplayName("executeCommand() dovrebbe eseguire il comando e abilitare l'Undo")
    public void executeCommand_shouldExecuteAndEnableUndo() {
        StubCommand command = new StubCommand();

        manager.executeCommand(command);

        assertEquals(1, command.executeCount, "execute() dovrebbe essere stato invocato una volta");
        assertTrue(manager.canUndo(), "dopo un comando dovrebbe essere possibile annullare");
        assertFalse(manager.canRedo(), "non ci sono comandi da ripristinare");
    }

    @Test
    @DisplayName("executeCommand() dovuto a un nuovo comando dovrebbe svuotare il redo stack")
    public void executeCommand_newCommand_shouldClearRedoStack() {
        StubCommand first = new StubCommand();
        manager.executeCommand(first);
        manager.undo();
        assertTrue(manager.canRedo(), "dopo l'undo il redo dovrebbe essere disponibile");

        manager.executeCommand(new StubCommand());

        assertFalse(manager.canRedo(),
                "l'inserimento di un nuovo comando deve invalidare la cronologia di Redo");
    }

    @Test
    @DisplayName("executeCommand() non dovrebbe registrare il comando se execute() lancia un'eccezione")
    public void executeCommand_whenExecuteThrows_shouldNotRecord() {
        StubCommand command = new StubCommand();
        command.failExecute = true;

        assertThrows(IllegalStateException.class, () -> manager.executeCommand(command));
        assertFalse(manager.canUndo(), "un comando fallito non deve finire nella cronologia di Undo");
    }

    // =========================================================================
    // undo() / redo() — boundary case di stack vuoti
    // =========================================================================

    @Test
    @DisplayName("undo() su stack vuoto dovrebbe restituire false senza lanciare eccezioni")
    public void undo_emptyStack_shouldReturnFalse() {
        assertFalse(manager.undo());
    }

    @Test
    @DisplayName("redo() su stack vuoto dovrebbe restituire false senza lanciare eccezioni")
    public void redo_emptyStack_shouldReturnFalse() {
        assertFalse(manager.redo());
    }

    @Test
    @DisplayName("canUndo()/canRedo() su un manager appena creato dovrebbero essere false")
    public void freshManager_shouldHaveEmptyHistories() {
        assertFalse(manager.canUndo());
        assertFalse(manager.canRedo());
    }

    // =========================================================================
    // undo() / redo() — flusso nominale
    // =========================================================================

    @Test
    @DisplayName("undo() dovrebbe invocare undo() sul comando e spostarlo nel redo stack")
    public void undo_shouldInvokeUndoAndMoveToRedo() {
        StubCommand command = new StubCommand();
        manager.executeCommand(command);

        assertTrue(manager.undo());

        assertEquals(1, command.undoCount, "undo() del comando dovrebbe essere stato invocato");
        assertFalse(manager.canUndo());
        assertTrue(manager.canRedo());
    }

    @Test
    @DisplayName("redo() dovrebbe rieseguire il comando annullato e riportarlo nell'undo stack")
    public void redo_shouldReExecuteCommand() {
        StubCommand command = new StubCommand();
        manager.executeCommand(command);
        manager.undo();

        assertTrue(manager.redo());

        assertEquals(2, command.executeCount, "redo() deve rieseguire il comando");
        assertTrue(manager.canUndo());
        assertFalse(manager.canRedo());
    }

    @Test
    @DisplayName("undo() ripetuti dovrebbero annullare i comandi in ordine LIFO")
    public void undo_multipleCommands_shouldBeLifo() {
        StubCommand first = new StubCommand();
        StubCommand second = new StubCommand();
        manager.executeCommand(first);
        manager.executeCommand(second);

        manager.undo();
        assertEquals(1, second.undoCount, "il comando più recente dovrebbe essere annullato per primo");
        assertEquals(0, first.undoCount);

        manager.undo();
        assertEquals(1, first.undoCount);
        assertFalse(manager.canUndo());
    }

    // =========================================================================
    // Consistenza degli stack in presenza di eccezioni
    // =========================================================================

    @Test
    @DisplayName("undo() che fallisce dovrebbe lasciare il comando nell'undo stack")
    public void undo_whenCommandThrows_shouldKeepStackConsistent() {
        StubCommand command = new StubCommand();
        manager.executeCommand(command);
        command.failUndo = true;

        assertThrows(IllegalStateException.class, () -> manager.undo());

        assertTrue(manager.canUndo(), "il comando deve restare annullabile dopo un undo fallito");
        assertFalse(manager.canRedo(), "nulla deve essere spostato nel redo stack");
    }

    @Test
    @DisplayName("redo() che fallisce dovrebbe lasciare il comando nel redo stack")
    public void redo_whenCommandThrows_shouldKeepStackConsistent() {
        StubCommand command = new StubCommand();
        manager.executeCommand(command);
        manager.undo();
        command.failExecute = true;

        assertThrows(IllegalStateException.class, () -> manager.redo());

        assertTrue(manager.canRedo(), "il comando deve restare ripristinabile dopo un redo fallito");
        assertFalse(manager.canUndo(), "nulla deve essere spostato nell'undo stack");
    }

    // =========================================================================
    // clear()
    // =========================================================================

    @Test
    @DisplayName("clear() dovrebbe svuotare entrambe le cronologie")
    public void clear_shouldEmptyBothHistories() {
        manager.executeCommand(new StubCommand());
        manager.executeCommand(new StubCommand());
        manager.undo();
        assertTrue(manager.canUndo());
        assertTrue(manager.canRedo());

        manager.clear();

        assertFalse(manager.canUndo());
        assertFalse(manager.canRedo());
        assertDoesNotThrow(() -> manager.undo());
        assertDoesNotThrow(() -> manager.redo());
    }
}

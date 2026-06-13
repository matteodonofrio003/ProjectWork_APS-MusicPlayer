package com.musicmanager.command;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

/**
 * Gestore centrale della storia delle operazioni per il supporto Undo/Redo
 * (pattern Command).
 *
 * <p>Mantiene due stack dedicati:</p>
 * <ul>
 *   <li><b>undoStack</b> — i comandi già eseguiti, in ordine cronologico
 *       inverso (l'ultimo eseguito è in cima);</li>
 *   <li><b>redoStack</b> — i comandi annullati, ripristinabili tramite Redo.</li>
 * </ul>
 *
 * <p>L'esecuzione di un nuovo comando tramite {@link #executeCommand(Command)}
 * svuota il redoStack: una nuova azione invalida la cronologia di Redo, in
 * coerenza con la semantica standard dell'Undo/Redo.</p>
 *
 * <p>Tutti i metodi che modificano o leggono lo stato dei due stack sono
 * {@code synchronized}: l'istanza è quindi thread-safe e può essere invocata
 * in sicurezza anche dal thread di riproduzione (es. comandi generati durante
 * il playback). I metodi {@link Command#execute()} e {@link Command#undo()}
 * dei singoli comandi sono invocati all'interno del lock, così che lo stato del
 * Model e la cronologia restino consistenti.</p>
 */
public class CommandManager {

    private final Deque<Command> undoStack = new ArrayDeque<>();
    private final Deque<Command> redoStack = new ArrayDeque<>();

    /**
     * Esegue un comando, lo registra nella cronologia di Undo e svuota la
     * cronologia di Redo.
     *
     * <p>Se {@link Command#execute()} solleva un'eccezione, il comando non
     * viene registrato e gli stack restano invariati.</p>
     *
     * @param command il comando da eseguire
     * @throws NullPointerException se {@code command} è null
     */
    public synchronized void executeCommand(Command command) {
        Objects.requireNonNull(command, "command must not be null");
        command.execute();
        undoStack.push(command);
        redoStack.clear();
    }

    /**
     * Annulla l'ultimo comando eseguito, spostandolo nella cronologia di Redo.
     *
     * <p>Se non c'è alcun comando da annullare l'operazione è un no-op: la GUI
     * dovrebbe comunque disabilitare il pulsante consultando {@link #canUndo()}.
     * Se {@link Command#undo()} solleva un'eccezione, il comando resta in cima
     * all'undoStack e nulla viene spostato nel redoStack.</p>
     *
     * @return {@code true} se un comando è stato annullato, {@code false} se la
     *         cronologia di Undo era vuota
     */
    public synchronized boolean undo() {
        Command command = undoStack.peek();
        if (command == null) {
            return false;
        }
        command.undo();
        undoStack.pop();
        redoStack.push(command);
        return true;
    }

    /**
     * Ripristina l'ultimo comando annullato, rieseguendolo e spostandolo di
     * nuovo nella cronologia di Undo.
     *
     * <p>Se non c'è alcun comando da ripristinare l'operazione è un no-op (vedi
     * {@link #canRedo()}). Se {@link Command#execute()} solleva un'eccezione, il
     * comando resta in cima al redoStack e nulla viene spostato nell'undoStack.</p>
     *
     * @return {@code true} se un comando è stato ripristinato, {@code false} se
     *         la cronologia di Redo era vuota
     */
    public synchronized boolean redo() {
        Command command = redoStack.peek();
        if (command == null) {
            return false;
        }
        command.execute();
        redoStack.pop();
        undoStack.push(command);
        return true;
    }

    /**
     * @return {@code true} se esiste almeno un comando annullabile
     */
    public synchronized boolean canUndo() {
        return !undoStack.isEmpty();
    }

    /**
     * @return {@code true} se esiste almeno un comando ripristinabile
     */
    public synchronized boolean canRedo() {
        return !redoStack.isEmpty();
    }

    /**
     * Svuota entrambe le cronologie di Undo e Redo.
     */
    public synchronized void clear() {
        undoStack.clear();
        redoStack.clear();
    }
}

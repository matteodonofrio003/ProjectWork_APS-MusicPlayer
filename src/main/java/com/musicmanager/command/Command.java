package com.musicmanager.command;

/**
 * Interfaccia generica del pattern Command.
 *
 * <p>Incapsula un'operazione del Model come oggetto, esponendo i metodi
 * {@link #execute()} per l'esecuzione e {@link #undo()} per l'annullamento.
 * Predisposta per il supporto Undo previsto in US-17.</p>
 */
public interface Command {

    /**
     * Esegue l'operazione incapsulata.
     */
    void execute();

    /**
     * Annulla l'operazione precedentemente eseguita, ripristinando lo stato
     * precedente del Model.
     */
    void undo();
}

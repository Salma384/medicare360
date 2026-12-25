package ma.upf.medicare.agenda;

import jakarta.ejb.ApplicationException;

@ApplicationException(rollback = true)
public class AgendaException extends RuntimeException {
    public AgendaException(String message) {
        super(message);
    }
}
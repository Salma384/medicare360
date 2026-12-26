package ma.upf.medicare.security;

import jakarta.ejb.ApplicationException;

@ApplicationException(rollback = true)
public class AccesRefuseException extends RuntimeException {
    public AccesRefuseException() {
        super("Accès refusé à ce dossier");
    }
}

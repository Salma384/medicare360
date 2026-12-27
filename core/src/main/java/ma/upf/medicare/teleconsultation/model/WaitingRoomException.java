package ma.upf.medicare.teleconsultation.model;

/**
 * Domain exception for virtual waiting room operations.
 */
@jakarta.ejb.ApplicationException(rollback = true)
public class WaitingRoomException extends RuntimeException {

    public enum ErrorCode {
        NON_AUTORISE,
        RENDEZ_VOUS_INTROUVABLE,
        STATUT_INVALIDE,
        DEJA_DANS_FILE,
        ABSENT_DE_FILE
    }

    private final ErrorCode errorCode;

    public WaitingRoomException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}

package ma.upf.medicare.teleconsultation.chat.model;

/**
 * Domain exception for teleconsultation chat operations.
 */
@jakarta.ejb.ApplicationException(rollback = true)
public class ChatException extends RuntimeException {

    public enum ErrorCode {
        NON_AUTHENTIFIE,
        NON_AUTORISE,
        CONSULTATION_INACTIVE,
        MESSAGE_INVALIDE,
        FREQUENCE_DEPASSEE
    }

    private final ErrorCode errorCode;

    public ChatException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}

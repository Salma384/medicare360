package ma.upf.medicare.consultation;

import jakarta.ejb.ApplicationException;

@ApplicationException(rollback = true)
public class ConsultationException extends RuntimeException {
    public ConsultationException(String message) {
        super(message);
    }
}

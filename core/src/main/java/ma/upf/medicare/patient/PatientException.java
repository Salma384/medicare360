package ma.upf.medicare.patient;

import jakarta.ejb.ApplicationException;

@ApplicationException(rollback = true)
public class PatientException extends RuntimeException {
    public PatientException(String message) {
        super(message);
    }
}
package ma.upf.medicare.piece;

import jakarta.ejb.ApplicationException;

@ApplicationException(rollback = true)
public class PieceException extends RuntimeException {
    public PieceException(String message) {
        super(message);
    }
}

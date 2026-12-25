package ma.upf.medicare.teleconsultation.model;

/**
 * Lifecycle states for a patient in the F-28 virtual waiting room.
 */
public enum StatutTeleconsultation {
    EN_ATTENTE("waiting", true),
    MEDECIN_PRET("doctor_ready", true),
    EN_COURS("in_progress", false),
    TERMINEE("completed", false),
    ANNULEE("cancelled", false);

    private final String code;
    private final boolean activeInQueue;

    StatutTeleconsultation(String code, boolean activeInQueue) {
        this.code = code;
        this.activeInQueue = activeInQueue;
    }

    public String getCode() {
        return code;
    }

    public boolean isActiveInQueue() {
        return activeInQueue;
    }

    public boolean isTerminal() {
        return this == TERMINEE || this == ANNULEE;
    }
}

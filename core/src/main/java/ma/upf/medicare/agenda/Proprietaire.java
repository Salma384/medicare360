package ma.upf.medicare.agenda;

import jakarta.ejb.SessionContext;
import jakarta.persistence.EntityManager;
import ma.upf.medicare.patient.Patient;
import ma.upf.medicare.security.AccesRefuseException;

/** Relie le compte connecté à sa fiche patient. */
class Proprietaire {
    static Long patientConnecte(EntityManager em, SessionContext ctx) {
        return em.createQuery("SELECT p FROM Patient p WHERE p.login = :l", Patient.class)
                .setParameter("l", ctx.getCallerPrincipal().getName())
                .getResultList().stream().findFirst()
                .orElseThrow(() -> new AgendaException("Aucune fiche patient liée à ce compte"))
                .getId();
    }

    /** Refuse à un patient d'agir sur le rendez-vous d'un autre. */
    static void verifier(EntityManager em, SessionContext ctx, Patient concerne) {
        if (ctx.isCallerInRole("PATIENT")
                && !patientConnecte(em, ctx).equals(concerne.getId())) {
            throw new AccesRefuseException();
        }
    }
}

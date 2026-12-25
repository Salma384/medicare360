package ma.upf.medicare.audit;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Singleton
@Startup
public class JournalProtection {
    @PersistenceContext(unitName = "medicarePU")
    EntityManager em;

    @PostConstruct
    void proteger() {
        em.createNativeQuery("CREATE OR REPLACE FUNCTION bloquer_journal() RETURNS trigger "
                + "LANGUAGE plpgsql AS 'BEGIN RAISE EXCEPTION ''journal en insertion seule''; END'")
          .executeUpdate();
        em.createNativeQuery("CREATE OR REPLACE TRIGGER journal_insertion_seule "
                + "BEFORE UPDATE OR DELETE OR TRUNCATE ON journal_audit "
                + "FOR EACH STATEMENT EXECUTE FUNCTION bloquer_journal()")
          .executeUpdate();
    }
}

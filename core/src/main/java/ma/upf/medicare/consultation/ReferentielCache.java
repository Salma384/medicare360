package ma.upf.medicare.consultation;

import static java.util.stream.Collectors.toUnmodifiableMap;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.Lock;
import jakarta.ejb.LockType;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.Map;
import java.util.TreeMap;
import ma.upf.medicare.dossier.Pathologie;

/** Charge la liste CIM-10 en base au démarrage et la garde en mémoire. */
@Singleton
@Startup
public class ReferentielCache {
    @PersistenceContext
    EntityManager em;
    private Map<String, String> cim10 = Map.of();

    @PostConstruct
    void charger() {
        Referentiels.cim10().forEach((code, libelle) -> {
            if (em.find(Pathologie.class, code) == null) {
                em.persist(new Pathologie(code, libelle));
            }
        });
        cim10 = em.createNamedQuery("Pathologie.toutes", Pathologie.class)
                .getResultList().stream()
                .collect(toUnmodifiableMap(Pathologie::getCode, Pathologie::getLibelle));
    }

    /** Lectures simultanées autorisées : le cache n'est plus modifié après le démarrage. */
    @Lock(LockType.READ)
    public Map<String, String> codes() {
        return new TreeMap<>(cim10);
    }

    @Lock(LockType.READ)
    public boolean codeConnu(String code) {
        return code != null && cim10.containsKey(code);
    }
}

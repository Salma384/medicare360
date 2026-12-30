# Mutuelle SOAP (`mutuelle-soap`)

- **Port** : `8085`
- **WSDL** : `http://localhost:8085/ws/mutuelle?wsdl`
- **Technologie** : JAX-WS (`jakarta.xml.ws-api:4.0.2`, `jaxws-rt:4.0.2`), Java 21
- **Persistance** : Fichier `data/mutuelle-state.properties` (configurable via `-Dmutuelle.storage.path`) pour conserver les plafonds annuels et les opérations idempotentes après redémarrage.

## Démarrage
```powershell
cd mutuelle-soap
..\services\pharmacy-service\mvnw.cmd compile exec:java "-Dexec.mainClass=ma.upf.medicare.mutuelle.MutuelleSoapApplication"
```

## Validation
```powershell
..\services\pharmacy-service\mvnw.cmd clean verify
```

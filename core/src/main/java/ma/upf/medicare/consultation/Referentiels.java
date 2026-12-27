package ma.upf.medicare.consultation;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/** Données de démonstration lues dans les fichiers CSV de resources/referentiels. */
public final class Referentiels {
    private static final Map<String, String> CIM10 = lire("cim10.csv").stream()
            .collect(Collectors.toUnmodifiableMap(l -> l[0], l -> l[1]));
    private static final List<String[]> INCOMPATIBLES = lire("incompatibilites.csv");

    private Referentiels() {
    }

    public static boolean codeConnu(String code) {
        return code != null && CIM10.containsKey(code);
    }

    static String normaliser(String nom) {
        return Normalizer.normalize(nom.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }

    /** Renvoie une description de chaque couple incompatible présent dans la liste. */
    public static List<String> incompatibilites(List<String> medicaments) {
        List<String> noms = medicaments.stream().map(Referentiels::normaliser).toList();
        List<String> trouvees = new ArrayList<>();
        for (String[] l : INCOMPATIBLES) {
            if (noms.contains(l[0]) && noms.contains(l[1])) {
                trouvees.add(l[0] + " + " + l[1] + " : " + l[2]);
            }
        }
        return trouvees;
    }

    private static List<String[]> lire(String fichier) {
        var flux = Referentiels.class.getResourceAsStream("/referentiels/" + fichier);
        try (var lecteur = new BufferedReader(new InputStreamReader(flux, StandardCharsets.UTF_8))) {
            return lecteur.lines().filter(l -> !l.isBlank()).map(l -> l.split(";")).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}

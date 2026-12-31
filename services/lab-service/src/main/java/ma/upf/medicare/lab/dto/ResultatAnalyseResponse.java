package ma.upf.medicare.lab.dto;

import ma.upf.medicare.lab.entity.ResultatAnalyse;
import ma.upf.medicare.lab.enums.NiveauResultat;
import java.math.BigDecimal;
import java.time.Instant;

public record ResultatAnalyseResponse(
    Long id,
    String codeParametre,
    BigDecimal valeur,
    String unite,
    NiveauResultat niveau,
    String commentaire,
    Instant dateSaisie
) {
    public static ResultatAnalyseResponse from(ResultatAnalyse r) {
        return new ResultatAnalyseResponse(
            r.getId(),
            r.getCodeParametre(),
            r.getValeur(),
            r.getUnite(),
            r.getNiveau(),
            r.getCommentaire(),
            r.getDateSaisie()
        );
    }
}

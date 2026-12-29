package ma.upf.medicare.pharmacy.mapper;

import ma.upf.medicare.pharmacy.dto.request.MedicamentRequest;
import ma.upf.medicare.pharmacy.dto.response.MedicamentResponse;
import ma.upf.medicare.pharmacy.entity.Medicament;
import org.springframework.stereotype.Component;

@Component
public class MedicamentMapper {

    public Medicament toEntity(MedicamentRequest request) {
        Medicament medicament = new Medicament();
        updateEntity(medicament, request);
        return medicament;
    }

    public void updateEntity(Medicament medicament, MedicamentRequest request) {
        medicament.setCode(request.code());
        medicament.setNom(request.nom());
        medicament.setDosage(request.dosage());
        medicament.setForme(request.forme());
        medicament.setPrixUnitaire(request.prixUnitaire());
        medicament.setSeuilAlerte(request.seuilAlerte());
    }

    public MedicamentResponse toResponse(Medicament medicament, Long stockTotal) {
        return new MedicamentResponse(
            medicament.getId(),
            medicament.getCode(),
            medicament.getNom(),
            medicament.getDosage(),
            medicament.getForme(),
            medicament.getPrixUnitaire(),
            medicament.getSeuilAlerte(),
            stockTotal
        );
    }
}

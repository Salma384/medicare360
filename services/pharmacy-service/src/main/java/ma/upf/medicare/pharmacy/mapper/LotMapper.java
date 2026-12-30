package ma.upf.medicare.pharmacy.mapper;

import ma.upf.medicare.pharmacy.dto.request.LotRequest;
import ma.upf.medicare.pharmacy.dto.response.LotResponse;
import ma.upf.medicare.pharmacy.entity.Lot;
import ma.upf.medicare.pharmacy.entity.Medicament;
import org.springframework.stereotype.Component;

@Component
public class LotMapper {

    public Lot toEntity(LotRequest request, Medicament medicament) {
        Lot lot = new Lot();
        lot.setMedicament(medicament);
        updateEntity(lot, request);
        return lot;
    }

    public void updateEntity(Lot lot, LotRequest request) {
        lot.setNumeroLot(request.numeroLot());
        lot.setDateExpiration(request.dateExpiration());
        lot.setQuantite(request.quantite());
    }

    public LotResponse toResponse(Lot lot) {
        return new LotResponse(
            lot.getId(),
            lot.getNumeroLot(),
            lot.getDateExpiration(),
            lot.getQuantite(),
            lot.getMedicament().getId()
        );
    }
}

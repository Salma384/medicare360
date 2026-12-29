package ma.upf.medicare.pharmacy.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import ma.upf.medicare.pharmacy.dto.request.LotRequest;
import ma.upf.medicare.pharmacy.dto.request.MedicamentRequest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DtoValidationTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        if (validatorFactory != null) {
            validatorFactory.close();
        }
    }

    @Test
    void medicamentRequestValide_doitPasserValidation() {
        MedicamentRequest request = new MedicamentRequest(
            "MED-001",
            "Paracétamol",
            "500 mg",
            "Comprimé",
            new BigDecimal("2.50"),
            50
        );

        Set<ConstraintViolation<MedicamentRequest>> violations = validator.validate(request);
        assertTrue(violations.isEmpty());
    }

    @Test
    void medicamentRequestChampsObligatoiresManquants_doitEchouer() {
        MedicamentRequest request = new MedicamentRequest(
            " ",
            null,
            "",
            null,
            null,
            null
        );

        Set<ConstraintViolation<MedicamentRequest>> violations = validator.validate(request);
        assertFalse(violations.isEmpty());
    }

    @Test
    void medicamentRequestPrixNegatif_doitEchouer() {
        MedicamentRequest request = new MedicamentRequest(
            "MED-001",
            "Paracétamol",
            "500 mg",
            "Comprimé",
            new BigDecimal("-1.00"),
            10
        );

        Set<ConstraintViolation<MedicamentRequest>> violations = validator.validate(request);
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("prixUnitaire")));
    }

    @Test
    void medicamentRequestPrixPrecisionDepassee_doitEchouer() {
        MedicamentRequest request = new MedicamentRequest(
            "MED-001",
            "Paracétamol",
            "500 mg",
            "Comprimé",
            new BigDecimal("12.345"),
            10
        );

        Set<ConstraintViolation<MedicamentRequest>> violations = validator.validate(request);
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("prixUnitaire")));
    }

    @Test
    void lotRequestValide_doitPasserValidation() {
        LotRequest request = new LotRequest(
            "LOT-001",
            LocalDate.of(2027, 6, 30),
            100
        );

        Set<ConstraintViolation<LotRequest>> violations = validator.validate(request);
        assertTrue(violations.isEmpty());
    }

    @Test
    void lotRequestQuantiteZero_doitEtreAcceptee() {
        LotRequest request = new LotRequest(
            "LOT-001",
            LocalDate.of(2027, 6, 30),
            0
        );

        Set<ConstraintViolation<LotRequest>> violations = validator.validate(request);
        assertTrue(violations.isEmpty());
    }

    @Test
    void lotRequestQuantiteNegative_doitEchouer() {
        LotRequest request = new LotRequest(
            "LOT-001",
            LocalDate.of(2027, 6, 30),
            -5
        );

        Set<ConstraintViolation<LotRequest>> violations = validator.validate(request);
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("quantite")));
    }

    @Test
    void lotRequestExpire_doitEtreAcceptePourTracabilite() {
        LotRequest request = new LotRequest(
            "LOT-EXP",
            LocalDate.of(2020, 1, 1),
            10
        );

        Set<ConstraintViolation<LotRequest>> violations = validator.validate(request);
        assertTrue(violations.isEmpty());
    }
}

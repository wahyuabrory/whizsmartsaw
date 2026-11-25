package com.grandwhiz.spk.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grandwhiz.spk.model.Criterion;
import com.grandwhiz.spk.model.CriterionType;
import com.grandwhiz.spk.model.EvaluationScore;
import com.grandwhiz.spk.model.ServiceAlternative;
import com.grandwhiz.spk.service.CsvImportService.CsvImportPreview;
import com.grandwhiz.spk.util.ValidationException;
import java.io.StringReader;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CsvImportServiceTest {

    private CsvImportService csvService;
    private List<Criterion> criteria;
    private List<ServiceAlternative> alternatives;

    @BeforeEach
    void setUp() {
        csvService = new CsvImportService();
        criteria = List.of(
                new Criterion(1, "C1", "Tangibles", "", CriterionType.BENEFIT, 20, 0.2, true),
                new Criterion(2, "C2", "Reliability", "", CriterionType.BENEFIT, 20, 0.2, true),
                new Criterion(3, "C3", "Responsiveness", "", CriterionType.BENEFIT, 20, 0.2, true),
                new Criterion(4, "C4", "Assurance", "", CriterionType.BENEFIT, 20, 0.2, true),
                new Criterion(5, "C5", "Empathy", "", CriterionType.BENEFIT, 20, 0.2, true));
        alternatives = List.of(
                new ServiceAlternative(1, "A1", "Front Office", "", true),
                new ServiceAlternative(2, "A2", "Housekeeping", "", true));
    }

    @Test
    void parsesValidCommaCsvAndAggregatesAverages() {
        String csv = """
                respondent_id,alternative_code,C1,C2,C3,C4,C5
                R01,A1,4.00,4.50,4.00,5.00,4.00
                R02,A1,5.00,4.50,4.25,4.00,4.50
                R03,A2,3.50,4.00,3.80,4.10,3.90
                """;

        CsvImportPreview preview = csvService.parseAndAggregate(
                new StringReader(csv), 10L, alternatives, criteria);

        assertFalse(preview.hasErrors());
        assertEquals(3, preview.getTotalDataRows());
        assertEquals(3, preview.getValidRows());
        assertEquals(10, preview.getAggregatedScores().size());

        EvaluationScore a1c1 = preview.getAggregatedScores().get(0);
        assertEquals(4.50, a1c1.getScoreValue(), 1e-6);
        assertEquals(2, a1c1.getRespondentCount());

        EvaluationScore a1c3 = preview.getAggregatedScores().get(2);
        assertEquals(4.13, a1c3.getScoreValue(), 1e-6);
    }

    @Test
    void parsesSemicolonCsvWithUtf8BomAndCommaDecimal() {
        String csv = "\uFEFFrespondent_id;alternative_code;C1;C2;C3;C4;C5\n"
                + "R01;A1;4,20;4,30;4,40;4,50;4,60\n"
                + "R02;A2;3,80;3,90;4,00;4,10;4,20\n";

        CsvImportPreview preview = csvService.parseAndAggregate(
                new StringReader(csv), 1L, alternatives, criteria);

        assertFalse(preview.hasErrors());
        assertEquals(2, preview.getValidRows());
        assertEquals(4.20, preview.getAggregatedScores().get(0).getScoreValue(), 1e-6);
    }

    @Test
    void reportsDetailedErrorsForInvalidRows() {
        String csv = """
                respondent_id,alternative_code,C1,C2,C3,C4,C5
                R01,A1,4.00,4.00,4.00,4.00,4.00
                R02,A9,4.00,4.00,4.00,4.00,4.00
                R03,A2,5.50,4.00,4.00,4.00,4.00
                R04,A2,4.00,abc,4.00,4.00,4.00
                """;

        CsvImportPreview preview = csvService.parseAndAggregate(
                new StringReader(csv), 1L, alternatives, criteria);

        assertTrue(preview.hasErrors());
        assertEquals(4, preview.getTotalDataRows());
        assertEquals(1, preview.getValidRows());
        assertEquals(3, preview.getErrors().size());
        assertTrue(preview.getErrors().get(0).contains("Baris 3"));
        assertTrue(preview.getErrors().get(1).contains("Baris 4"));
        assertTrue(preview.getErrors().get(2).contains("Baris 5"));
    }

    @Test
    void rejectsMissingCriterionHeaderAndGeneratesValidTemplate() {
        String missingHeaderCsv = "respondent_id,alternative_code,C1,C2\nR01,A1,4.0,4.0\n";
        assertThrows(ValidationException.class, () ->
                csvService.parseAndAggregate(new StringReader(missingHeaderCsv), 1L, alternatives, criteria));

        String template = csvService.generateCsvTemplate(criteria, alternatives);
        assertTrue(template.startsWith("respondent_id,alternative_code,C1,C2,C3,C4,C5"));
        assertTrue(template.contains("R001,A1,4.00,4.00,4.00,4.00,4.00"));
        assertTrue(template.contains("R002,A2,4.00,4.00,4.00,4.00,4.00"));
    }
}

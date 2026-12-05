package com.grandwhiz.spk.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grandwhiz.spk.model.ImportPreviewResult;
import com.grandwhiz.spk.model.ServiceUnit;
import com.grandwhiz.spk.model.ServqualCriterion;
import com.grandwhiz.spk.model.SourceType;
import com.grandwhiz.spk.util.ValidationException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ImportParserServiceTest {

    @TempDir
    Path tempDir;

    private ImportParserService parser;
    private List<ServiceUnit> units;
    private List<ServqualCriterion> criteria;

    @BeforeEach
    void setUp() {
        parser = new ImportParserService();
        units = List.of(
                new ServiceUnit(1, "A1", "Pelayanan Front Office", "", true, 1),
                new ServiceUnit(2, "A2", "Pelayanan Kamar dan Housekeeping", "", true, 2),
                new ServiceUnit(3, "A3", "Pelayanan Restoran dan Sarapan", "", true, 3),
                new ServiceUnit(4, "A4", "Pelayanan Room Service 24 Jam", "", true, 4),
                new ServiceUnit(5, "A5", "Pelayanan Fasilitas Rekreasi dan Kebugaran", "", true, 5),
                new ServiceUnit(6, "A6", "Pelayanan Ruang Pertemuan dan Banquet", "", true, 6));
        criteria = List.of(
                new ServqualCriterion(1, "C1", "Tangibles", "BENEFIT", ""),
                new ServqualCriterion(2, "C2", "Reliability", "BENEFIT", ""),
                new ServqualCriterion(3, "C3", "Responsiveness", "BENEFIT", ""),
                new ServqualCriterion(4, "C4", "Assurance", "BENEFIT", ""),
                new ServqualCriterion(5, "C5", "Empathy", "BENEFIT", ""));
    }

    @Test
    void parsesCommaAndSemicolonCsvWithUtf8Bom() throws Exception {
        String csv = "\uFEFFrespondent_code;service_unit_code;C1;C2;C3;C4;C5\n"
                + "R01;A1;5;4;4;5;4\n"
                + "R01;A2;4;4;4;4;3\n";
        ImportPreviewResult res = parser.parseCsvReader(new StringReader(csv), "test.csv", units, criteria, null);
        assertFalse(res.hasErrors());
        assertEquals(2, res.validRows().size());
        assertEquals(1, res.uniqueRespondentCount());
    }

    @Test
    void rejectsDecimalsOutOfRangeUnknownUnitsAndDuplicatesAtomically() throws Exception {
        String csv = """
                respondent_code,service_unit_code,C1,C2,C3,C4,C5
                R01,A1,4,4,4,4,4
                R02,A9,4,4,4,4,4
                R03,A2,4.5,4,4,4,4
                R04,A2,6,abc,4,4,4
                R01,A1,5,5,5,5,5
                """;
        ImportPreviewResult res = parser.parseCsvReader(new StringReader(csv), "bad.csv", units, criteria, null);
        assertTrue(res.hasErrors());
        assertEquals(5, res.totalDataRows());
        assertEquals(1, res.validRows().size());
        assertEquals(4, res.errorMessages().size());
        assertTrue(res.errorMessages().get(0).contains("Baris 3"));
        assertTrue(res.errorMessages().get(1).contains("Baris 4"));
        assertTrue(res.errorMessages().get(2).contains("Baris 5"));
        assertTrue(res.errorMessages().get(3).contains("Baris 6"));
    }

    @Test
    void writesAndReadsXlsxTemplateRoundTrip() throws Exception {
        Path xlsx = tempDir.resolve("templat.xlsx");
        parser.writeTemplateXlsx(xlsx, units);
        assertTrue(Files.isRegularFile(xlsx));

        ImportPreviewResult res = parser.parseFile(xlsx, units, criteria, null);
        assertEquals(SourceType.XLSX, res.sourceType());
        assertFalse(res.hasErrors());
        assertEquals(6, res.validRows().size());
    }

    @Test
    void buildsAndVerifiesBab4XlsxFromGrandWhizCsvIfPresent() throws Exception {
        Path bab4Csv = Path.of("..", "data_kuesioner_grandwhiz_import.csv").normalize();
        if (!Files.isRegularFile(bab4Csv)) {
            bab4Csv = Path.of("data_kuesioner_grandwhiz_import.csv");
        }
        if (!Files.isRegularFile(bab4Csv)) {
            return;
        }
        Path sampleXlsx = Path.of("samples", "data_kuesioner_bab4_50resp.xlsx");
        parser.convertCsvToXlsx(bab4Csv, sampleXlsx, units);
        Path rootXlsx = bab4Csv.getParent().resolve("data_kuesioner_bab4_50resp.xlsx");
        parser.convertCsvToXlsx(bab4Csv, rootXlsx, units);

        ImportPreviewResult parsed = parser.parseFile(sampleXlsx, units, criteria, null);
        assertFalse(parsed.hasErrors(), "XLSX BAB IV tidak boleh memiliki galat: " + parsed.errorMessages());
        assertEquals(300, parsed.validRows().size());
        assertEquals(50, parsed.uniqueRespondentCount());
    }

    @Test
    void buildsDynamicHeadersAndRoundTripsSixCriteriaCsvAndXlsxTemplates() throws Exception {
        List<ServqualCriterion> sixCriteria = new ArrayList<>(criteria);
        sixCriteria.add(new ServqualCriterion(6, "C6", "Waktu Tunggu Layanan", "COST", 70, true, 6, ""));

        String[] headers = ImportParserService.buildHeaders(sixCriteria);
        assertArrayEquals(
                new String[]{"respondent_code", "service_unit_code", "C1", "C2", "C3", "C4", "C5", "C6"},
                headers);

        Path csvTemplate = tempDir.resolve("template_6c.csv");
        Path xlsxTemplate = tempDir.resolve("template_6c.xlsx");
        parser.writeTemplateCsv(csvTemplate, units, sixCriteria);
        parser.writeTemplateXlsx(xlsxTemplate, units, sixCriteria);

        ImportPreviewResult csvRes = parser.parseFile(csvTemplate, units, sixCriteria, null);
        assertFalse(csvRes.hasErrors());
        assertEquals(6, csvRes.validRows().size());
        assertEquals(6, csvRes.validRows().getFirst().scores().length);

        ImportPreviewResult xlsxRes = parser.parseFile(xlsxTemplate, units, sixCriteria, null);
        assertFalse(xlsxRes.hasErrors());
        assertEquals(6, xlsxRes.validRows().size());
        assertEquals(6, xlsxRes.validRows().getFirst().scores().length);

        String incompleteCsv = "respondent_code,service_unit_code,C1,C2,C3,C4,C5\nR01,A1,4,4,4,4,4\n";
        assertThrows(ValidationException.class,
                () -> parser.parseCsvReader(new StringReader(incompleteCsv), "kurang_kolom.csv", units, sixCriteria, null));
    }
}

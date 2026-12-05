package com.grandwhiz.spk.service;

import com.grandwhiz.spk.model.ImportPreviewResult;
import com.grandwhiz.spk.model.ImportRowEntry;
import com.grandwhiz.spk.model.ServiceUnit;
import com.grandwhiz.spk.model.ServqualCriterion;
import com.grandwhiz.spk.model.SourceType;
import com.grandwhiz.spk.util.ValidationException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntConsumer;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/**
 * Parser dan pembuat templat berkas kuesioner berformat {@code .csv} dan {@code .xlsx}
 * dengan kolom dinamis mengikuti seluruh kriteria penilaian aktif (>= 2 kriteria).
 */
public class ImportParserService {

    public static final String[] STANDARD_HEADERS = {
        "respondent_code", "service_unit_code", "C1", "C2", "C3", "C4", "C5"
    };

    public static String[] buildHeaders(List<ServqualCriterion> criteria) {
        if (criteria == null || criteria.isEmpty()) {
            return STANDARD_HEADERS.clone();
        }
        String[] headers = new String[2 + criteria.size()];
        headers[0] = "respondent_code";
        headers[1] = "service_unit_code";
        for (int i = 0; i < criteria.size(); i++) {
            headers[2 + i] = criteria.get(i).code();
        }
        return headers;
    }

    public ImportPreviewResult parseFile(
            Path filePath,
            List<ServiceUnit> activeUnits,
            List<ServqualCriterion> criteria,
            IntConsumer progressCallback) {
        if (filePath == null || !Files.isRegularFile(filePath)) {
            throw new ValidationException("Berkas impor tidak ditemukan: " + filePath);
        }
        String fileName = filePath.getFileName().toString();
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".xlsx")) {
            try (InputStream is = Files.newInputStream(filePath)) {
                return parseXlsxStream(is, fileName, activeUnits, criteria, progressCallback);
            } catch (IOException ex) {
                throw new ValidationException("Gagal membaca berkas Excel (.xlsx): " + ex.getMessage());
            }
        }
        if (lower.endsWith(".csv")) {
            try (BufferedReader reader = Files.newBufferedReader(filePath, StandardCharsets.UTF_8)) {
                return parseCsvReader(reader, fileName, activeUnits, criteria, progressCallback);
            } catch (IOException ex) {
                throw new ValidationException("Gagal membaca berkas CSV: " + ex.getMessage());
            }
        }
        throw new ValidationException("Format berkas harus .csv atau .xlsx.");
    }

    public ImportPreviewResult parseCsvReader(
            Reader rawReader,
            String fileName,
            List<ServiceUnit> activeUnits,
            List<ServqualCriterion> criteria,
            IntConsumer progressCallback) throws IOException {
        String content = readAllStripBom(rawReader);
        if (content.isBlank()) {
            throw new ValidationException("Berkas CSV kosong.");
        }
        char delimiter = detectDelimiter(content);
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setDelimiter(delimiter)
                .setTrim(true)
                .setIgnoreEmptyLines(true)
                .build();

        List<String[]> rawRows = new ArrayList<>();
        try (CSVParser parser = CSVParser.parse(new StringReader(content), format)) {
            for (CSVRecord rec : parser) {
                String[] cells = new String[rec.size()];
                for (int i = 0; i < rec.size(); i++) {
                    cells[i] = rec.get(i);
                }
                if (!isBlankRow(cells)) {
                    rawRows.add(cells);
                }
            }
        }
        return validateParsedRows(SourceType.CSV, fileName, rawRows, activeUnits, criteria, progressCallback);
    }

    public ImportPreviewResult parseXlsxStream(
            InputStream inputStream,
            String fileName,
            List<ServiceUnit> activeUnits,
            List<ServqualCriterion> criteria,
            IntConsumer progressCallback) throws IOException {
        int minCols = 2 + (criteria != null ? criteria.size() : 5);
        List<String[]> rawRows = new ArrayList<>();
        DataFormatter formatter = new DataFormatter();
        try (Workbook workbook = new XSSFWorkbook(inputStream)) {
            if (workbook.getNumberOfSheets() == 0) {
                throw new ValidationException("Berkas Excel (.xlsx) tidak memiliki worksheet.");
            }
            Sheet sheet = workbook.getSheetAt(0);
            int lastRow = sheet.getLastRowNum();
            for (int r = 0; r <= lastRow; r++) {
                Row row = sheet.getRow(r);
                if (row == null) {
                    continue;
                }
                int cellCount = Math.max(minCols, row.getLastCellNum());
                String[] cells = new String[cellCount];
                for (int c = 0; c < cellCount; c++) {
                    Cell cell = row.getCell(c);
                    cells[c] = readCellAsCleanString(cell, formatter);
                }
                if (!isBlankRow(cells)) {
                    rawRows.add(cells);
                }
            }
        }
        return validateParsedRows(SourceType.XLSX, fileName, rawRows, activeUnits, criteria, progressCallback);
    }

    public void writeTemplateCsv(Path targetPath, List<ServiceUnit> activeUnits) throws IOException {
        writeTemplateCsv(targetPath, activeUnits, defaultFiveCriteria());
    }

    public void writeTemplateCsv(
            Path targetPath,
            List<ServiceUnit> activeUnits,
            List<ServqualCriterion> activeCriteria) throws IOException {
        if (targetPath.getParent() != null) {
            Files.createDirectories(targetPath.getParent());
        }
        String[] headers = buildHeaders(activeCriteria);
        CSVFormat format = CSVFormat.DEFAULT.builder().setHeader(headers).build();
        try (var writer = Files.newBufferedWriter(targetPath, StandardCharsets.UTF_8);
             CSVPrinter printer = new CSVPrinter(writer, format)) {
            for (ServiceUnit unit : activeUnits) {
                Object[] record = new Object[headers.length];
                record[0] = "R01";
                record[1] = unit.code();
                for (int j = 0; j < activeCriteria.size(); j++) {
                    record[2 + j] = 4;
                }
                printer.printRecord(record);
            }
        }
    }

    public void writeTemplateXlsx(Path targetPath, List<ServiceUnit> activeUnits) throws IOException {
        writeTemplateXlsx(targetPath, activeUnits, defaultFiveCriteria());
    }

    public void writeTemplateXlsx(
            Path targetPath,
            List<ServiceUnit> activeUnits,
            List<ServqualCriterion> activeCriteria) throws IOException {
        String[] headers = buildHeaders(activeCriteria);
        List<String[]> sampleRows = new ArrayList<>();
        for (ServiceUnit unit : activeUnits) {
            String[] row = new String[headers.length];
            row[0] = "R01";
            row[1] = unit.code();
            for (int j = 0; j < activeCriteria.size(); j++) {
                row[2 + j] = "4";
            }
            sampleRows.add(row);
        }
        writeRowsToXlsx(targetPath, "Data_Kuesioner", headers, sampleRows, activeUnits, activeCriteria);
    }

    public void convertCsvToXlsx(Path csvPath, Path xlsxTarget, List<ServiceUnit> activeUnits) throws IOException {
        convertCsvToXlsx(csvPath, xlsxTarget, activeUnits, defaultFiveCriteria());
    }

    public void convertCsvToXlsx(
            Path csvPath,
            Path xlsxTarget,
            List<ServiceUnit> activeUnits,
            List<ServqualCriterion> criteria) throws IOException {
        String content = Files.readString(csvPath, StandardCharsets.UTF_8);
        if (!content.isEmpty() && content.charAt(0) == '\uFEFF') {
            content = content.substring(1);
        }
        char delimiter = detectDelimiter(content);
        String[] headers = buildHeaders(criteria);
        List<String[]> rows = new ArrayList<>();
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setDelimiter(delimiter)
                .setTrim(true)
                .setIgnoreEmptyLines(true)
                .build();
        try (CSVParser parser = CSVParser.parse(new StringReader(content), format)) {
            boolean first = true;
            for (CSVRecord rec : parser) {
                if (first) {
                    first = false;
                    continue;
                }
                String[] arr = new String[headers.length];
                for (int i = 0; i < headers.length; i++) {
                    arr[i] = i < rec.size() ? rec.get(i).trim() : "";
                }
                rows.add(arr);
            }
        }
        writeRowsToXlsx(xlsxTarget, "Kuesioner_BAB4", headers, rows, activeUnits, criteria);
    }

    private void writeRowsToXlsx(
            Path targetPath,
            String sheetName,
            String[] headers,
            List<String[]> dataRows,
            List<ServiceUnit> activeUnits,
            List<ServqualCriterion> activeCriteria) throws IOException {
        if (targetPath.getParent() != null) {
            Files.createDirectories(targetPath.getParent());
        }
        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet(sheetName);
            CellStyle headerStyle = wb.createCellStyle();
            headerStyle.setFillForegroundColor(new XSSFColor(new java.awt.Color(1, 48, 92), null));
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setBorderBottom(BorderStyle.THIN);
            Font headerFont = wb.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);

            CellStyle intStyle = wb.createCellStyle();
            intStyle.setAlignment(HorizontalAlignment.CENTER);

            Row headerRow = sheet.createRow(0);
            for (int c = 0; c < headers.length; c++) {
                Cell cell = headerRow.createCell(c);
                cell.setCellValue(headers[c]);
                cell.setCellStyle(headerStyle);
            }

            int rIdx = 1;
            for (String[] data : dataRows) {
                Row row = sheet.createRow(rIdx++);
                row.createCell(0).setCellValue(data[0]);
                row.createCell(1).setCellValue(data[1]);
                for (int c = 2; c < headers.length; c++) {
                    Cell cell = row.createCell(c);
                    cell.setCellValue(Integer.parseInt(data[c].trim()));
                    cell.setCellStyle(intStyle);
                }
            }
            for (int c = 0; c < headers.length; c++) {
                sheet.autoSizeColumn(c);
                sheet.setColumnWidth(c, Math.max(sheet.getColumnWidth(c) + 512, 3200));
            }

            Sheet infoSheet = wb.createSheet("Panduan_Format");
            infoSheet.createRow(0).createCell(0).setCellValue("Kolom wajib Sheet 1: " + String.join(", ", headers));
            infoSheet.createRow(1).createCell(0).setCellValue("Nilai tiap kriteria wajib bilangan bulat skala 1 sampai 5.");
            int infoRow = 3;
            infoSheet.createRow(infoRow++).createCell(0).setCellValue("Daftar Kriteria Penilaian Aktif:");
            for (ServqualCriterion crit : activeCriteria) {
                Row r = infoSheet.createRow(infoRow++);
                r.createCell(0).setCellValue(crit.code());
                r.createCell(1).setCellValue(crit.name());
                r.createCell(2).setCellValue(crit.getAttributeLabel());
            }
            infoRow++;
            infoSheet.createRow(infoRow++).createCell(0).setCellValue("Daftar Kode Unit Pelayanan Aktif:");
            for (ServiceUnit unit : activeUnits) {
                Row r = infoSheet.createRow(infoRow++);
                r.createCell(0).setCellValue(unit.code());
                r.createCell(1).setCellValue(unit.name());
            }
            infoSheet.autoSizeColumn(0);
            infoSheet.autoSizeColumn(1);
            infoSheet.autoSizeColumn(2);

            try (OutputStream os = Files.newOutputStream(targetPath)) {
                wb.write(os);
            }
        }
    }

    private ImportPreviewResult validateParsedRows(
            SourceType sourceType,
            String fileName,
            List<String[]> rawRows,
            List<ServiceUnit> activeUnits,
            List<ServqualCriterion> criteria,
            IntConsumer progressCallback) {
        if (rawRows.size() < 2) {
            throw new ValidationException("Berkas harus memuat baris header dan minimal 1 baris data.");
        }
        if (criteria == null || criteria.size() < 2) {
            throw new ValidationException("Minimal dua kriteria penilaian aktif wajib tersedia.");
        }

        Map<String, ServiceUnit> unitByCode = new HashMap<>();
        for (ServiceUnit unit : activeUnits) {
            unitByCode.put(unit.code().toUpperCase(), unit);
        }

        String[] header = rawRows.get(0);
        ColumnIndex colIdx = resolveColumnIndices(header, criteria);

        List<ImportRowEntry> allRows = new ArrayList<>();
        List<ImportRowEntry> validRows = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        Set<String> seenPairs = new HashSet<>();
        Set<String> uniqueRespondents = new LinkedHashSet<>();

        int m = criteria.size();
        int dataTotal = rawRows.size() - 1;
        for (int i = 1; i < rawRows.size(); i++) {
            int excelLine = i + 1;
            String[] row = rawRows.get(i);
            String respCode = getCell(row, colIdx.respondentIdx).trim().toUpperCase();
            String unitCode = getCell(row, colIdx.unitIdx).trim().toUpperCase();

            List<String> rowErrors = new ArrayList<>();
            if (respCode.isEmpty()) {
                rowErrors.add("kode responden kosong");
            }
            if (unitCode.isEmpty() || !unitByCode.containsKey(unitCode)) {
                rowErrors.add("kode unit '" + (unitCode.isEmpty() ? "(kosong)" : unitCode) + "' tidak aktif atau tidak dikenal");
            }
            if (!respCode.isEmpty() && !unitCode.isEmpty()) {
                String pairKey = respCode + "|" + unitCode;
                if (!seenPairs.add(pairKey)) {
                    rowErrors.add("duplikasi responden " + respCode + " pada unit " + unitCode);
                }
            }

            int[] scores = new int[m];
            for (int j = 0; j < m; j++) {
                String rawScore = getCell(row, colIdx.criteriaIndices[j]).trim();
                Integer parsed = parseStrictLikertInteger(rawScore);
                if (parsed == null) {
                    rowErrors.add("kolom " + criteria.get(j).code() + " ('" + rawScore + "') harus bilangan bulat 1-5");
                } else {
                    scores[j] = parsed;
                }
            }

            boolean valid = rowErrors.isEmpty();
            String errText = valid ? "" : ("Baris " + excelLine + ": " + String.join("; ", rowErrors));
            ImportRowEntry entry = new ImportRowEntry(
                    excelLine, respCode, unitCode, scores, valid, errText);
            allRows.add(entry);
            if (valid) {
                validRows.add(entry);
                uniqueRespondents.add(respCode);
            } else {
                errors.add(errText);
            }

            if (progressCallback != null && dataTotal > 0) {
                int pct = (int) Math.min(100, Math.round((i * 100.0) / dataTotal));
                progressCallback.accept(pct);
            }
        }
        return new ImportPreviewResult(sourceType, fileName, allRows, validRows, errors, uniqueRespondents.size());
    }

    private static ColumnIndex resolveColumnIndices(String[] header, List<ServqualCriterion> criteria) {
        Map<String, Integer> map = new HashMap<>();
        for (int i = 0; i < header.length; i++) {
            String key = header[i] == null ? "" : header[i].trim().toLowerCase();
            map.put(key, i);
        }
        Integer respIdx = firstMatch(map, "respondent_code", "respondent_id", "kode_responden");
        Integer unitIdx = firstMatch(map, "service_unit_code", "unit_code", "alternative_code", "kode_unit");
        if (respIdx == null || unitIdx == null) {
            throw new ValidationException(
                    "Header berkas wajib memuat kolom respondent_code dan service_unit_code (atau unit_code).");
        }
        int[] critIdx = new int[criteria.size()];
        for (int j = 0; j < criteria.size(); j++) {
            String key = criteria.get(j).code().trim().toLowerCase();
            Integer idx = map.get(key);
            if (idx == null) {
                throw new ValidationException("Header berkas tidak memiliki kolom kriteria " + criteria.get(j).code() + ".");
            }
            critIdx[j] = idx;
        }
        return new ColumnIndex(respIdx, unitIdx, critIdx);
    }

    private static List<ServqualCriterion> defaultFiveCriteria() {
        return List.of(
                new ServqualCriterion(1, "C1", "Tangibles (Bukti Fisik)", "BENEFIT", ""),
                new ServqualCriterion(2, "C2", "Reliability (Keandalan)", "BENEFIT", ""),
                new ServqualCriterion(3, "C3", "Responsiveness (Daya Tanggap)", "BENEFIT", ""),
                new ServqualCriterion(4, "C4", "Assurance (Jaminan)", "BENEFIT", ""),
                new ServqualCriterion(5, "C5", "Empathy (Empati)", "BENEFIT", ""));
    }

    private static Integer firstMatch(Map<String, Integer> map, String... candidates) {
        for (String c : candidates) {
            if (map.containsKey(c)) {
                return map.get(c);
            }
        }
        return null;
    }

    private static Integer parseStrictLikertInteger(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String clean = raw.trim();
        try {
            if (clean.matches("[1-5]")) {
                return Integer.parseInt(clean);
            }
            if (clean.matches("\\d+(\\.0+)?")) {
                int val = (int) Double.parseDouble(clean);
                return (val >= 1 && val <= 5) ? val : null;
            }
        } catch (NumberFormatException ignored) {
        }
        return null;
    }

    private static String readCellAsCleanString(Cell cell, DataFormatter formatter) {
        if (cell == null) {
            return "";
        }
        if (cell.getCellType() == CellType.NUMERIC) {
            double num = cell.getNumericCellValue();
            if (Math.floor(num) == num && !Double.isInfinite(num)) {
                return String.valueOf((long) num);
            }
            return String.valueOf(num);
        }
        return formatter.formatCellValue(cell).trim();
    }

    private static String readAllStripBom(Reader reader) throws IOException {
        StringBuilder sb = new StringBuilder();
        char[] buf = new char[4096];
        int n;
        while ((n = reader.read(buf)) != -1) {
            sb.append(buf, 0, n);
        }
        if (!sb.isEmpty() && sb.charAt(0) == '\uFEFF') {
            sb.deleteCharAt(0);
        }
        return sb.toString();
    }

    private static char detectDelimiter(String content) {
        int newline = content.indexOf('\n');
        String firstLine = newline >= 0 ? content.substring(0, newline) : content;
        int commas = countChar(firstLine, ',');
        int semis = countChar(firstLine, ';');
        return semis > commas ? ';' : ',';
    }

    private static int countChar(String s, char target) {
        int cnt = 0;
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == target) {
                cnt++;
            }
        }
        return cnt;
    }

    private static boolean isBlankRow(String[] cells) {
        for (String c : cells) {
            if (c != null && !c.isBlank()) {
                return false;
            }
        }
        return true;
    }

    private static String getCell(String[] row, int idx) {
        return (idx >= 0 && idx < row.length && row[idx] != null) ? row[idx] : "";
    }

    private record ColumnIndex(int respondentIdx, int unitIdx, int[] criteriaIndices) {
    }
}

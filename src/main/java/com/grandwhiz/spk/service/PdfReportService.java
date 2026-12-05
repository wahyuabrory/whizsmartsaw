package com.grandwhiz.spk.service;

import com.grandwhiz.spk.config.AppConfig;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.PeriodWeight;
import com.grandwhiz.spk.model.SawCalculationCriterionValue;
import com.grandwhiz.spk.model.SawCalculationDetail;
import com.grandwhiz.spk.model.SmartSawOutput;
import com.grandwhiz.spk.util.DataAccessException;
import com.grandwhiz.spk.util.NumberFormatUtil;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;

/**
 * Pembangkit Laporan Evaluasi Tingkat Kepuasan Layanan formal tingkat manajemen berformat PDF A4
 * dalam struktur enam bagian berbasis data aktual sesuai kaidah EYD V.
 */
public class PdfReportService {

    private static final Color NAVY = new Color(1, 48, 92);
    private static final Color SOFT_BLUE = new Color(239, 246, 255);
    private static final Color SUBTLE_ROW = new Color(248, 250, 252);
    private static final Color BORDER_SLATE = new Color(203, 213, 225);
    private static final Color TEXT_DARK = new Color(15, 23, 42);
    private static final Color TEXT_MUTED = new Color(71, 85, 105);

    private static final Locale ID_LOCALE = Locale.forLanguageTag("id-ID");
    private static final ZoneId WIB_ZONE = ZoneId.of("Asia/Jakarta");
    private static final DateTimeFormatter DATE_ID_FMT =
            DateTimeFormatter.ofPattern("d MMMM yyyy", ID_LOCALE);

    private static String fmtScore(double value) {
        return String.format(ID_LOCALE, "%.2f", NumberFormatUtil.round(value, 2));
    }

    private static String fmtDec4(double value) {
        return String.format(ID_LOCALE, "%.4f", NumberFormatUtil.round(value, 4));
    }

    private static String fmtPercent(double weightRatio) {
        return String.format(ID_LOCALE, "%.2f%%", NumberFormatUtil.round(weightRatio * 100.0, 2));
    }

    public Path exportOfficialReport(
            AppConfig config,
            EvaluationPeriod period,
            SmartSawOutput output,
            Path targetFile) {
        if (period == null || output == null || output.rankedDetails().isEmpty()) {
            throw new DataAccessException("Data hasil penilaian belum tersedia untuk dicetak ke PDF.");
        }
        try {
            if (targetFile.getParent() != null) {
                Files.createDirectories(targetFile.getParent());
            }

            Document doc = new Document(PageSize.A4, 34, 34, 28, 36);
            try (OutputStream os = Files.newOutputStream(targetFile)) {
                PdfWriter writer = PdfWriter.getInstance(doc, os);
                writer.setPageEvent(new PageNumberFooterEvent());
                doc.open();

                Font fTitle = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13.5f, NAVY);
                Font fSection = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10.5f, NAVY);
                Font fSubSection = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.2f, NAVY);
                Font fBody = FontFactory.getFont(FontFactory.HELVETICA, 8.6f, TEXT_DARK);
                Font fBodyBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.6f, TEXT_DARK);
                Font fMetaLbl = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.2f, TEXT_MUTED);
                Font fMetaVal = FontFactory.getFont(FontFactory.HELVETICA, 8.2f, TEXT_DARK);
                Font fTh = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f, Color.WHITE);
                Font fTd = FontFactory.getFont(FontFactory.HELVETICA, 7.5f, TEXT_DARK);
                Font fTdBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f, TEXT_DARK);

                LocalDate reportDate = resolveReportDate(output);
                String reportDateStr = DATE_ID_FMT.format(reportDate);
                String docNumber = buildDocumentNumber(period);

                addLetterheadAndMetadata(doc, config, period, docNumber, reportDateStr, fTitle, fMetaLbl, fMetaVal, fBodyBold);
                addExecutiveSummarySection(doc, period, output, fSection, fBody, fBodyBold);
                addScopeAndMethodologySection(doc, period, output, fSection, fBody, fBodyBold);
                addRecapitulationTablesSection(doc, output, fSection, fSubSection, fTh, fTd, fTdBold);
                addEvaluativeAnalysisSection(doc, output, fSection, fSubSection, fBody, fBodyBold);
                addActionPlanSection(doc, period, output, reportDate, fSection, fBody, fTh, fTd, fTdBold);
                addApprovalSection(doc, config, reportDateStr, fSection, fBody, fBodyBold);

                doc.close();
            }
            return targetFile;
        } catch (Exception ex) {
            throw new DataAccessException("Gagal membuat laporan PDF: " + ex.getMessage(), ex);
        }
    }

    private static LocalDate resolveReportDate(SmartSawOutput output) {
        if (output.runMeta() != null && output.runMeta().executedAt() != null) {
            return output.runMeta().executedAt().atZone(WIB_ZONE).toLocalDate();
        }
        return LocalDate.now(WIB_ZONE);
    }

    private static String buildDocumentNumber(EvaluationPeriod period) {
        String safeCode = period.periodCode().replaceAll("[^A-Za-z0-9_-]", "");
        return "LKP-GWPS/" + safeCode + "/01";
    }

    private static String formatCriterionFull(PeriodWeight pw) {
        return pw.criteriaCode() + " - " + pw.criteriaName();
    }

    private static String formatCriterionFullByCode(List<PeriodWeight> weights, String code) {
        for (PeriodWeight w : weights) {
            if (w.criteriaCode().equalsIgnoreCase(code)) {
                return formatCriterionFull(w);
            }
        }
        return code;
    }

    private static String resolveActualTypesLabel(List<PeriodWeight> weights) {
        boolean hasBenefit = weights.stream().anyMatch(PeriodWeight::isBenefit);
        boolean hasCost = weights.stream().anyMatch(PeriodWeight::isCost);
        if (hasBenefit && hasCost) {
            return "Benefit dan Cost";
        }
        return hasCost ? "Cost" : "Benefit";
    }

    private void addLetterheadAndMetadata(
            Document doc,
            AppConfig config,
            EvaluationPeriod period,
            String docNumber,
            String reportDateStr,
            Font fTitle,
            Font fMetaLbl,
            Font fMetaVal,
            Font fBodyBold) throws Exception {
        PdfPTable header = new PdfPTable(new float[]{1.25f, 4.75f});
        header.setWidthPercentage(100);
        header.setSpacingAfter(6);

        PdfPCell logoCell = new PdfPCell();
        logoCell.setBorder(Rectangle.BOTTOM);
        logoCell.setBorderColorBottom(NAVY);
        logoCell.setBorderWidthBottom(1.6f);
        logoCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        logoCell.setPaddingBottom(8);
        String logoPath = config.getPdfHotelLogoClasspath();
        try (InputStream is = PdfReportService.class.getResourceAsStream(logoPath)) {
            if (is != null) {
                Image img = Image.getInstance(is.readAllBytes());
                img.scaleToFit(94, 68);
                logoCell.addElement(img);
            }
        } catch (IOException ignored) {
        }
        header.addCell(logoCell);

        PdfPCell titleCell = new PdfPCell();
        titleCell.setBorder(Rectangle.BOTTOM);
        titleCell.setBorderColorBottom(NAVY);
        titleCell.setBorderWidthBottom(1.6f);
        titleCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        titleCell.setPaddingBottom(8);

        Paragraph titlePara = new Paragraph("LAPORAN EVALUASI TINGKAT KEPUASAN LAYANAN", fTitle);
        titlePara.setSpacingAfter(4);
        titleCell.addElement(titlePara);

        PdfPTable meta = new PdfPTable(new float[]{1.25f, 3.55f});
        meta.setWidthPercentage(100);
        addMetaRow(meta, "Unit / Instansi", config.getHotelName() + " - " + config.getHotelAddress(), fMetaLbl, fMetaVal);
        addMetaRow(meta, "Nomor Dokumen", docNumber, fMetaLbl, fMetaVal);
        addMetaRow(meta, "Periode Evaluasi", formatPeriodLabel(period), fMetaLbl, fMetaVal);
        addMetaRow(meta, "Tanggal Laporan", reportDateStr, fMetaLbl, fMetaVal);
        addMetaRow(meta, "Status Dokumen",
                period.isFinal() ? "Final" : "Draf (Pratinjau Sebelum Finalisasi)",
                fMetaLbl, fBodyBold);
        titleCell.addElement(meta);
        header.addCell(titleCell);

        doc.add(header);
    }

    private static String formatPeriodLabel(EvaluationPeriod period) {
        String base = period.periodCode() + " (" + period.periodName() + ")";
        if (period.startDate() != null && period.endDate() != null) {
            return base + " | " + DATE_ID_FMT.format(period.startDate())
                    + " s.d. " + DATE_ID_FMT.format(period.endDate());
        }
        return base;
    }

    private static void addMetaRow(PdfPTable meta, String label, String value, Font fLbl, Font fVal) {
        PdfPCell c1 = new PdfPCell(new Phrase(label + " :", fLbl));
        c1.setBorder(Rectangle.NO_BORDER);
        c1.setPadding(1.5f);
        PdfPCell c2 = new PdfPCell(new Phrase(value, fVal));
        c2.setBorder(Rectangle.NO_BORDER);
        c2.setPadding(1.5f);
        meta.addCell(c1);
        meta.addCell(c2);
    }

    private void addSectionTitle(Document doc, String text, Font font) throws Exception {
        Paragraph p = new Paragraph(text, font);
        p.setSpacingBefore(7);
        p.setSpacingAfter(3);
        doc.add(p);
    }

    private void addSubSectionTitle(Document doc, String text, Font font) throws Exception {
        Paragraph p = new Paragraph(text, font);
        p.setSpacingBefore(5);
        p.setSpacingAfter(2);
        doc.add(p);
    }

    private static Paragraph bodyParagraph(String text, Font font, float spacingAfter) {
        Paragraph p = new Paragraph(text, font);
        p.setLeading(11.8f);
        p.setAlignment(Element.ALIGN_JUSTIFIED);
        p.setSpacingAfter(spacingAfter);
        return p;
    }

    private void addExecutiveSummarySection(
            Document doc,
            EvaluationPeriod period,
            SmartSawOutput output,
            Font fSection,
            Font fBody,
            Font fBodyBold) throws Exception {
        addSectionTitle(doc, "1. Ringkasan Eksekutif", fSection);

        List<SawCalculationDetail> ranked = output.rankedDetails();
        List<PeriodWeight> weights = output.weights();
        SawCalculationDetail top = output.getTopRanked();
        SawCalculationDetail bottom = output.getBottomRanked();

        double gap = top.preferenceScore() - bottom.preferenceScore();
        WeaknessPattern dominantPattern = detectDominantWeakness(ranked, weights);
        PeriodWeight topWeight = findHighestWeight(weights);

        String summary = String.format(ID_LOCALE,
                "Evaluasi kepuasan tamu pada periode %s mencakup %d unit layanan dengan penilaian berbasis %d kriteria (%s). "
                        + "Capaian skor preferensi akhir berada pada rentang %s sampai dengan %s dengan rata-rata keseluruhan %s. "
                        + "Kesenjangan kinerja antara peringkat pertama (%s - %s) dan peringkat terbawah (%s - %s) tercatat sebesar %s poin preferensi. "
                        + "Secara lintas unit, kelemahan paling dominan terpusat pada kriteria %s yang menjadi skor terendah di %d dari %d unit layanan.",
                period.periodName(),
                ranked.size(),
                weights.size(),
                resolveActualTypesLabel(weights),
                fmtDec4(bottom.preferenceScore()),
                fmtDec4(top.preferenceScore()),
                fmtDec4(output.averagePreferenceScore()),
                top.unitCode(), top.unitNameSnapshot(),
                bottom.unitCode(), bottom.unitNameSnapshot(),
                fmtDec4(gap),
                formatCriterionFullByCode(weights, dominantPattern.code()),
                dominantPattern.count(),
                ranked.size());
        doc.add(bodyParagraph(summary, fBody, 4));

        Paragraph lead = new Paragraph("Keputusan Prioritas Manajemen:", fBodyBold);
        lead.setSpacingAfter(2);
        doc.add(lead);

        String weakBottomFull = formatCriterionFullByCode(weights, bottom.weakestCriteriaCode());
        double bottomWeakRaw = findRawScoreByCode(bottom, weights, bottom.weakestCriteriaCode());
        SawCalculationDetail weakOnPriorityCrit = findLowestOnCriterion(ranked, weights, topWeight.criteriaCode());
        double weakPriorityRaw = findRawScoreByCode(weakOnPriorityCrit, weights, topWeight.criteriaCode());

        doc.add(bodyParagraph(String.format(ID_LOCALE,
                "1) Menetapkan %s - %s (peringkat #%d, skor akhir %s) sebagai fokus intervensi operasional utama, khususnya pada dimensi %s (skor rata-rata %s).",
                bottom.unitCode(), bottom.unitNameSnapshot(), bottom.rankPosition(),
                fmtDec4(bottom.preferenceScore()),
                weakBottomFull, fmtScore(bottomWeakRaw)), fBody, 2));

        doc.add(bodyParagraph(String.format(ID_LOCALE,
                "2) Menyelenggarakan audit standar layanan untuk kriteria berbobot tertinggi %s (proporsi bobot %s) pada %s - %s yang mencatat skor %s.",
                formatCriterionFull(topWeight),
                fmtPercent(topWeight.normalizedWeight()),
                weakOnPriorityCrit.unitCode(), weakOnPriorityCrit.unitNameSnapshot(),
                fmtScore(weakPriorityRaw)), fBody, 2));

        doc.add(bodyParagraph(String.format(ID_LOCALE,
                "3) Mereplikasi standar eksekusi layanan %s - %s kepada unit berperingkat di bawah rata-rata guna mempersempit kesenjangan skor %s pada siklus evaluasi berikutnya.",
                top.unitCode(), top.unitNameSnapshot(), fmtDec4(gap)), fBody, 5));
    }

    private void addScopeAndMethodologySection(
            Document doc,
            EvaluationPeriod period,
            SmartSawOutput output,
            Font fSection,
            Font fBody,
            Font fBodyBold) throws Exception {
        addSectionTitle(doc, "2. Ruang Lingkup & Metodologi Evaluasi", fSection);

        List<SawCalculationDetail> ranked = output.rankedDetails();
        List<PeriodWeight> weights = output.weights();

        String unitNames = ranked.stream()
                .map(d -> d.unitCode() + " - " + d.unitNameSnapshot())
                .collect(Collectors.joining("; "));
        int minResp = ranked.stream().mapToInt(SawCalculationDetail::respondentCount).min().orElse(0);
        int maxResp = ranked.stream().mapToInt(SawCalculationDetail::respondentCount).max().orElse(0);
        String respScope = (minResp == maxResp)
                ? minResp + " responden per unit"
                : minResp + " sampai dengan " + maxResp + " responden per unit";

        boolean hasBenefit = weights.stream().anyMatch(PeriodWeight::isBenefit);
        boolean hasCost = weights.stream().anyMatch(PeriodWeight::isCost);
        String normFormulaDesc;
        if (hasBenefit && hasCost) {
            normFormulaDesc = "rasio terhadap nilai maksimum kolom untuk kriteria Benefit dan rasio nilai minimum terhadap skor unit untuk kriteria Cost";
        } else if (hasCost) {
            normFormulaDesc = "rasio nilai minimum kolom terhadap skor unit untuk seluruh kriteria bertipe Cost";
        } else {
            normFormulaDesc = "rasio skor unit terhadap nilai maksimum kolom untuk seluruh kriteria bertipe Benefit";
        }

        doc.add(bodyParagraph(String.format(ID_LOCALE,
                "Evaluasi ini bertujuan memetakan tingkat kepuasan tamu secara objektif lintas unit pelayanan serta menyusun prioritas perbaikan berbasis skor pada periode %s (%s). "
                        + "Objek penilaian meliputi %d unit layanan (%s) dengan cakupan %s menggunakan skala kepuasan 1 (sangat tidak puas) hingga 5 (sangat puas).",
                period.periodCode(), period.periodName(), ranked.size(), unitNames, respScope), fBody, 3));

        doc.add(bodyParagraph(String.format(ID_LOCALE,
                "Perhitungan menggunakan integrasi SMART-SAW: metode SMART mengonversi bobot prioritas (skala 1-100) menjadi proporsi bobot ternormalisasi berjumlah 1,0000, "
                        + "sedangkan metode SAW menormalisasi nilai rata-rata unit menggunakan %s, lalu menjumlahkan hasil perkalian terbobot menjadi nilai preferensi akhir untuk pemeringkatan unit.",
                normFormulaDesc), fBody, 4));
    }

    private void addRecapitulationTablesSection(
            Document doc,
            SmartSawOutput output,
            Font fSection,
            Font fSubSection,
            Font fTh,
            Font fTd,
            Font fTdBold) throws Exception {
        addSectionTitle(doc, "3. Rekapitulasi Bobot, Skor, dan Pemeringkatan", fSection);

        addSubSectionTitle(doc, "Tabel 3.1 Bobot Prioritas Kriteria", fSubSection);
        addWeightsTable(doc, output.weights(), fTh, fTd, fTdBold);

        addSubSectionTitle(doc, "Tabel 3.2 Skor Rata-rata Dimensi Layanan", fSubSection);
        addDecisionMatrixTable(doc, output.weights(), output.rankedDetails(), fTh, fTd, fTdBold);

        if (output.rankedDetails().size() > 4) {
            doc.newPage();
        }
        addSubSectionTitle(doc, "Tabel 3.3 Matriks Normalisasi dan Peringkat Akhir", fSubSection);
        addNormalizedAndRankingTable(doc, output.weights(), output.rankedDetails(), fTh, fTd, fTdBold);

        addBarChartImage(doc, output);
    }

    private void addWeightsTable(Document doc, List<PeriodWeight> weights, Font fTh, Font fTd, Font fTdBold)
            throws Exception {
        PdfPTable table = new PdfPTable(new float[]{0.8f, 3.0f, 1.15f, 1.25f, 1.3f});
        table.setWidthPercentage(100);
        table.setHeaderRows(1);
        addHeaderCells(table, fTh, "Kode", "Kriteria", "Tipe", "Nilai Bobot", "Proporsi Bobot");

        int sumRaw = 0;
        double sumNorm = 0;
        boolean alt = false;
        for (PeriodWeight w : weights) {
            sumRaw += w.rawWeight();
            sumNorm += w.normalizedWeight();
            Color bg = alt ? SUBTLE_ROW : Color.WHITE;
            addCell(table, w.criteriaCode(), fTdBold, Element.ALIGN_CENTER, bg);
            addCell(table, w.criteriaName(), fTd, Element.ALIGN_LEFT, bg);
            addCell(table, w.getAttributeLabel(), fTdBold, Element.ALIGN_CENTER, bg);
            addCell(table, String.valueOf(w.rawWeight()), fTd, Element.ALIGN_RIGHT, bg);
            addCell(table, fmtDec4(w.normalizedWeight()), fTdBold, Element.ALIGN_RIGHT, bg);
            alt = !alt;
        }
        addCell(table, "Total", fTdBold, Element.ALIGN_CENTER, SOFT_BLUE);
        addCell(table, "Akumulasi " + weights.size() + " Kriteria Aktif", fTdBold, Element.ALIGN_LEFT, SOFT_BLUE);
        addCell(table, "-", fTd, Element.ALIGN_CENTER, SOFT_BLUE);
        addCell(table, String.valueOf(sumRaw), fTdBold, Element.ALIGN_RIGHT, SOFT_BLUE);
        addCell(table, fmtDec4(sumNorm), fTdBold, Element.ALIGN_RIGHT, SOFT_BLUE);
        table.setSpacingAfter(4);
        doc.add(table);
    }

    private void addDecisionMatrixTable(
            Document doc,
            List<PeriodWeight> weights,
            List<SawCalculationDetail> details,
            Font fTh,
            Font fTd,
            Font fTdBold) throws Exception {
        int m = weights.size();
        float[] colWidths = new float[3 + m];
        colWidths[0] = 2.6f;
        colWidths[1] = 1.0f;
        float critW = Math.max(0.75f, 3.8f / Math.max(1, m));
        for (int j = 0; j < m; j++) {
            colWidths[2 + j] = critW;
        }
        colWidths[2 + m] = 1.0f;

        String[] headers = new String[3 + m];
        headers[0] = "Unit Layanan";
        headers[1] = "Responden";
        for (int j = 0; j < m; j++) {
            headers[2 + j] = weights.get(j).criteriaCode();
        }
        headers[2 + m] = "Rata-rata";

        PdfPTable table = new PdfPTable(colWidths);
        table.setWidthPercentage(100);
        table.setHeaderRows(1);
        addHeaderCells(table, fTh, headers);

        boolean alt = false;
        for (SawCalculationDetail d : details) {
            Color bg = alt ? SUBTLE_ROW : Color.WHITE;
            addCell(table, d.unitCode() + " - " + d.unitNameSnapshot(), fTd, Element.ALIGN_LEFT, bg);
            addCell(table, String.valueOf(d.respondentCount()), fTd, Element.ALIGN_RIGHT, bg);
            double[] avgs = d.averagesArray();
            for (int j = 0; j < m; j++) {
                double v = j < avgs.length ? avgs[j] : 0.0;
                addCell(table, fmtScore(v), fTd, Element.ALIGN_RIGHT, bg);
            }
            addCell(table, fmtScore(d.rawMeanXij()), fTdBold, Element.ALIGN_RIGHT, bg);
            alt = !alt;
        }
        table.setSpacingAfter(4);
        doc.add(table);
    }

    private void addNormalizedAndRankingTable(
            Document doc,
            List<PeriodWeight> weights,
            List<SawCalculationDetail> details,
            Font fTh,
            Font fTd,
            Font fTdBold) throws Exception {
        int m = weights.size();
        float[] colWidths = new float[5 + m];
        colWidths[0] = 1.08f;
        colWidths[1] = 1.85f;
        float critW = Math.max(0.70f, 3.45f / Math.max(1, m));
        for (int j = 0; j < m; j++) {
            colWidths[2 + j] = critW;
        }
        colWidths[2 + m] = 0.90f;
        colWidths[3 + m] = 0.96f;
        colWidths[4 + m] = 1.65f;

        String[] headers = new String[5 + m];
        headers[0] = "Peringkat";
        headers[1] = "Unit Layanan";
        for (int j = 0; j < m; j++) {
            PeriodWeight w = weights.get(j);
            headers[2 + j] = w.criteriaCode() + (w.isCost() ? " (Cost)" : "");
        }
        headers[2 + m] = "Skor Akhir";
        headers[3 + m] = "Selisih #1";
        headers[4 + m] = "Aspek Terlemah";

        PdfPTable table = new PdfPTable(colWidths);
        table.setWidthPercentage(100);
        table.setHeaderRows(1);

        Font thTable = m > 5 ? FontFactory.getFont(FontFactory.HELVETICA_BOLD, 6.8f, Color.WHITE)
                : FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.2f, Color.WHITE);
        Font tdTable = m > 5 ? FontFactory.getFont(FontFactory.HELVETICA, 6.8f, TEXT_DARK) : fTd;
        Font tdBoldTable = m > 5 ? FontFactory.getFont(FontFactory.HELVETICA_BOLD, 6.8f, TEXT_DARK) : fTdBold;
        addHeaderCells(table, thTable, headers);

        double topScore = details.isEmpty() ? 0.0 : details.getFirst().preferenceScore();
        for (int i = 0; i < details.size(); i++) {
            SawCalculationDetail d = details.get(i);
            Color bg = (i == 0 || i == details.size() - 1) ? SOFT_BLUE : (i % 2 == 1 ? SUBTLE_ROW : Color.WHITE);
            addCell(table, "#" + d.rankPosition(), tdBoldTable, Element.ALIGN_CENTER, bg);
            addCell(table, d.unitCode() + " - " + d.unitNameSnapshot(), tdBoldTable, Element.ALIGN_LEFT, bg);
            double[] norms = d.normalizedArray();
            for (int j = 0; j < m; j++) {
                double v = j < norms.length ? norms[j] : 0.0;
                addCell(table, fmtDec4(v), tdTable, Element.ALIGN_RIGHT, bg);
            }
            addCell(table, fmtDec4(d.preferenceScore()), tdBoldTable, Element.ALIGN_RIGHT, bg);
            double deltaTop = d.preferenceScore() - topScore;
            String deltaStr = i == 0 ? "0,0000" : fmtDec4(deltaTop);
            addCell(table, deltaStr, tdTable, Element.ALIGN_RIGHT, bg);
            addCell(table, formatCriterionFullByCode(weights, d.weakestCriteriaCode()), tdTable, Element.ALIGN_LEFT, bg);
        }
        table.setSpacingAfter(4);
        doc.add(table);
    }

    private void addBarChartImage(Document doc, SmartSawOutput output) throws Exception {
        BufferedImage chartImg = ChartFactoryService.createChartImage(output, 720, 235, true);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(chartImg, "png", baos);
        Image pdfImg = Image.getInstance(baos.toByteArray());
        pdfImg.scaleToFit(510, 175);
        pdfImg.setAlignment(Element.ALIGN_CENTER);
        pdfImg.setSpacingBefore(4);
        pdfImg.setSpacingAfter(4);
        doc.add(pdfImg);
    }

    private void addEvaluativeAnalysisSection(
            Document doc,
            SmartSawOutput output,
            Font fSection,
            Font fSubSection,
            Font fBody,
            Font fBodyBold) throws Exception {
        addSectionTitle(doc, "4. Analisis Evaluatif Kinerja Layanan", fSection);

        List<SawCalculationDetail> ranked = output.rankedDetails();
        List<PeriodWeight> weights = output.weights();

        // 4.1 Analisis Bobot terhadap Capaian
        addSubSectionTitle(doc, "4.1 Analisis Bobot terhadap Capaian", fSubSection);
        PeriodWeight wHigh = findHighestWeight(weights);
        SawCalculationDetail bestOnHigh = findBestOnCriterion(ranked, weights, wHigh.criteriaCode());
        SawCalculationDetail worstOnHigh = findLowestOnCriterion(ranked, weights, wHigh.criteriaCode());
        double bestHighVal = findRawScoreByCode(bestOnHigh, weights, wHigh.criteriaCode());
        double worstHighVal = findRawScoreByCode(worstOnHigh, weights, wHigh.criteriaCode());

        String textWeight = String.format(ID_LOCALE,
                "Kriteria dengan bobot prioritas terbesar adalah %s (%s dari total bobot). "
                        + "Pada kriteria berdaya ungkit tertinggi ini, %s - %s meraih capaian terbaik (%s), sedangkan %s - %s mencatat nilai terendah (%s, terpaut %s poin). "
                        + "Karena porsi bobotnya mendominasi perhitungan, deviasi pada %s langsung menekan skor preferensi %s - %s menjadi %s.",
                formatCriterionFull(wHigh), fmtPercent(wHigh.normalizedWeight()),
                bestOnHigh.unitCode(), bestOnHigh.unitNameSnapshot(), fmtScore(bestHighVal),
                worstOnHigh.unitCode(), worstOnHigh.unitNameSnapshot(), fmtScore(worstHighVal),
                fmtScore(Math.abs(bestHighVal - worstHighVal)),
                wHigh.criteriaCode(), worstOnHigh.unitCode(), worstOnHigh.unitNameSnapshot(),
                fmtDec4(worstOnHigh.preferenceScore()));
        doc.add(bodyParagraph(textWeight, fBody, 3));

        // 4.2 Pola Kelemahan Lintas Unit
        addSubSectionTitle(doc, "4.2 Pola Kelemahan Lintas Unit", fSubSection);
        Map<String, List<SawCalculationDetail>> groupsByWeakness = new LinkedHashMap<>();
        for (SawCalculationDetail d : ranked) {
            groupsByWeakness.computeIfAbsent(d.weakestCriteriaCode(), k -> new ArrayList<>()).add(d);
        }
        StringBuilder patternBuilder = new StringBuilder(
                "Pengelompokan unit berdasarkan dimensi terlemahnya memisahkan pola kendala sistemik lintas unit dari isu spesifik unit: ");
        int idx = 0;
        for (Map.Entry<String, List<SawCalculationDetail>> e : groupsByWeakness.entrySet()) {
            if (idx > 0) patternBuilder.append(" ");
            String critFull = formatCriterionFullByCode(weights, e.getKey());
            String unitCodes = e.getValue().stream().map(SawCalculationDetail::unitCode).collect(Collectors.joining(", "));
            double avgOnGroupCrit = averageCriterionRaw(ranked, weights, e.getKey());
            if (e.getValue().size() >= 2) {
                patternBuilder.append(String.format(ID_LOCALE,
                        "kelompok ke-%d berpusat pada %s di %d unit (%s) dengan rata-rata kriteria lintas unit %s (pola lintas unit);",
                        idx + 1, critFull, e.getValue().size(), unitCodes, fmtScore(avgOnGroupCrit)));
            } else {
                patternBuilder.append(String.format(ID_LOCALE,
                        "%s muncul secara spesifik hanya pada %s (rata-rata lintas unit %s);",
                        critFull, unitCodes, fmtScore(avgOnGroupCrit)));
            }
            idx++;
        }
        String patStr = patternBuilder.toString();
        if (patStr.endsWith(";")) {
            patStr = patStr.substring(0, patStr.length() - 1) + ".";
        }
        doc.add(bodyParagraph(patStr, fBody, 3));

        // 4.3 Evaluasi Unit Kritis
        addSubSectionTitle(doc, "4.3 Evaluasi Unit Kritis", fSubSection);
        SawCalculationDetail bottom = output.getBottomRanked();
        SawCalculationDetail top = output.getTopRanked();
        String weakCritCode = bottom.weakestCriteriaCode();
        String weakCritFull = formatCriterionFullByCode(weights, weakCritCode);
        double weakRaw = findRawScoreByCode(bottom, weights, weakCritCode);
        double weakColAvg = averageCriterionRaw(ranked, weights, weakCritCode);
        PeriodWeight weakWeightObj = weights.stream()
                .filter(w -> w.criteriaCode().equalsIgnoreCase(weakCritCode))
                .findFirst().orElse(weights.getFirst());

        String textCritical = String.format(ID_LOCALE,
                "%s - %s menempati peringkat #%d (skor akhir %s, terpaut %s dari %s - %s). "
                        + "Faktor penekan terbesar berasal dari %s (bobot %s) dengan rata-rata %s dibandingkan rata-rata lintas unit %s. "
                        + "Kondisi ini menunjukkan ketidakkonsistenan eksekusi layanan di lapangan yang berpotensi menurunkan persepsi kualitas tamu apabila tidak ditindaklanjuti; "
                        + "penelusuran akar penyebab operasional dan evaluasi kepatuhan standar layanan pada unit terkait perlu menjadi agenda utama audit internal.",
                bottom.unitCode(), bottom.unitNameSnapshot(), bottom.rankPosition(),
                fmtDec4(bottom.preferenceScore()),
                fmtDec4(top.preferenceScore() - bottom.preferenceScore()),
                top.unitCode(), top.unitNameSnapshot(),
                weakCritFull, fmtPercent(weakWeightObj.normalizedWeight()),
                fmtScore(weakRaw), fmtScore(weakColAvg));
        doc.add(bodyParagraph(textCritical, fBody, 4));
    }

    private void addActionPlanSection(
            Document doc,
            EvaluationPeriod period,
            SmartSawOutput output,
            LocalDate reportDate,
            Font fSection,
            Font fBody,
            Font fTh,
            Font fTd,
            Font fTdBold) throws Exception {
        doc.newPage();
        addSectionTitle(doc, "5. Rencana Tindak Lanjut (Action Plan)", fSection);

        List<SawCalculationDetail> ranked = output.rankedDetails();
        List<PeriodWeight> weights = output.weights();
        String deadlineStr = resolveActionDeadline(period, reportDate);

        // Urutkan dari prioritas tertinggi perbaikan (peringkat terbawah ke atas)
        List<SawCalculationDetail> priorityOrdered = new ArrayList<>(ranked);
        priorityOrdered.sort(Comparator.comparingInt(SawCalculationDetail::rankPosition).reversed());

        PdfPTable table = new PdfPTable(new float[]{1.75f, 1.45f, 2.35f, 1.05f, 1.35f, 1.05f});
        table.setWidthPercentage(100);
        table.setHeaderRows(1);
        addHeaderCells(table, fTh,
                "Unit Layanan",
                "Dimensi Kritis & Skor Saat Ini",
                "Fokus Perbaikan Operasional",
                "Target Skor Periode Berikutnya",
                "Penanggung Jawab (PIC)",
                "Tenggat Waktu");

        boolean alt = false;
        for (SawCalculationDetail d : priorityOrdered) {
            Color bg = alt ? SUBTLE_ROW : Color.WHITE;
            String weakCode = d.weakestCriteriaCode();
            PeriodWeight weakWeight = weights.stream()
                    .filter(w -> w.criteriaCode().equalsIgnoreCase(weakCode))
                    .findFirst().orElse(weights.getFirst());
            double currentRaw = findRawScoreByCode(d, weights, weakCode);
            double targetRaw = computeNextTargetScore(currentRaw, d.rankPosition(), weakWeight);
            SawCalculationDetail bestOnCrit = findBestOnCriterion(ranked, weights, weakCode);
            double bestOnCritRaw = findRawScoreByCode(bestOnCrit, weights, weakCode);
            double colAvg = averageCriterionRaw(ranked, weights, weakCode);
            double gapToBest = Math.abs(bestOnCritRaw - currentRaw);

            String focusText;
            if (weakWeight.isCost()) {
                focusText = String.format(ID_LOCALE,
                        "Pengendalian beban operasional aspek %s (selisih %s dari unit acuan %s) melalui evaluasi alur kerja dan audit kepatuhan SLA.",
                        weakWeight.criteriaName(), fmtScore(gapToBest), bestOnCrit.unitCode());
            } else if (d.rankPosition() == ranked.size() || currentRaw < colAvg) {
                focusText = String.format(ID_LOCALE,
                        "Intervensi prioritas aspek %s (selisih %s dari unit acuan %s; rerata lintas unit %s) melalui audit SOP, pengaturan kapasitas shift, dan pemantauan berkala.",
                        weakWeight.criteriaName(), fmtScore(gapToBest),
                        bestOnCrit.unitCode(), fmtScore(colAvg));
            } else if (d.rankPosition() == 1) {
                focusText = String.format(ID_LOCALE,
                        "Pertahankan keunggulan standar layanan dan tingkatkan konsistensi aspek %s pada jam sibuk (di atas rerata lintas unit %s).",
                        weakWeight.criteriaName(), fmtScore(colAvg));
            } else {
                focusText = String.format(ID_LOCALE,
                        "Penguatan konsistensi eksekusi aspek %s (di atas rerata lintas unit %s) melalui evaluasi operasional berkala unit terkait.",
                        weakWeight.criteriaName(), fmtScore(colAvg));
            }

            String targetLabel = weakWeight.isCost()
                    ? "<= " + fmtScore(targetRaw)
                    : fmtScore(targetRaw) + " / 5,00";

            addCell(table, d.unitCode() + " - " + d.unitNameSnapshot() + " (#" + d.rankPosition() + ")", fTdBold, Element.ALIGN_LEFT, bg);
            addCell(table, formatCriterionFull(weakWeight) + "\nSkor: " + fmtScore(currentRaw), fTd, Element.ALIGN_LEFT, bg);
            addCell(table, focusText, fTd, Element.ALIGN_LEFT, bg);
            addCell(table, targetLabel, fTdBold, Element.ALIGN_CENTER, bg);
            addCell(table, derivePicTitle(d.unitNameSnapshot()), fTd, Element.ALIGN_LEFT, bg);
            addCell(table, deadlineStr, fTd, Element.ALIGN_CENTER, bg);
            alt = !alt;
        }
        table.setSpacingAfter(8);
        doc.add(table);
    }

    private static String resolveActionDeadline(EvaluationPeriod period, LocalDate reportDate) {
        LocalDate base = (period.endDate() != null && !period.endDate().isBefore(reportDate))
                ? period.endDate()
                : reportDate;
        return DATE_ID_FMT.format(base.plusDays(30));
    }

    private static double computeNextTargetScore(double currentRaw, int rankPosition, PeriodWeight crit) {
        if (crit.isCost()) {
            return Math.max(1.00, roundToStep05(currentRaw - 0.35));
        }
        if (rankPosition == 1 || currentRaw >= 4.00) {
            return Math.min(4.60, Math.max(4.20, roundToStep05(currentRaw + 0.12)));
        }
        if (currentRaw < 3.50) {
            return Math.min(4.00, roundToStep05(currentRaw + 0.50));
        }
        return Math.min(4.40, roundToStep05(currentRaw + 0.30));
    }

    private static double roundToStep05(double v) {
        return Math.round(v * 20.0) / 20.0;
    }

    private static String derivePicTitle(String unitName) {
        String clean = unitName == null ? "Unit Terkait" : unitName.trim();
        if (clean.toLowerCase(ID_LOCALE).startsWith("pelayanan ")) {
            clean = clean.substring("pelayanan ".length()).trim();
        }
        return "Koordinator " + clean;
    }

    private void addApprovalSection(
            Document doc,
            AppConfig config,
            String reportDateStr,
            Font fSection,
            Font fBody,
            Font fBodyBold) throws Exception {
        addSectionTitle(doc, "6. Pengesahan", fSection);

        Paragraph locDate = new Paragraph("Jakarta, " + reportDateStr, fBody);
        locDate.setAlignment(Element.ALIGN_RIGHT);
        locDate.setSpacingAfter(6);
        doc.add(locDate);

        PdfPTable sig = new PdfPTable(new float[]{1f, 1f});
        sig.setWidthPercentage(100);
        sig.addCell(signCell("Disusun oleh,", "Staf Operational Quality Assurance", fBody, fBodyBold));
        sig.addCell(signCell("Diketahui dan Disetujui oleh,", "Operations Manager " + config.getHotelName(), fBody, fBodyBold));
        doc.add(sig);
    }

    private static PdfPCell signCell(String topLabel, String roleLabel, Font fBody, Font fBodyBold) {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        Paragraph p1 = new Paragraph(topLabel, fBody);
        p1.setAlignment(Element.ALIGN_CENTER);
        p1.setSpacingAfter(36);
        Paragraph p2 = new Paragraph("( ________________________________ )", fBody);
        p2.setAlignment(Element.ALIGN_CENTER);
        p2.setSpacingAfter(3);
        Paragraph p3 = new Paragraph(roleLabel, fBodyBold);
        p3.setAlignment(Element.ALIGN_CENTER);
        cell.addElement(p1);
        cell.addElement(p2);
        cell.addElement(p3);
        return cell;
    }

    private static WeaknessPattern detectDominantWeakness(List<SawCalculationDetail> ranked, List<PeriodWeight> weights) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (SawCalculationDetail d : ranked) {
            counts.merge(d.weakestCriteriaCode(), 1, Integer::sum);
        }
        Map<String, Double> weightMap = new LinkedHashMap<>();
        for (PeriodWeight w : weights) {
            weightMap.put(w.criteriaCode(), w.normalizedWeight());
        }
        String bestCode = ranked.getLast().weakestCriteriaCode();
        int bestCount = 0;
        double bestWeight = -1.0;
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            double w = weightMap.getOrDefault(e.getKey(), 0.0);
            if (e.getValue() > bestCount || (e.getValue() == bestCount && w > bestWeight)) {
                bestCode = e.getKey();
                bestCount = e.getValue();
                bestWeight = w;
            }
        }
        return new WeaknessPattern(bestCode, bestCount);
    }

    private static PeriodWeight findHighestWeight(List<PeriodWeight> weights) {
        PeriodWeight best = weights.getFirst();
        for (PeriodWeight w : weights) {
            if (w.normalizedWeight() > best.normalizedWeight()) {
                best = w;
            }
        }
        return best;
    }

    private static SawCalculationDetail findBestOnCriterion(
            List<SawCalculationDetail> ranked, List<PeriodWeight> weights, String code) {
        boolean isCost = weights.stream().anyMatch(w -> w.criteriaCode().equalsIgnoreCase(code) && w.isCost());
        SawCalculationDetail best = ranked.getFirst();
        double bestVal = findRawScoreByCode(best, weights, code);
        for (SawCalculationDetail d : ranked) {
            double v = findRawScoreByCode(d, weights, code);
            if (isCost ? (v < bestVal) : (v > bestVal)) {
                best = d;
                bestVal = v;
            }
        }
        return best;
    }

    private static SawCalculationDetail findLowestOnCriterion(
            List<SawCalculationDetail> ranked, List<PeriodWeight> weights, String code) {
        boolean isCost = weights.stream().anyMatch(w -> w.criteriaCode().equalsIgnoreCase(code) && w.isCost());
        SawCalculationDetail worst = ranked.getFirst();
        double worstVal = findRawScoreByCode(worst, weights, code);
        for (SawCalculationDetail d : ranked) {
            double v = findRawScoreByCode(d, weights, code);
            if (isCost ? (v > worstVal) : (v < worstVal)) {
                worst = d;
                worstVal = v;
            }
        }
        return worst;
    }

    private static double findRawScoreByCode(SawCalculationDetail detail, List<PeriodWeight> weights, String code) {
        if (!detail.criterionValues().isEmpty()) {
            for (SawCalculationCriterionValue cv : detail.criterionValues()) {
                if (cv.criteriaCode().equalsIgnoreCase(code)) {
                    return cv.avgScore();
                }
            }
        }
        double[] avgs = detail.averagesArray();
        for (int j = 0; j < weights.size() && j < avgs.length; j++) {
            if (weights.get(j).criteriaCode().equalsIgnoreCase(code)) {
                return avgs[j];
            }
        }
        return 0.0;
    }

    private static double averageCriterionRaw(List<SawCalculationDetail> ranked, List<PeriodWeight> weights, String code) {
        double sum = 0.0;
        for (SawCalculationDetail d : ranked) {
            sum += findRawScoreByCode(d, weights, code);
        }
        return ranked.isEmpty() ? 0.0 : sum / ranked.size();
    }

    private static void addHeaderCells(PdfPTable table, Font font, String... titles) {
        for (String title : titles) {
            PdfPCell cell = new PdfPCell(new Phrase(title, font));
            cell.setBackgroundColor(NAVY);
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            cell.setPadding(3.8f);
            cell.setBorderColor(NAVY);
            table.addCell(cell);
        }
    }

    private static void addCell(PdfPTable table, String text, Font font, int align, Color bg) {
        PdfPCell cell = new PdfPCell(new Phrase(text != null ? text : "-", font));
        cell.setHorizontalAlignment(align);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setPadding(3.5f);
        cell.setBackgroundColor(bg);
        cell.setBorderColor(BORDER_SLATE);
        table.addCell(cell);
    }

    private record WeaknessPattern(String code, int count) {
    }

    private static final class PageNumberFooterEvent extends PdfPageEventHelper {
        private final Font fPage = FontFactory.getFont(FontFactory.HELVETICA, 7.5f, TEXT_MUTED);

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfPTable footer = new PdfPTable(1);
            footer.setTotalWidth(document.right() - document.left());
            PdfPCell cell = new PdfPCell(new Phrase("Halaman " + writer.getPageNumber(), fPage));
            cell.setBorder(Rectangle.TOP);
            cell.setBorderColorTop(BORDER_SLATE);
            cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            cell.setPaddingTop(3);
            footer.addCell(cell);
            footer.writeSelectedRows(0, -1, document.left(), document.bottom() - 8, writer.getDirectContent());
        }
    }
}

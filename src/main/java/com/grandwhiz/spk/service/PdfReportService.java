package com.grandwhiz.spk.service;

import com.grandwhiz.spk.config.AppConfig;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.Criterion;
import com.grandwhiz.spk.model.CriterionType;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.ServiceAlternative;
import com.grandwhiz.spk.model.SmartSawCalculationOutput;
import com.grandwhiz.spk.model.SmartSawCalculationOutput.CriterionWeightRow;
import com.grandwhiz.spk.model.SmartSawCalculationOutput.RankedAlternativeRow;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.ui.AppResources;
import com.grandwhiz.spk.ui.component.ServiceScoreChartPanel;
import com.grandwhiz.spk.util.DataAccessException;
import com.grandwhiz.spk.util.NumberFormatUtil;
import com.grandwhiz.spk.util.ValidationException;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import org.jfree.chart.ChartUtils;
import org.jfree.chart.JFreeChart;

/**
 * Layanan ekspor laporan evaluasi resmi SPK ke format PDF menggunakan OpenPDF.
 */
public class PdfReportService {

    private static final DateTimeFormatter FILE_TS_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private static final DateTimeFormatter PRINT_DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.forLanguageTag("id-ID"));
    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss").withZone(ZoneId.systemDefault());

    private static final Font FONT_HOTEL_TITLE =
            FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, ThemePalette.ACCENT_NAVY);
    private static final Font FONT_HOTEL_SUB =
            FontFactory.getFont(FontFactory.HELVETICA, 9, ThemePalette.TEXT_SECONDARY);
    private static final Font FONT_DOC_TITLE =
            FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, ThemePalette.TEXT_PRIMARY);
    private static final Font FONT_SECTION =
            FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, ThemePalette.ACCENT_NAVY);
    private static final Font FONT_TABLE_HEADER =
            FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, Color.WHITE);
    private static final Font FONT_BODY =
            FontFactory.getFont(FontFactory.HELVETICA, 8.5f, ThemePalette.TEXT_PRIMARY);
    private static final Font FONT_BODY_BOLD =
            FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, ThemePalette.TEXT_PRIMARY);
    private static final Font FONT_SMALL_MUTED =
            FontFactory.getFont(FontFactory.HELVETICA, 7.5f, ThemePalette.TEXT_MUTED);

    public String buildDefaultFileName(EvaluationPeriod period) {
        String code = period != null && period.getPeriodCode() != null
                ? period.getPeriodCode().replaceAll("[^a-zA-Z0-9_-]", "_")
                : "periode";
        return "Laporan_SPK_GrandWhiz_" + code + "_" + LocalDateTime.now().format(FILE_TS_FORMAT) + ".pdf";
    }

    public Path exportEvaluationReport(
            EvaluationPeriod period,
            SmartSawCalculationOutput output,
            User printedBy,
            Path targetPdfPath) {
        AuthorizationGuard.requireAuthenticated();

        if (period == null) {
            throw new ValidationException("Periode evaluasi wajib dipilih sebelum ekspor PDF.");
        }
        if (output == null || output.getRankedAlternatives().isEmpty()) {
            throw new ValidationException("Hasil perhitungan SMART-SAW belum tersedia untuk dicetak.");
        }
        if (targetPdfPath == null) {
            throw new ValidationException("Lokasi penyimpanan berkas PDF tidak valid.");
        }

        Path resolvedTarget = targetPdfPath.toAbsolutePath().normalize();
        try {
            Path parent = resolvedTarget.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
        } catch (IOException ex) {
            throw new DataAccessException("Gagal membuat direktori laporan: " + resolvedTarget.getParent(), ex);
        }

        Document document = new Document(PageSize.A4, 36, 36, 36, 44);
        try (OutputStream out = Files.newOutputStream(resolvedTarget)) {
            PdfWriter writer = PdfWriter.getInstance(document, out);
            writer.setPageEvent(new FooterPageEvent());
            document.open();

            addOfficialHeader(document);
            addPeriodMetadata(document, period, printedBy);
            addSmartWeightsTable(document, output);
            addDecisionAndNormalizationTables(document, output);
            addRankingAndRecommendation(document, output);
            addChartSection(document, output);
            addSignatureBlock(document, printedBy);

            document.close();
            return resolvedTarget;
        } catch (DocumentException | IOException ex) {
            throw new DataAccessException("Gagal mengekspor laporan PDF: " + ex.getMessage(), ex);
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
    }

    private void addOfficialHeader(Document doc) throws DocumentException, IOException {
        PdfPTable headerTable = new PdfPTable(new float[]{1.2f, 5.8f});
        headerTable.setWidthPercentage(100);
        headerTable.setSpacingAfter(8);

        PdfPCell logoCell = new PdfPCell();
        logoCell.setBorder(Rectangle.BOTTOM);
        logoCell.setBorderColorBottom(ThemePalette.ACCENT_NAVY);
        logoCell.setBorderWidthBottom(2f);
        logoCell.setPaddingBottom(8);
        logoCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        logoCell.setHorizontalAlignment(Element.ALIGN_LEFT);

        Image logo = loadHotelLogo();
        if (logo != null) {
            logo.scaleToFit(54, 54);
            logoCell.addElement(logo);
        }
        headerTable.addCell(logoCell);

        PdfPCell textCell = new PdfPCell();
        textCell.setBorder(Rectangle.BOTTOM);
        textCell.setBorderColorBottom(ThemePalette.ACCENT_NAVY);
        textCell.setBorderWidthBottom(2f);
        textCell.setPaddingBottom(8);
        textCell.setVerticalAlignment(Element.ALIGN_MIDDLE);

        String hotelName = AppConfig.get("hotel.name", "Hotel Grand Whiz Poins Simatupang");
        String management = AppConfig.get("hotel.management", "Intiwhiz Hospitality Management");
        String address = AppConfig.get("hotel.address", "Jl. R.A. Kartini No. 1, Lebak Bulus, Jakarta Selatan");

        Paragraph pHotel = new Paragraph(hotelName.toUpperCase(Locale.ROOT), FONT_HOTEL_TITLE);
        Paragraph pMgmt = new Paragraph(management, FONT_HOTEL_SUB);
        Paragraph pAddr = new Paragraph(address, FONT_HOTEL_SUB);
        textCell.addElement(pHotel);
        textCell.addElement(pMgmt);
        textCell.addElement(pAddr);
        headerTable.addCell(textCell);

        doc.add(headerTable);

        Paragraph title = new Paragraph(
                "LAPORAN EVALUASI TINGKAT PELAYANAN DAN KEPUASAN PELANGGAN (METODE SMART & SAW)",
                FONT_DOC_TITLE);
        title.setAlignment(Element.ALIGN_CENTER);
        title.setSpacingBefore(4);
        title.setSpacingAfter(10);
        doc.add(title);
    }

    private void addPeriodMetadata(Document doc, EvaluationPeriod period, User printedBy) throws DocumentException {
        PdfPTable meta = new PdfPTable(new float[]{1.4f, 3.2f, 1.4f, 3.0f});
        meta.setWidthPercentage(100);
        meta.setSpacingAfter(10);

        String calcTime = period.getCalculatedAt() != null
                ? TIMESTAMP_FORMAT.format(period.getCalculatedAt())
                : TIMESTAMP_FORMAT.format(Instant.now());
        String printer = printedBy != null
                ? printedBy.getFullName() + " (" + printedBy.getRole().getCode() + ")"
                : "-";

        addMetaRow(meta, "Kode Periode", period.getPeriodCode(), "Waktu Perhitungan", calcTime);
        addMetaRow(meta, "Judul Evaluasi", period.getTitle(), "Dicetak Oleh", printer);
        addMetaRow(meta,
                "Rentang Tanggal", period.getStartDate() + " s.d. " + period.getEndDate(),
                "Tanggal Cetak", LocalDate.now().format(PRINT_DATE_FORMAT));

        doc.add(meta);
    }

    private void addMetaRow(PdfPTable table, String k1, String v1, String k2, String v2) {
        table.addCell(metaCell(k1, true));
        table.addCell(metaCell(v1, false));
        table.addCell(metaCell(k2, true));
        table.addCell(metaCell(v2, false));
    }

    private PdfPCell metaCell(String text, boolean isLabel) {
        PdfPCell cell = new PdfPCell(new Phrase(text != null ? text : "-", isLabel ? FONT_BODY_BOLD : FONT_BODY));
        cell.setPadding(5);
        cell.setBorderColor(ThemePalette.BORDER);
        cell.setBackgroundColor(isLabel ? ThemePalette.SURFACE_SUBTLE : Color.WHITE);
        return cell;
    }

    private void addSmartWeightsTable(Document doc, SmartSawCalculationOutput output) throws DocumentException {
        doc.add(sectionHeading("1. Pembobotan Kriteria SERVQUAL (Metode SMART)"));

        PdfPTable table = new PdfPTable(new float[]{0.8f, 3.6f, 1.1f, 1.3f, 1.4f});
        table.setWidthPercentage(100);
        table.setSpacingAfter(10);

        addHeaderCell(table, "Kode", Element.ALIGN_CENTER);
        addHeaderCell(table, "Dimensi SERVQUAL", Element.ALIGN_LEFT);
        addHeaderCell(table, "Tipe", Element.ALIGN_CENTER);
        addHeaderCell(table, "Bobot (wj)", Element.ALIGN_RIGHT);
        addHeaderCell(table, "Bobot SMART (Wj)", Element.ALIGN_RIGHT);

        double sumRaw = 0.0;
        double sumNorm = 0.0;
        for (CriterionWeightRow w : output.getSmartWeights()) {
            Criterion c = w.getCriterion();
            sumRaw += w.getRawWeight();
            sumNorm += w.getNormalizedWeight();

            table.addCell(bodyCell(c.getCode(), Element.ALIGN_CENTER, false));
            table.addCell(bodyCell(c.getName(), Element.ALIGN_LEFT, false));
            table.addCell(bodyCell(c.getType().getCode(), Element.ALIGN_CENTER, false));
            table.addCell(bodyCell(NumberFormatUtil.formatScore(w.getRawWeight()), Element.ALIGN_RIGHT, false));
            table.addCell(bodyCell(NumberFormatUtil.formatDecimal4(w.getNormalizedWeight()), Element.ALIGN_RIGHT, false));
        }

        PdfPCell totalLabel = new PdfPCell(new Phrase("TOTAL BOBOT TERNORMALISASI SMART (Sigma Wj)", FONT_BODY_BOLD));
        totalLabel.setColspan(3);
        totalLabel.setHorizontalAlignment(Element.ALIGN_RIGHT);
        totalLabel.setPadding(5);
        totalLabel.setBackgroundColor(ThemePalette.SURFACE_SUBTLE);
        totalLabel.setBorderColor(ThemePalette.BORDER);
        table.addCell(totalLabel);

        table.addCell(totalCell(NumberFormatUtil.formatScore(sumRaw)));
        table.addCell(totalCell(NumberFormatUtil.formatDecimal4(sumNorm)));

        doc.add(table);
    }

    private void addDecisionAndNormalizationTables(Document doc, SmartSawCalculationOutput output) throws DocumentException {
        List<CriterionWeightRow> weights = output.getSmartWeights();
        List<ServiceAlternative> alts = output.getAlternatives();
        int m = weights.size();

        // Tabel 2A: Matriks Keputusan (X)
        doc.add(sectionHeading("2. Matriks Keputusan (X) — Indeks Kepuasan Pelanggan (Skala 1.00 - 5.00)"));
        float[] xCols = new float[m + 3];
        xCols[0] = 0.8f;
        xCols[1] = 3.2f;
        for (int j = 0; j < m; j++) {
            xCols[2 + j] = 0.9f;
        }
        xCols[2 + m] = 1.0f;

        PdfPTable tableX = new PdfPTable(xCols);
        tableX.setWidthPercentage(100);
        tableX.setSpacingAfter(10);

        addHeaderCell(tableX, "Kode", Element.ALIGN_CENTER);
        addHeaderCell(tableX, "Unit Layanan Hotel", Element.ALIGN_LEFT);
        for (CriterionWeightRow w : weights) {
            addHeaderCell(tableX, w.getCriterion().getCode(), Element.ALIGN_RIGHT);
        }
        addHeaderCell(tableX, "Resp.", Element.ALIGN_RIGHT);

        double[][] matrixX = output.getDecisionMatrix();
        int[][] counts = output.getRespondentCounts();
        for (int i = 0; i < alts.size(); i++) {
            tableX.addCell(bodyCell(alts.get(i).getCode(), Element.ALIGN_CENTER, false));
            tableX.addCell(bodyCell(alts.get(i).getName(), Element.ALIGN_LEFT, false));
            int maxResp = 0;
            for (int j = 0; j < m; j++) {
                tableX.addCell(bodyCell(NumberFormatUtil.formatScore(matrixX[i][j]), Element.ALIGN_RIGHT, false));
                maxResp = Math.max(maxResp, counts[i][j]);
            }
            tableX.addCell(bodyCell(String.valueOf(maxResp), Element.ALIGN_RIGHT, false));
        }
        doc.add(tableX);

        // Tabel 2B: Normalisasi SAW (R)
        doc.add(sectionHeading("3. Matriks Normalisasi Proporsional SAW (R)"));
        float[] rCols = new float[m + 2];
        rCols[0] = 0.8f;
        rCols[1] = 3.2f;
        for (int j = 0; j < m; j++) {
            rCols[2 + j] = 1.0f;
        }
        PdfPTable tableR = new PdfPTable(rCols);
        tableR.setWidthPercentage(100);
        tableR.setSpacingAfter(10);

        addHeaderCell(tableR, "Kode", Element.ALIGN_CENTER);
        addHeaderCell(tableR, "Unit Layanan Hotel", Element.ALIGN_LEFT);
        for (CriterionWeightRow w : weights) {
            Criterion c = w.getCriterion();
            addHeaderCell(tableR, c.getCode() + " (" + c.getType().getCode().charAt(0) + ")", Element.ALIGN_RIGHT);
        }

        double[][] matrixR = output.getNormalizedMatrix();
        for (int i = 0; i < alts.size(); i++) {
            tableR.addCell(bodyCell(alts.get(i).getCode(), Element.ALIGN_CENTER, false));
            tableR.addCell(bodyCell(alts.get(i).getName(), Element.ALIGN_LEFT, false));
            for (int j = 0; j < m; j++) {
                tableR.addCell(bodyCell(NumberFormatUtil.formatDecimal4(matrixR[i][j]), Element.ALIGN_RIGHT, false));
            }
        }

        PdfPCell refLabel = new PdfPCell(new Phrase("Acuan Max / Min", FONT_BODY_BOLD));
        refLabel.setColspan(2);
        refLabel.setPadding(5);
        refLabel.setBackgroundColor(ThemePalette.SURFACE_SUBTLE);
        refLabel.setBorderColor(ThemePalette.BORDER);
        tableR.addCell(refLabel);

        double[] extremes = output.getColumnExtremes();
        for (int j = 0; j < m; j++) {
            String prefix = weights.get(j).getCriterion().getType() == CriterionType.BENEFIT ? "Max " : "Min ";
            tableR.addCell(totalCell(prefix + NumberFormatUtil.formatScore(extremes[j])));
        }
        doc.add(tableR);
    }

    private void addRankingAndRecommendation(Document doc, SmartSawCalculationOutput output) throws DocumentException {
        doc.add(sectionHeading("4. Hasil Nilai Preferensi Akhir (V), Peringkat, & Fokus Perbaikan"));

        PdfPTable rankTable = new PdfPTable(new float[]{0.65f, 0.75f, 2.7f, 1.15f, 1.85f, 2.1f});
        rankTable.setWidthPercentage(100);
        rankTable.setSpacingAfter(10);

        addHeaderCell(rankTable, "Rank", Element.ALIGN_CENTER);
        addHeaderCell(rankTable, "Kode", Element.ALIGN_CENTER);
        addHeaderCell(rankTable, "Unit Layanan Hotel", Element.ALIGN_LEFT);
        addHeaderCell(rankTable, "Skor Vi", Element.ALIGN_RIGHT);
        addHeaderCell(rankTable, "Status", Element.ALIGN_CENTER);
        addHeaderCell(rankTable, "Dimensi Terlemah", Element.ALIGN_LEFT);

        List<RankedAlternativeRow> ranked = output.getRankedAlternatives();
        for (RankedAlternativeRow r : ranked) {
            rankTable.addCell(bodyCell(String.valueOf(r.getRankPosition()), Element.ALIGN_CENTER, true));
            rankTable.addCell(bodyCell(r.getAlternative().getCode(), Element.ALIGN_CENTER, false));
            rankTable.addCell(bodyCell(r.getAlternative().getName(), Element.ALIGN_LEFT, false));
            rankTable.addCell(bodyCell(NumberFormatUtil.formatDecimal4(r.getPreferenceScore()), Element.ALIGN_RIGHT, true));

            Font statusFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8f, statusColor(r.getStatusLabel()));
            PdfPCell statusCell = new PdfPCell(new Phrase(r.getStatusLabel(), statusFont));
            statusCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            statusCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            statusCell.setPadding(5);
            statusCell.setBorderColor(ThemePalette.BORDER);
            rankTable.addCell(statusCell);

            String weakText = r.getWeakestCriterionCode() + " (" + NumberFormatUtil.formatScore(r.getWeakestCriterionScore()) + ")";
            rankTable.addCell(bodyCell(weakText, Element.ALIGN_LEFT, false));
        }
        doc.add(rankTable);

        // Kotak Rekomendasi Prioritas Perbaikan
        RankedAlternativeRow top = ranked.get(0);
        RankedAlternativeRow bottom = ranked.get(ranked.size() - 1);

        PdfPTable recBox = new PdfPTable(1);
        recBox.setWidthPercentage(100);
        recBox.setSpacingAfter(10);

        PdfPCell recCell = new PdfPCell();
        recCell.setBackgroundColor(new Color(254, 242, 242));
        recCell.setBorderColor(ThemePalette.BORDER);
        recCell.setBorderColorLeft(ThemePalette.RANK_PRIORITY_FG);
        recCell.setBorderWidthLeft(3.5f);
        recCell.setPadding(9);

        Font recHeadFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, ThemePalette.RANK_PRIORITY_FG);
        Paragraph recTitle = new Paragraph("REKOMENDASI PRIORITAS UTAMA PERBAIKAN", recHeadFont);
        recTitle.setSpacingAfter(4);
        recCell.addElement(recTitle);

        Paragraph recBody = new Paragraph(String.format(
                "• Layanan Prioritas Perbaikan: %s (%s) — Skor Preferensi Vi = %s (Peringkat #%d dari %d).%n"
                        + "• Dimensi SERVQUAL Terlemah: %s — %s dengan skor persepsi %s (normalisasi SAW %s).%n"
                        + "• Standar Layanan Unggulan: %s (%s) — Skor Vi = %s dipertahankan sebagai acuan mutu hotel.",
                bottom.getAlternative().getCode(),
                bottom.getAlternative().getName(),
                NumberFormatUtil.formatDecimal4(bottom.getPreferenceScore()),
                bottom.getRankPosition(),
                ranked.size(),
                bottom.getWeakestCriterionCode(),
                bottom.getWeakestCriterionName(),
                NumberFormatUtil.formatScore(bottom.getWeakestCriterionScore()),
                NumberFormatUtil.formatDecimal4(bottom.getWeakestNormalizedScore()),
                top.getAlternative().getCode(),
                top.getAlternative().getName(),
                NumberFormatUtil.formatDecimal4(top.getPreferenceScore())),
                FONT_BODY);
        recCell.addElement(recBody);
        recBox.addCell(recCell);
        doc.add(recBox);
    }

    private void addChartSection(Document doc, SmartSawCalculationOutput output) throws DocumentException, IOException {
        doc.add(sectionHeading("5. Grafik Perbandingan Skor Preferensi Layanan"));
        JFreeChart chart = ServiceScoreChartPanel.createChart(output);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ChartUtils.writeChartAsPNG(baos, chart, 960, 420);
        Image chartImg = Image.getInstance(baos.toByteArray());
        chartImg.scaleToFit(500, 220);
        chartImg.setAlignment(Element.ALIGN_CENTER);
        chartImg.setSpacingAfter(12);
        doc.add(chartImg);
    }

    private void addSignatureBlock(Document doc, User printedBy) throws DocumentException {
        PdfPTable sigTable = new PdfPTable(new float[]{1f, 1f});
        sigTable.setWidthPercentage(100);
        sigTable.setKeepTogether(true);
        sigTable.setSpacingBefore(10);

        String signerName = printedBy != null ? printedBy.getFullName() : "Staf Quality Assurance";

        PdfPCell left = new PdfPCell();
        left.setBorder(Rectangle.NO_BORDER);
        left.setHorizontalAlignment(Element.ALIGN_CENTER);
        left.addElement(centeredParagraph("Disusun Oleh,\nStaf Quality Assurance (Admin)\n\n\n\n( " + signerName + " )", FONT_BODY));

        PdfPCell right = new PdfPCell();
        right.setBorder(Rectangle.NO_BORDER);
        right.setHorizontalAlignment(Element.ALIGN_CENTER);
        right.addElement(centeredParagraph(
                "Jakarta, " + LocalDate.now().format(PRINT_DATE_FORMAT)
                        + "\nMengetahui, Manajemen Hotel\n\n\n\n( General Manager / Duty Manager )",
                FONT_BODY));

        sigTable.addCell(left);
        sigTable.addCell(right);
        doc.add(sigTable);
    }

    private Paragraph centeredParagraph(String text, Font font) {
        Paragraph p = new Paragraph(text, font);
        p.setAlignment(Element.ALIGN_CENTER);
        return p;
    }

    private Paragraph sectionHeading(String title) {
        Paragraph p = new Paragraph(title, FONT_SECTION);
        p.setSpacingBefore(4);
        p.setSpacingAfter(5);
        return p;
    }

    private void addHeaderCell(PdfPTable table, String title, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(title, FONT_TABLE_HEADER));
        cell.setBackgroundColor(ThemePalette.ACCENT_NAVY);
        cell.setHorizontalAlignment(alignment);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setPadding(6);
        cell.setBorderColor(ThemePalette.ACCENT_NAVY);
        table.addCell(cell);
    }

    private PdfPCell bodyCell(String text, int alignment, boolean bold) {
        PdfPCell cell = new PdfPCell(new Phrase(text != null ? text : "-", bold ? FONT_BODY_BOLD : FONT_BODY));
        cell.setHorizontalAlignment(alignment);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setPadding(5);
        cell.setBorderColor(ThemePalette.BORDER);
        return cell;
    }

    private PdfPCell totalCell(String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, FONT_BODY_BOLD));
        cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setPadding(5);
        cell.setBackgroundColor(ThemePalette.SURFACE_SUBTLE);
        cell.setBorderColor(ThemePalette.BORDER);
        return cell;
    }

    private Color statusColor(String statusLabel) {
        return switch (statusLabel) {
            case "Layanan Unggulan" -> ThemePalette.RANK_EXCELLENT_FG;
            case "Performa Baik" -> ThemePalette.RANK_GOOD_FG;
            case "Perlu Pemantauan" -> ThemePalette.RANK_MONITOR_FG;
            case "Prioritas Utama Perbaikan" -> ThemePalette.RANK_PRIORITY_FG;
            default -> ThemePalette.TEXT_PRIMARY;
        };
    }

    private Image loadHotelLogo() throws IOException, DocumentException {
        try (InputStream in = PdfReportService.class.getResourceAsStream(AppResources.IMAGE_BASE + "Logo.png")) {
            if (in == null) {
                return null;
            }
            return Image.getInstance(in.readAllBytes());
        }
    }

    private static final class FooterPageEvent extends PdfPageEventHelper {
        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            Phrase footer = new Phrase(
                    "SPK Penilaian Pelayanan Hotel Grand Whiz Poins Simatupang  •  Halaman " + writer.getPageNumber(),
                    FONT_SMALL_MUTED);
            ColumnText.showTextAligned(
                    writer.getDirectContent(),
                    Element.ALIGN_CENTER,
                    footer,
                    (document.right() + document.left()) / 2f,
                    document.bottom() - 18f,
                    0);
        }
    }
}

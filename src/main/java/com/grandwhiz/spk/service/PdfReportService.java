package com.grandwhiz.spk.service;

import com.grandwhiz.spk.config.AppConfig;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.PeriodWeight;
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
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Pembangkit laporan resmi evaluasi kepuasan layanan hotel berformat PDF (OpenPDF) ukuran A4.
 */
public class PdfReportService {

    private static final Color NAVY = new Color(1, 48, 92);
    private static final Color SOFT_BLUE = new Color(239, 246, 255);
    private static final Color SUBTLE_ROW = new Color(248, 250, 252);
    private static final Color BORDER_SLATE = new Color(203, 213, 225);
    private static final Color TEXT_DARK = new Color(15, 23, 42);
    private static final Color TEXT_MUTED = new Color(71, 85, 105);

    private static final DateTimeFormatter TS_FMT =
            DateTimeFormatter.ofPattern("dd MMMM yyyy, HH:mm 'WIB'").withZone(ZoneId.of("Asia/Jakarta"));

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

            Document doc = new Document(PageSize.A4, 36, 36, 36, 40);
            try (OutputStream os = Files.newOutputStream(targetFile)) {
                PdfWriter.getInstance(doc, os);
                doc.open();

                Font fTitle = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, NAVY);
                Font fSubHeader = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, NAVY);
                Font fSubtitle = FontFactory.getFont(FontFactory.HELVETICA, 9, TEXT_MUTED);
                Font fTh = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, Color.WHITE);
                Font fTd = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, TEXT_DARK);
                Font fTdBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, TEXT_DARK);

                addLetterhead(doc, config, period, output, fTitle, fSubtitle, fTdBold);
                addSectionTitle(doc, "1. Bobot Prioritas Aspek Penilaian", fSubHeader);
                addWeightsTable(doc, output.weights(), fTh, fTd, fTdBold);

                addSectionTitle(doc, "2. Ringkasan Skor Unit Layanan dan Kategori Mutu", fSubHeader);
                addDecisionMatrixTable(doc, output.rankedDetails(), fTh, fTd, fTdBold);

                addSectionTitle(doc, "3. Perbandingan Capaian Antarunit per Aspek", fSubHeader);
                addNormalizedMatrixTable(doc, output.rankedDetails(), fTh, fTd, fTdBold);

                addSectionTitle(doc, "4. Peringkat Akhir, Skor Akhir, Aspek Terlemah, dan Grafik", fSubHeader);
                addRankingTable(doc, output.rankedDetails(), fTh, fTd, fTdBold);
                addBarChartImage(doc, output);

                addRecommendationAndSignoff(doc, output, fSubHeader, fTd, fTdBold);
                doc.close();
            }
            return targetFile;
        } catch (Exception ex) {
            throw new DataAccessException("Gagal membuat laporan PDF: " + ex.getMessage(), ex);
        }
    }

    private void addLetterhead(
            Document doc,
            AppConfig config,
            EvaluationPeriod period,
            SmartSawOutput output,
            Font fTitle,
            Font fSubtitle,
            Font fTdBold) throws Exception {
        PdfPTable header = new PdfPTable(new float[]{1.2f, 4.8f});
        header.setWidthPercentage(100);
        header.setSpacingAfter(10);

        PdfPCell logoCell = new PdfPCell();
        logoCell.setBorder(Rectangle.BOTTOM);
        logoCell.setBorderColorBottom(NAVY);
        logoCell.setBorderWidthBottom(1.6f);
        logoCell.setPaddingBottom(8);
        try (InputStream is = PdfReportService.class.getResourceAsStream(config.getLogoClasspath())) {
            if (is != null) {
                Image img = Image.getInstance(is.readAllBytes());
                img.scaleToFit(72, 46);
                logoCell.addElement(img);
            }
        } catch (IOException ignored) {
        }
        header.addCell(logoCell);

        PdfPCell titleCell = new PdfPCell();
        titleCell.setBorder(Rectangle.BOTTOM);
        titleCell.setBorderColorBottom(NAVY);
        titleCell.setBorderWidthBottom(1.6f);
        titleCell.setPaddingBottom(8);
        titleCell.addElement(new Paragraph("LAPORAN EVALUASI TINGKAT KEPUASAN LAYANAN HOTEL", fTitle));
        titleCell.addElement(new Paragraph(config.getHotelName() + " - " + config.getHotelAddress(), fSubtitle));
        String statusText = period.status().getCode()
                + (output.runMeta() != null ? " | Dihitung pada: " + TS_FMT.format(output.runMeta().executedAt()) : "");
        titleCell.addElement(new Paragraph(
                "Periode Evaluasi: " + period.periodCode() + " (" + period.periodName() + ") | Status: " + statusText,
                fTdBold));
        header.addCell(titleCell);

        doc.add(header);
    }

    private void addSectionTitle(Document doc, String text, Font font) throws Exception {
        Paragraph p = new Paragraph(text, font);
        p.setSpacingBefore(8);
        p.setSpacingAfter(4);
        doc.add(p);
    }

    private void addWeightsTable(Document doc, List<PeriodWeight> weights, Font fTh, Font fTd, Font fTdBold)
            throws Exception {
        PdfPTable table = new PdfPTable(new float[]{0.8f, 2.8f, 1.2f, 1.2f, 1.4f});
        table.setWidthPercentage(100);
        addHeaderCells(table, fTh, "Kode", "Aspek Penilaian", "Tipe", "Nilai Bobot (1-100)", "Proporsi Bobot");
        int sumRaw = 0;
        double sumNorm = 0;
        boolean alt = false;
        for (PeriodWeight w : weights) {
            sumRaw += w.rawWeight();
            sumNorm += w.normalizedWeight();
            Color bg = alt ? SUBTLE_ROW : Color.WHITE;
            addCell(table, w.criteriaCode(), fTdBold, Element.ALIGN_CENTER, bg);
            addCell(table, w.criteriaName(), fTd, Element.ALIGN_LEFT, bg);
            addCell(table, "Benefit", fTd, Element.ALIGN_CENTER, bg);
            addCell(table, String.valueOf(w.rawWeight()), fTd, Element.ALIGN_RIGHT, bg);
            addCell(table, NumberFormatUtil.formatDecimal4(w.normalizedWeight()), fTdBold, Element.ALIGN_RIGHT, bg);
            alt = !alt;
        }
        addCell(table, "Total", fTdBold, Element.ALIGN_CENTER, SOFT_BLUE);
        addCell(table, "Akumulasi Prioritas Lima Aspek Penilaian", fTdBold, Element.ALIGN_LEFT, SOFT_BLUE);
        addCell(table, "-", fTd, Element.ALIGN_CENTER, SOFT_BLUE);
        addCell(table, String.valueOf(sumRaw), fTdBold, Element.ALIGN_RIGHT, SOFT_BLUE);
        addCell(table, NumberFormatUtil.formatDecimal4(sumNorm), fTdBold, Element.ALIGN_RIGHT, SOFT_BLUE);
        doc.add(table);
    }

    private void addDecisionMatrixTable(Document doc, List<SawCalculationDetail> details, Font fTh, Font fTd, Font fTdBold)
            throws Exception {
        PdfPTable table = new PdfPTable(new float[]{0.65f, 2.25f, 0.9f, 0.68f, 0.68f, 0.68f, 0.68f, 0.68f, 0.8f, 1.2f});
        table.setWidthPercentage(100);
        addHeaderCells(table, fTh, "Kode", "Unit Layanan", "Responden", "C1", "C2", "C3", "C4", "C5", "Rata-rata", "Kategori Mutu");
        boolean alt = false;
        for (SawCalculationDetail d : details) {
            Color bg = alt ? SUBTLE_ROW : Color.WHITE;
            addCell(table, d.unitCode(), fTdBold, Element.ALIGN_CENTER, bg);
            addCell(table, d.unitNameSnapshot(), fTd, Element.ALIGN_LEFT, bg);
            addCell(table, String.valueOf(d.respondentCount()), fTd, Element.ALIGN_RIGHT, bg);
            addCell(table, NumberFormatUtil.formatScore(d.avgC1()), fTd, Element.ALIGN_RIGHT, bg);
            addCell(table, NumberFormatUtil.formatScore(d.avgC2()), fTd, Element.ALIGN_RIGHT, bg);
            addCell(table, NumberFormatUtil.formatScore(d.avgC3()), fTd, Element.ALIGN_RIGHT, bg);
            addCell(table, NumberFormatUtil.formatScore(d.avgC4()), fTd, Element.ALIGN_RIGHT, bg);
            addCell(table, NumberFormatUtil.formatScore(d.avgC5()), fTd, Element.ALIGN_RIGHT, bg);
            addCell(table, NumberFormatUtil.formatScore(d.overallMeanXij()), fTdBold, Element.ALIGN_RIGHT, bg);
            addCell(table, d.qualityCategory(), fTdBold, Element.ALIGN_CENTER, bg);
            alt = !alt;
        }
        doc.add(table);
    }

    private void addNormalizedMatrixTable(Document doc, List<SawCalculationDetail> details, Font fTh, Font fTd, Font fTdBold)
            throws Exception {
        PdfPTable table = new PdfPTable(new float[]{0.8f, 2.7f, 1.0f, 1.0f, 1.0f, 1.0f, 1.0f});
        table.setWidthPercentage(100);
        addHeaderCells(table, fTh, "Kode", "Unit Layanan", "Aspek C1", "Aspek C2", "Aspek C3", "Aspek C4", "Aspek C5");
        boolean alt = false;
        for (SawCalculationDetail d : details) {
            Color bg = alt ? SUBTLE_ROW : Color.WHITE;
            addCell(table, d.unitCode(), fTdBold, Element.ALIGN_CENTER, bg);
            addCell(table, d.unitNameSnapshot(), fTd, Element.ALIGN_LEFT, bg);
            addCell(table, NumberFormatUtil.formatDecimal4(d.normC1()), fTd, Element.ALIGN_RIGHT, bg);
            addCell(table, NumberFormatUtil.formatDecimal4(d.normC2()), fTd, Element.ALIGN_RIGHT, bg);
            addCell(table, NumberFormatUtil.formatDecimal4(d.normC3()), fTd, Element.ALIGN_RIGHT, bg);
            addCell(table, NumberFormatUtil.formatDecimal4(d.normC4()), fTd, Element.ALIGN_RIGHT, bg);
            addCell(table, NumberFormatUtil.formatDecimal4(d.normC5()), fTd, Element.ALIGN_RIGHT, bg);
            alt = !alt;
        }
        doc.add(table);
    }

    private void addRankingTable(Document doc, List<SawCalculationDetail> details, Font fTh, Font fTd, Font fTdBold)
            throws Exception {
        PdfPTable table = new PdfPTable(new float[]{0.7f, 0.7f, 2.6f, 1.1f, 1.3f, 1.2f});
        table.setWidthPercentage(100);
        addHeaderCells(table, fTh, "Rank", "Kode", "Unit Layanan", "Skor Akhir", "Kategori Mutu", "Aspek Terlemah");
        for (int i = 0; i < details.size(); i++) {
            SawCalculationDetail d = details.get(i);
            Color bg = (i == 0 || i == details.size() - 1) ? SOFT_BLUE : (i % 2 == 1 ? SUBTLE_ROW : Color.WHITE);
            addCell(table, "#" + d.rankPosition(), fTdBold, Element.ALIGN_CENTER, bg);
            addCell(table, d.unitCode(), fTdBold, Element.ALIGN_CENTER, bg);
            addCell(table, d.unitNameSnapshot(), fTdBold, Element.ALIGN_LEFT, bg);
            addCell(table, NumberFormatUtil.formatDecimal4(d.preferenceScore()), fTdBold, Element.ALIGN_RIGHT, bg);
            addCell(table, d.qualityCategory(), fTd, Element.ALIGN_CENTER, bg);
            addCell(table, d.weakestCriteriaCode(), fTdBold, Element.ALIGN_CENTER, bg);
        }
        doc.add(table);
    }

    private void addBarChartImage(Document doc, SmartSawOutput output) throws Exception {
        BufferedImage chartImg = ChartFactoryService.createChartImage(output, 720, 250);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(chartImg, "png", baos);
        Image pdfImg = Image.getInstance(baos.toByteArray());
        pdfImg.scaleToFit(520, 185);
        pdfImg.setAlignment(Element.ALIGN_CENTER);
        pdfImg.setSpacingBefore(6);
        doc.add(pdfImg);
    }

    private void addRecommendationAndSignoff(
            Document doc, SmartSawOutput output, Font fSubHeader, Font fTd, Font fTdBold) throws Exception {
        SawCalculationDetail top = output.getTopRanked();
        SawCalculationDetail bottom = output.getBottomRanked();
        if (top != null && bottom != null) {
            addSectionTitle(doc, "5. Ringkasan Eksekutif & Prioritas Tindak Lanjut", fSubHeader);
            Paragraph pTop = new Paragraph(
                    "- Layanan Unggulan (Peringkat #1): " + top.unitCode() + " - " + top.unitNameSnapshot()
                            + " dengan skor akhir = " + NumberFormatUtil.formatDecimal4(top.preferenceScore())
                            + " (Kategori Mutu: " + top.qualityCategory() + ").",
                    fTd);
            Paragraph pBottom = new Paragraph(
                    "- Prioritas Utama Perbaikan (Peringkat #" + bottom.rankPosition() + "): "
                            + bottom.unitCode() + " - " + bottom.unitNameSnapshot()
                            + " dengan skor akhir = " + NumberFormatUtil.formatDecimal4(bottom.preferenceScore())
                            + " (Kategori Mutu: " + bottom.qualityCategory()
                            + "). Fokus perbaikan segera diarahkan pada aspek terlemah "
                            + bottom.weakestCriteriaCode() + ".",
                    fTd);
            pBottom.setSpacingAfter(14);
            doc.add(pTop);
            doc.add(pBottom);
        }

        PdfPTable sig = new PdfPTable(new float[]{1f, 1f});
        sig.setWidthPercentage(100);
        sig.setSpacingBefore(8);
        sig.addCell(signCell("Disusun oleh,", "Staf Operasional / QA (Admin)", fTd, fTdBold));
        sig.addCell(signCell("Diketahui dan Disetujui oleh,", "Operations Manager Hotel Grand Whiz Poins", fTd, fTdBold));
        doc.add(sig);
    }

    private static PdfPCell signCell(String topLabel, String roleLabel, Font fTd, Font fTdBold) {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        Paragraph p1 = new Paragraph(topLabel, fTd);
        p1.setAlignment(Element.ALIGN_CENTER);
        p1.setSpacingAfter(34);
        Paragraph p2 = new Paragraph("___________________________", fTd);
        p2.setAlignment(Element.ALIGN_CENTER);
        Paragraph p3 = new Paragraph(roleLabel, fTdBold);
        p3.setAlignment(Element.ALIGN_CENTER);
        cell.addElement(p1);
        cell.addElement(p2);
        cell.addElement(p3);
        return cell;
    }

    private static void addHeaderCells(PdfPTable table, Font font, String... titles) {
        for (String title : titles) {
            PdfPCell cell = new PdfPCell(new Phrase(title, font));
            cell.setBackgroundColor(NAVY);
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            cell.setPadding(5);
            cell.setBorderColor(NAVY);
            table.addCell(cell);
        }
    }

    private static void addCell(PdfPTable table, String text, Font font, int align, Color bg) {
        PdfPCell cell = new PdfPCell(new Phrase(text != null ? text : "-", font));
        cell.setHorizontalAlignment(align);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setPadding(4.5f);
        cell.setBackgroundColor(bg);
        cell.setBorderColor(BORDER_SLATE);
        table.addCell(cell);
    }
}

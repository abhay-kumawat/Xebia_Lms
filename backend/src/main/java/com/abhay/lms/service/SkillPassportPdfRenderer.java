package com.abhay.lms.service;

import com.abhay.lms.dto.intelligence.IntelligenceDtos.*;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

@Component
public class SkillPassportPdfRenderer {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMM dd, yyyy");

    public byte[] renderSkillPassportPdf(StudentSkillPassportResponse passport) {
        Color purple = new Color(0x86, 0x19, 0x8F);
        Color orange = new Color(0xFF, 0x6B, 0x00);
        Color dark = new Color(0x17, 0x17, 0x17);
        Color muted = new Color(0x55, 0x55, 0x55);
        Color softBg = new Color(0xF8, 0xF9, 0xFC);

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 38, 38, 36, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font brandFont = new Font(Font.HELVETICA, 14, Font.BOLD, purple);
            Font accentFont = new Font(Font.HELVETICA, 10, Font.BOLD, orange);
            Font titleFont = new Font(Font.HELVETICA, 22, Font.BOLD, dark);
            Font subtitleFont = new Font(Font.HELVETICA, 10, Font.NORMAL, muted);
            Font sectionFont = new Font(Font.HELVETICA, 12, Font.BOLD, purple);
            Font thFont = new Font(Font.HELVETICA, 9, Font.BOLD, Color.WHITE);
            Font tdBold = new Font(Font.HELVETICA, 9, Font.BOLD, dark);
            Font tdFont = new Font(Font.HELVETICA, 9, Font.NORMAL, muted);

            // Header Banner
            PdfPTable banner = new PdfPTable(2);
            banner.setWidthPercentage(100f);
            banner.setWidths(new float[]{7f, 3f});

            PdfPCell leftHeader = new PdfPCell();
            leftHeader.setBorder(Rectangle.NO_BORDER);
            leftHeader.setBackgroundColor(softBg);
            leftHeader.setPadding(14f);
            leftHeader.addElement(new Paragraph("XEBIA ACADEMY LMS · SMART SKILL PASSPORT", accentFont));
            leftHeader.addElement(new Paragraph(passport.studentName(), titleFont));
            leftHeader.addElement(new Paragraph(passport.studentEmail() + "  |  " + passport.passportHeadline(), subtitleFont));
            banner.addCell(leftHeader);

            PdfPCell rightHeader = new PdfPCell();
            rightHeader.setBorder(Rectangle.NO_BORDER);
            rightHeader.setBackgroundColor(purple);
            rightHeader.setPadding(14f);
            rightHeader.setVerticalAlignment(Element.ALIGN_MIDDLE);
            Paragraph idxLabel = new Paragraph("SKILL READINESS INDEX", new Font(Font.HELVETICA, 8, Font.BOLD, Color.WHITE));
            idxLabel.setAlignment(Element.ALIGN_CENTER);
            Paragraph idxVal = new Paragraph(String.format("%.1f%%", passport.overallSkillIndex()), new Font(Font.HELVETICA, 22, Font.BOLD, Color.WHITE));
            idxVal.setAlignment(Element.ALIGN_CENTER);
            rightHeader.addElement(idxLabel);
            rightHeader.addElement(idxVal);
            banner.addCell(rightHeader);

            doc.add(banner);

            // Summary KPI Strip
            PdfPTable kpis = new PdfPTable(4);
            kpis.setWidthPercentage(100f);
            kpis.setSpacingBefore(12f);
            kpis.setSpacingAfter(16f);
            addKpiCell(kpis, "Verified Skills", String.valueOf(passport.totalSkillsCount()), softBg, dark, muted);
            addKpiCell(kpis, "Completed Courses", String.valueOf(passport.completedCoursesCount()), softBg, dark, muted);
            addKpiCell(kpis, "Passed Assessments", String.valueOf(passport.quizzesPassedCount()), softBg, dark, muted);
            addKpiCell(kpis, "Certificates", String.valueOf(passport.verifiedCertificatesCount()), softBg, dark, muted);
            doc.add(kpis);

            // Skills Matrix
            Paragraph skillsTitle = new Paragraph("1. Verified Skills & Proficiency Levels", sectionFont);
            skillsTitle.setSpacingAfter(8f);
            doc.add(skillsTitle);

            PdfPTable skillTable = new PdfPTable(5);
            skillTable.setWidthPercentage(100f);
            skillTable.setWidths(new float[]{2.5f, 1.8f, 1.8f, 1.1f, 2.8f});
            addTableHeader(skillTable, new String[]{"Skill / Topic", "Category", "Proficiency", "Score", "Evidence"}, purple, thFont);

            if (passport.skills().isEmpty()) {
                PdfPCell empty = new PdfPCell(new Phrase("No enrolled courses or graded assessments recorded yet.", tdFont));
                empty.setColspan(5);
                empty.setPadding(10f);
                skillTable.addCell(empty);
            } else {
                for (SkillEntryDto s : passport.skills()) {
                    skillTable.addCell(cell(s.skillName(), tdBold));
                    skillTable.addCell(cell(s.categoryName(), tdFont));
                    skillTable.addCell(cell(s.proficiencyLevel().replace('_', ' '), tdBold));
                    skillTable.addCell(cell(String.format("%.1f%%", s.scorePercent()), tdBold));
                    skillTable.addCell(cell(s.evidenceSummary(), tdFont));
                }
            }
            skillTable.setSpacingAfter(16f);
            doc.add(skillTable);

            // Verified Credentials
            Paragraph certTitle = new Paragraph("2. Verified Course & Assessment Certificates", sectionFont);
            certTitle.setSpacingAfter(8f);
            doc.add(certTitle);

            PdfPTable certTable = new PdfPTable(5);
            certTable.setWidthPercentage(100f);
            certTable.setWidths(new float[]{1.8f, 3.0f, 1.6f, 1.6f, 1.4f});
            addTableHeader(certTable, new String[]{"Certificate ID", "Credential Title", "Score", "Issued", "Status"}, orange, thFont);

            if (passport.verifiedCredentials().isEmpty()) {
                PdfPCell empty = new PdfPCell(new Phrase("No verified certificates issued yet.", tdFont));
                empty.setColspan(5);
                empty.setPadding(10f);
                certTable.addCell(empty);
            } else {
                for (VerifiedCredentialDto c : passport.verifiedCredentials()) {
                    certTable.addCell(cell(c.certificateId(), tdBold));
                    certTable.addCell(cell(c.title() + " (" + c.courseName() + ")", tdFont));
                    certTable.addCell(cell(c.scoreDisplay(), tdFont));
                    certTable.addCell(cell(c.issuedAt() != null ? c.issuedAt().format(DATE_FMT) : "-", tdFont));
                    certTable.addCell(cell(c.status().name(), tdBold));
                }
            }
            doc.add(certTable);

            Paragraph footer = new Paragraph(
                    "Generated by Xebia Academy AI Learning Intelligence · Explainable Academic Record · " +
                            passport.generatedAt().format(DATE_FMT),
                    brandFont
            );
            footer.getFont().setSize(8);
            footer.getFont().setColor(muted);
            footer.setSpacingBefore(18f);
            footer.setAlignment(Element.ALIGN_CENTER);
            doc.add(footer);

            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate Skill Passport PDF: " + e.getMessage(), e);
        }
    }

    private void addKpiCell(PdfPTable table, String label, String value, Color bg, Color dark, Color muted) {
        PdfPCell c = new PdfPCell();
        c.setBackgroundColor(bg);
        c.setBorderColor(new Color(0xE5, 0xE7, 0xEB));
        c.setPadding(10f);
        c.addElement(new Paragraph(label.toUpperCase(), new Font(Font.HELVETICA, 8, Font.BOLD, muted)));
        c.addElement(new Paragraph(value, new Font(Font.HELVETICA, 15, Font.BOLD, dark)));
        table.addCell(c);
    }

    private void addTableHeader(PdfPTable table, String[] headers, Color bg, Font font) {
        for (String h : headers) {
            PdfPCell c = new PdfPCell(new Phrase(h, font));
            c.setBackgroundColor(bg);
            c.setBorder(Rectangle.NO_BORDER);
            c.setPadding(7f);
            table.addCell(c);
        }
    }

    private PdfPCell cell(String text, Font font) {
        PdfPCell c = new PdfPCell(new Phrase(text != null ? text : "", font));
        c.setBorderColor(new Color(0xE5, 0xE7, 0xEB));
        c.setPadding(6f);
        return c;
    }
}

package com.abhay.lms.service;

import com.abhay.lms.entity.learning.CertificateTemplateEntity;
import com.abhay.lms.entity.learning.IssuedCertificateEntity;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@Component
public class PdfCertificateRenderer {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMMM dd, yyyy");

    private final String frontendUrl;

    public PdfCertificateRenderer(@Value("${app.frontend-url:http://localhost:5173}") String frontendUrl) {
        this.frontendUrl = frontendUrl.endsWith("/") ? frontendUrl.substring(0, frontendUrl.length() - 1) : frontendUrl;
    }

    public byte[] renderCertificatePdf(IssuedCertificateEntity cert, CertificateTemplateEntity template) {
        Color purple = parseHexColor(template != null ? template.getPrimaryColor() : null, new Color(0x86, 0x19, 0x8F));
        Color orange = parseHexColor(template != null ? template.getAccentColor() : null, new Color(0xFF, 0x6B, 0x00));
        Color dark = new Color(0x17, 0x17, 0x17);
        Color muted = new Color(0x55, 0x55, 0x55);
        Color softBg = new Color(0xF8, 0xF9, 0xFC);

        String issuer = template != null && template.getIssuerName() != null ? template.getIssuerName() : "Xebia Academy";
        String subtitle = template != null && template.getSubtitleText() != null
                ? template.getSubtitleText()
                : "Authority in Digital Learning & Engineering Excellence";
        String signatureTitle = template != null && template.getSignatureTitle() != null
                ? template.getSignatureTitle()
                : "Authorized Instructor";

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Rectangle pageSize = PageSize.A4.rotate();
            Document doc = new Document(pageSize, 48, 48, 42, 42);
            PdfWriter writer = PdfWriter.getInstance(doc, out);
            doc.open();

            PdfContentByte canvas = writer.getDirectContent();
            float w = pageSize.getWidth();
            float h = pageSize.getHeight();

            // Soft page backdrop & crisp white inner certificate card
            canvas.setColorFill(softBg);
            canvas.rectangle(0, 0, w, h);
            canvas.fill();

            canvas.setColorFill(Color.WHITE);
            canvas.rectangle(26, 26, w - 52, h - 52);
            canvas.fill();

            // Outer purple border + inner orange accent frame
            canvas.setColorStroke(purple);
            canvas.setLineWidth(4f);
            canvas.rectangle(26, 26, w - 52, h - 52);
            canvas.stroke();

            canvas.setColorStroke(orange);
            canvas.setLineWidth(1.5f);
            canvas.rectangle(36, 36, w - 72, h - 72);
            canvas.stroke();

            // Top Xebia purple-orange accent ribbon
            canvas.setColorFill(purple);
            canvas.rectangle(26, h - 42, (w - 52) * 0.68f, 16);
            canvas.fill();
            canvas.setColorFill(orange);
            canvas.rectangle(26 + (w - 52) * 0.68f, h - 42, (w - 52) * 0.32f, 16);
            canvas.fill();

            Font brandFont = new Font(Font.HELVETICA, 16, Font.BOLD, purple);
            Font brandSubFont = new Font(Font.HELVETICA, 9, Font.BOLD, orange);
            Font titleFont = new Font(Font.HELVETICA, 30, Font.BOLD, dark);
            Font labelFont = new Font(Font.HELVETICA, 11, Font.NORMAL, muted);
            Font studentFont = new Font(Font.HELVETICA, 28, Font.BOLD, purple);
            Font courseFont = new Font(Font.HELVETICA, 16, Font.BOLD, dark);
            Font scoreFont = new Font(Font.HELVETICA, 13, Font.BOLD, orange);
            Font footerLabel = new Font(Font.HELVETICA, 9, Font.BOLD, muted);
            Font footerVal = new Font(Font.HELVETICA, 12, Font.BOLD, dark);
            Font sigFont = new Font(Font.TIMES_ROMAN, 16, Font.BOLDITALIC, purple);

            Paragraph brand = new Paragraph();
            brand.setAlignment(Element.ALIGN_CENTER);
            brand.setSpacingBefore(18f);
            brand.add(new Chunk(issuer.toUpperCase() + "  ", brandFont));
            brand.add(new Chunk("LMS", brandSubFont));
            doc.add(brand);

            Paragraph sub = new Paragraph(subtitle, labelFont);
            sub.setAlignment(Element.ALIGN_CENTER);
            sub.setSpacingAfter(14f);
            doc.add(sub);

            Paragraph heading = new Paragraph("CERTIFICATE OF ACHIEVEMENT", titleFont);
            heading.setAlignment(Element.ALIGN_CENTER);
            heading.setSpacingAfter(10f);
            doc.add(heading);

            Paragraph presented = new Paragraph("THIS IS PROUDLY PRESENTED TO", footerLabel);
            presented.setAlignment(Element.ALIGN_CENTER);
            presented.setSpacingAfter(6f);
            doc.add(presented);

            Paragraph recipient = new Paragraph(cert.getStudentFullName(), studentFont);
            recipient.setAlignment(Element.ALIGN_CENTER);
            recipient.setSpacingAfter(10f);
            doc.add(recipient);

            Paragraph desc = new Paragraph("for successfully completing and passing the assessment", labelFont);
            desc.setAlignment(Element.ALIGN_CENTER);
            desc.setSpacingAfter(6f);
            doc.add(desc);

            Paragraph assessment = new Paragraph(cert.getAssessmentName(), courseFont);
            assessment.setAlignment(Element.ALIGN_CENTER);
            doc.add(assessment);

            Paragraph course = new Paragraph("Course: " + cert.getCourseName(), labelFont);
            course.setAlignment(Element.ALIGN_CENTER);
            course.setSpacingBefore(4f);
            course.setSpacingAfter(12f);
            doc.add(course);

            Paragraph score = new Paragraph("Final Score Achieved: " + cert.getFinalScoreDisplay(), scoreFont);
            score.setAlignment(Element.ALIGN_CENTER);
            score.setSpacingAfter(22f);
            doc.add(score);

            // Footer Metadata + Teacher Signature + Verification QR Code
            PdfPTable footer = new PdfPTable(3);
            footer.setWidthPercentage(92f);
            footer.setWidths(new float[]{3.4f, 3.4f, 2.2f});

            String completionText = cert.getCompletionDate() != null
                    ? cert.getCompletionDate().format(DATE_FMT)
                    : cert.getIssuedAt().format(DATE_FMT);

            PdfPCell dateCell = new PdfPCell();
            dateCell.setBorder(Rectangle.NO_BORDER);
            dateCell.setVerticalAlignment(Element.ALIGN_BOTTOM);
            dateCell.addElement(new Paragraph("COMPLETION DATE", footerLabel));
            dateCell.addElement(new Paragraph(completionText, footerVal));
            Paragraph certIdPara = new Paragraph("CERTIFICATE ID: " + cert.getCertificateId(), new Font(Font.COURIER, 9, Font.BOLD, muted));
            certIdPara.setSpacingBefore(6f);
            dateCell.addElement(certIdPara);
            footer.addCell(dateCell);

            PdfPCell sigCell = new PdfPCell();
            sigCell.setBorder(Rectangle.NO_BORDER);
            sigCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            sigCell.setVerticalAlignment(Element.ALIGN_BOTTOM);
            String sigName = cert.getTeacherSignatureText() != null && !cert.getTeacherSignatureText().isBlank()
                    ? cert.getTeacherSignatureText()
                    : cert.getTeacherName();
            Paragraph sigLine = new Paragraph(sigName, sigFont);
            sigLine.setAlignment(Element.ALIGN_CENTER);
            sigCell.addElement(sigLine);
            Paragraph instrName = new Paragraph(cert.getTeacherName(), footerVal);
            instrName.setAlignment(Element.ALIGN_CENTER);
            sigCell.addElement(instrName);
            Paragraph instrRole = new Paragraph(signatureTitle, footerLabel);
            instrRole.setAlignment(Element.ALIGN_CENTER);
            sigCell.addElement(instrRole);
            footer.addCell(sigCell);

            PdfPCell qrCell = new PdfPCell();
            qrCell.setBorder(Rectangle.NO_BORDER);
            qrCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            qrCell.setVerticalAlignment(Element.ALIGN_BOTTOM);
            String verifyUrl = frontendUrl + "/verify-certificate/" + cert.getCertificateId();
            byte[] qrBytes = generateQrPng(verifyUrl, 105, 105);
            Image qrImg = Image.getInstance(qrBytes);
            qrImg.scaleToFit(84f, 84f);
            qrImg.setAlignment(Element.ALIGN_RIGHT);
            qrCell.addElement(qrImg);
            Paragraph scanNote = new Paragraph("Scan to Verify", new Font(Font.HELVETICA, 8, Font.BOLD, muted));
            scanNote.setAlignment(Element.ALIGN_RIGHT);
            qrCell.addElement(scanNote);
            footer.addCell(qrCell);

            doc.add(footer);
            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate certificate PDF: " + e.getMessage(), e);
        }
    }

    private byte[] generateQrPng(String content, int width, int height) throws Exception {
        QRCodeWriter qrWriter = new QRCodeWriter();
        BitMatrix matrix = qrWriter.encode(
                content,
                BarcodeFormat.QR_CODE,
                width,
                height,
                Map.of(EncodeHintType.MARGIN, 1)
        );
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return out.toByteArray();
        }
    }

    private Color parseHexColor(String hex, Color fallback) {
        if (hex == null || hex.isBlank()) return fallback;
        try {
            return Color.decode(hex.trim());
        } catch (Exception ignored) {
            return fallback;
        }
    }
}

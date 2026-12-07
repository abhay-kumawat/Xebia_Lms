package com.abhay.lms.service.hub;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Component
public class DocumentTextExtractor {

    public String extractText(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            return "";
        }
        String name = file.getOriginalFilename() != null ? file.getOriginalFilename().toLowerCase(Locale.ROOT) : "";
        byte[] bytes = file.getBytes();

        if (name.endsWith(".pdf")) {
            return extractPdf(bytes);
        }
        if (name.endsWith(".docx")) {
            return extractDocx(bytes);
        }
        if (name.endsWith(".txt") || name.endsWith(".md") || name.endsWith(".csv") || name.endsWith(".json")) {
            return new String(bytes, StandardCharsets.UTF_8);
        }
        // Fallback best-effort printable ASCII scan for .doc or unknown binary documents
        return extractPrintableFallback(bytes);
    }

    private String extractPdf(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        try (PdfReader reader = new PdfReader(new ByteArrayInputStream(bytes))) {
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            int pages = Math.min(reader.getNumberOfPages(), 40);
            for (int page = 1; page <= pages; page++) {
                try {
                    String pageText = extractor.getTextFromPage(page);
                    if (pageText != null && !pageText.isBlank()) {
                        sb.append(pageText).append('\n');
                    }
                } catch (Exception ignored) {
                }
            }
        } catch (Exception e) {
            return extractPrintableFallback(bytes);
        }
        String text = sb.toString().trim();
        return text.isEmpty() ? extractPrintableFallback(bytes) : text;
    }

    private String extractDocx(byte[] bytes) {
        try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(bytes));
             XWPFWordExtractor extractor = new XWPFWordExtractor(doc)) {
            String text = extractor.getText();
            return text != null ? text : "";
        } catch (Exception e) {
            return extractPrintableFallback(bytes);
        }
    }

    private String extractPrintableFallback(byte[] bytes) {
        String raw = new String(bytes, StandardCharsets.UTF_8);
        String cleaned = raw.replaceAll("[^\\p{Print}\\r\\n\\t]", " ");
        return cleaned.replaceAll("\\s{2,}", " ").trim();
    }

    public List<String> extractKnownSkills(String text, Collection<String> catalogSkillNames) {
        String corpus = text == null ? "" : text.toLowerCase(Locale.ROOT);
        if (corpus.isBlank()) {
            return List.of();
        }
        LinkedHashSet<String> matched = new LinkedHashSet<>();

        List<String> canonicalSkills = new ArrayList<>(List.of(
                "Java", "Spring Boot", "React", "TypeScript", "JavaScript", "PostgreSQL", "SQL",
                "Python", "Docker", "Kubernetes", "AWS", "Azure", "GCP", "Microservices",
                "REST API", "GraphQL", "CI/CD", "Git", "Terraform", "Linux", "Redis",
                "Machine Learning", "Generative AI", "LLM", "Prompt Engineering", "RAG",
                "Cybersecurity", "Zero Trust", "OAuth2", "JWT", "IAM", "Data Engineering",
                "Apache Spark", "Kafka", "System Design", "Node.js", "HTML/CSS", "Tailwind CSS",
                "JUnit", "Playwright", "Agile"
        ));
        if (catalogSkillNames != null) {
            for (String s : catalogSkillNames) {
                if (s != null && !s.isBlank() && !canonicalSkills.contains(s)) {
                    canonicalSkills.add(s);
                }
            }
        }

        for (String skill : canonicalSkills) {
            String needle = skill.toLowerCase(Locale.ROOT);
            if (needle.length() <= 3) {
                if (corpus.matches("(?s).*\\b" + java.util.regex.Pattern.quote(needle) + "\\b.*")) {
                    matched.add(skill);
                }
            } else if (corpus.contains(needle)) {
                matched.add(skill);
            }
        }
        return new ArrayList<>(matched);
    }
}

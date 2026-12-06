package com.abhay.lms.controller;

import com.abhay.lms.response.ApiResponse;
import com.abhay.lms.service.CloudinaryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

@RestController
@RequestMapping("/api/media")
public class MediaUploadController {

    private static final String UPLOAD_DIR = "uploads";
    private static final long MAX_IMAGE_BYTES = 10L * 1024 * 1024; // 10 MB
    private static final long MAX_DOC_BYTES = 30L * 1024 * 1024;   // 30 MB
    private static final long MAX_VIDEO_BYTES = 50L * 1024 * 1024; // 50 MB

    private static final Set<String> IMAGE_EXTENSIONS = Set.of("png", "jpg", "jpeg", "webp", "gif");
    private static final Set<String> DOC_EXTENSIONS = Set.of("pdf", "ppt", "pptx", "doc", "docx", "txt", "md", "csv", "zip");
    private static final Set<String> VIDEO_EXTENSIONS = Set.of("mp4", "webm", "mov", "m4v");

    @Autowired
    private CloudinaryService cloudinaryService;

    @PostMapping("/upload")
    public ResponseEntity<ApiResponse> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "category", required = false) String category
    ) {
        if (file == null || file.isEmpty()) {
            return new ResponseEntity<>(new ApiResponse("File is empty", null), HttpStatus.BAD_REQUEST);
        }

        String originalFileName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "upload";
        String ext = extractExtension(originalFileName);
        if (!isAllowedExtension(ext, category)) {
            return new ResponseEntity<>(
                    new ApiResponse("Unsupported or unsafe file type '." + ext + "'. Allowed: MP4/WebM/MOV videos, PDF, PPT/PPTX, DOC/DOCX, PNG/JPG/WEBP/GIF images, TXT/CSV/ZIP.", null),
                    HttpStatus.BAD_REQUEST
            );
        }

        long maxAllowed = VIDEO_EXTENSIONS.contains(ext)
                ? MAX_VIDEO_BYTES
                : (IMAGE_EXTENSIONS.contains(ext) ? MAX_IMAGE_BYTES : MAX_DOC_BYTES);
        if (file.getSize() > maxAllowed) {
            return new ResponseEntity<>(
                    new ApiResponse("File exceeds maximum allowed size (" + (maxAllowed / (1024 * 1024)) + " MB).", null),
                    HttpStatus.BAD_REQUEST
            );
        }

        try {
            boolean isCloudinaryConfigured = cloudinaryService != null && cloudinaryService.isConfigured();
            if (isCloudinaryConfigured) {
                try {
                    Map<String, Object> uploadResult = cloudinaryService.uploadFile(file);
                    if (uploadResult != null && uploadResult.containsKey("secure_url")) {
                        Map<String, Object> data = new HashMap<>();
                        String secureUrl = (String) uploadResult.get("secure_url");
                        data.put("url", secureUrl);
                        data.put("name", originalFileName);
                        data.put("mimeType", file.getContentType());
                        data.put("storageKey", uploadResult.getOrDefault("public_id", ""));
                        Object bytesObj = uploadResult.get("bytes");
                        long size = bytesObj instanceof Number ? ((Number) bytesObj).longValue() : file.getSize();
                        data.put("size", size);
                        return new ResponseEntity<>(new ApiResponse("Upload successful (Cloudinary)", data), HttpStatus.OK);
                    }
                } catch (Exception ex) {
                    System.err.println("[MediaUploadController] Cloudinary upload error, falling back to local disk: " + ex.getMessage());
                }
            }

            File directory = new File(UPLOAD_DIR);
            if (!directory.exists()) {
                directory.mkdirs();
            }

            String safeExt = ext.isEmpty() ? "" : "." + ext;
            String uniqueFileName = UUID.randomUUID() + safeExt;
            Path filePath = Paths.get(UPLOAD_DIR, uniqueFileName);
            Files.copy(file.getInputStream(), filePath);

            Map<String, Object> data = new HashMap<>();
            data.put("url", "/uploads/" + uniqueFileName);
            data.put("name", originalFileName);
            data.put("mimeType", file.getContentType());
            data.put("storageKey", uniqueFileName);
            data.put("size", file.getSize());

            return new ResponseEntity<>(new ApiResponse("Upload successful (Local Fallback)", data), HttpStatus.OK);
        } catch (IOException e) {
            return new ResponseEntity<>(new ApiResponse("Failed to save file: " + e.getMessage(), null),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @DeleteMapping("/local")
    public ResponseEntity<ApiResponse> deleteLocalMedia(@RequestParam("storageKey") String storageKey) {
        if (storageKey == null || storageKey.isBlank() || storageKey.contains("..") || storageKey.contains("/") || storageKey.contains("\\")) {
            return new ResponseEntity<>(new ApiResponse("Invalid storage key", null), HttpStatus.BAD_REQUEST);
        }
        try {
            Path target = Paths.get(UPLOAD_DIR).resolve(storageKey).normalize();
            boolean deleted = Files.deleteIfExists(target);
            return ResponseEntity.ok(new ApiResponse(deleted ? "Media file removed" : "Media reference cleared", null));
        } catch (IOException e) {
            return new ResponseEntity<>(new ApiResponse("Failed to remove media file", null), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private String extractExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) return "";
        return filename.substring(idx + 1).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    private boolean isAllowedExtension(String ext, String category) {
        if (ext.isEmpty()) return false;
        if ("video".equalsIgnoreCase(category)) return VIDEO_EXTENSIONS.contains(ext);
        if ("image".equalsIgnoreCase(category) || "thumbnail".equalsIgnoreCase(category)) return IMAGE_EXTENSIONS.contains(ext);
        if ("document".equalsIgnoreCase(category)) return DOC_EXTENSIONS.contains(ext);
        return IMAGE_EXTENSIONS.contains(ext) || DOC_EXTENSIONS.contains(ext) || VIDEO_EXTENSIONS.contains(ext);
    }
}

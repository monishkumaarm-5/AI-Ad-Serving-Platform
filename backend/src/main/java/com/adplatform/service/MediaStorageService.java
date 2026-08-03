package com.adplatform.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/** Stores uploaded campaign media (image/video) on local disk under app.upload.dir, served via /uploads/**. */
@Service
@Slf4j
public class MediaStorageService {

    @Value("${app.upload.dir}")
    private String uploadDir;

    public String store(MultipartFile file) {
        try {
            Path dir = Path.of(uploadDir);
            Files.createDirectories(dir);
            String ext = getExtension(file.getOriginalFilename());
            String filename = UUID.randomUUID() + (ext.isEmpty() ? "" : "." + ext);
            Path target = dir.resolve(filename);
            file.transferTo(target);
            return "/uploads/" + filename;
        } catch (IOException e) {
            log.error("Failed to store uploaded media: {}", e.getMessage());
            throw new RuntimeException("Failed to store media file", e);
        }
    }

    public String detectMediaType(MultipartFile file) {
        String contentType = file.getContentType();
        if (contentType == null) return "unknown";
        if (contentType.startsWith("video")) return "video";
        if (contentType.startsWith("image")) return "image";
        return contentType;
    }

    private String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) return "";
        return filename.substring(filename.lastIndexOf('.') + 1);
    }
}

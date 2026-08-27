package com.platform.distributors;

import com.platform.common.api.DomainException;
import com.platform.common.config.AppProperties;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;

@Service
public class CatalogStorageService {

    private static final long MAX_BYTES = 10 * 1024 * 1024;
    private final Path root;

    public CatalogStorageService(AppProperties appProperties) {
        this.root = Path.of(appProperties.getUploads().getDir()).toAbsolutePath().normalize();
    }

    @PostConstruct
    void init() throws IOException {
        Files.createDirectories(root);
    }

    public record PdfBytes(byte[] bytes, String originalName) {
    }

    public PdfBytes readPdf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw DomainException.badRequest("A PDF file is required");
        }
        if (file.getSize() > MAX_BYTES) {
            throw DomainException.unprocessable("FILE_TOO_LARGE", "Catalog PDF must be 10 MB or smaller");
        }
        String original = file.getOriginalFilename() == null ? "catalogo.pdf" : file.getOriginalFilename();
        if (!original.toLowerCase(Locale.ROOT).endsWith(".pdf")
                && !"application/pdf".equalsIgnoreCase(file.getContentType())) {
            throw DomainException.unprocessable("INVALID_FILE", "Only PDF catalogs are allowed");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw DomainException.badRequest("Could not read uploaded file");
        }
        if (bytes.length < 4 || bytes[0] != '%' || bytes[1] != 'P' || bytes[2] != 'D' || bytes[3] != 'F') {
            throw DomainException.unprocessable("INVALID_FILE", "File is not a valid PDF");
        }
        return new PdfBytes(bytes, original);
    }

    public String storePdf(MultipartFile file) {
        PdfBytes pdf = readPdf(file);
        String key = UUID.randomUUID() + ".pdf";
        try {
            Files.write(root.resolve(key), pdf.bytes());
        } catch (IOException ex) {
            throw DomainException.badRequest("Could not store catalog PDF");
        }
        return key;
    }

    public Resource load(String storageKey) {
        Path path = resolved(storageKey);
        if (!Files.exists(path)) {
            throw DomainException.notFound("Catalog PDF not found");
        }
        return new FileSystemResource(path);
    }

    public byte[] loadBytes(String storageKey) {
        Path path = resolved(storageKey);
        if (!Files.exists(path)) {
            throw DomainException.notFound("Catalog PDF not found");
        }
        try {
            return Files.readAllBytes(path);
        } catch (IOException ex) {
            throw DomainException.notFound("Catalog PDF not found");
        }
    }

    private Path resolved(String storageKey) {
        Path path = root.resolve(storageKey).normalize();
        if (!path.startsWith(root)) {
            throw DomainException.notFound("Catalog PDF not found");
        }
        return path;
    }

    public void deleteQuietly(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            return;
        }
        try {
            Files.deleteIfExists(root.resolve(storageKey).normalize());
        } catch (IOException ignored) {
            // best-effort cleanup
        }
    }
}

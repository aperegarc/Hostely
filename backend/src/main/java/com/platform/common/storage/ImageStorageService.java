package com.platform.common.storage;

import com.platform.common.api.DomainException;
import com.platform.common.config.AppProperties;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;

@Service
public class ImageStorageService {

    private static final long MAX_BYTES = 5 * 1024 * 1024;
    private final Path root;

    public ImageStorageService(AppProperties appProperties) {
        this.root = Path.of(appProperties.getUploads().getDir()).toAbsolutePath().normalize();
    }

    @PostConstruct
    void init() throws IOException {
        Files.createDirectories(root);
    }

    public StoredImage store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw DomainException.badRequest("An image file is required");
        }
        if (file.getSize() > MAX_BYTES) {
            throw DomainException.unprocessable("FILE_TOO_LARGE", "Image must be 5 MB or smaller");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw DomainException.badRequest("Could not read uploaded file");
        }
        ImageKind kind = detect(bytes, file.getOriginalFilename(), file.getContentType());
        String key = UUID.randomUUID() + kind.extension;
        try {
            Files.write(root.resolve(key), bytes);
        } catch (IOException ex) {
            throw DomainException.badRequest("Could not store image");
        }
        return new StoredImage(key, kind.mediaType);
    }

    public Resource load(String storageKey) {
        Path path = resolved(storageKey);
        if (!Files.exists(path)) {
            throw DomainException.notFound("Image not found");
        }
        return new FileSystemResource(path);
    }

    public MediaType mediaType(String storageKey) {
        String lower = storageKey == null ? "" : storageKey.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".png")) return MediaType.IMAGE_PNG;
        if (lower.endsWith(".webp")) return MediaType.parseMediaType("image/webp");
        return MediaType.IMAGE_JPEG;
    }

    public void deleteQuietly(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            return;
        }
        try {
            Files.deleteIfExists(resolved(storageKey));
        } catch (IOException ignored) {
            // best-effort cleanup
        }
    }

    private Path resolved(String storageKey) {
        Path path = root.resolve(storageKey).normalize();
        if (!path.startsWith(root)) {
            throw DomainException.notFound("Image not found");
        }
        return path;
    }

    private ImageKind detect(byte[] bytes, String filename, String contentType) {
        String name = filename == null ? "" : filename.toLowerCase(Locale.ROOT);
        String type = contentType == null ? "" : contentType.toLowerCase(Locale.ROOT);
        if (isJpeg(bytes) || name.endsWith(".jpg") || name.endsWith(".jpeg") || type.contains("jpeg")) {
            return ImageKind.JPEG;
        }
        if (isPng(bytes) || name.endsWith(".png") || type.contains("png")) {
            return ImageKind.PNG;
        }
        if (isWebp(bytes) || name.endsWith(".webp") || type.contains("webp")) {
            return ImageKind.WEBP;
        }
        throw DomainException.unprocessable("INVALID_FILE", "Only JPEG, PNG or WebP images are allowed");
    }

    private boolean isJpeg(byte[] bytes) {
        return bytes.length > 3 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF;
    }

    private boolean isPng(byte[] bytes) {
        return bytes.length > 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47;
    }

    private boolean isWebp(byte[] bytes) {
        return bytes.length > 12
                && bytes[0] == 'R'
                && bytes[1] == 'I'
                && bytes[2] == 'F'
                && bytes[3] == 'F'
                && bytes[8] == 'W'
                && bytes[9] == 'E'
                && bytes[10] == 'B'
                && bytes[11] == 'P';
    }

    public record StoredImage(String key, MediaType mediaType) {
    }

    private enum ImageKind {
        JPEG(".jpg", MediaType.IMAGE_JPEG),
        PNG(".png", MediaType.IMAGE_PNG),
        WEBP(".webp", MediaType.parseMediaType("image/webp"));

        private final String extension;
        private final MediaType mediaType;

        ImageKind(String extension, MediaType mediaType) {
            this.extension = extension;
            this.mediaType = mediaType;
        }
    }
}

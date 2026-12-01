package com.bahrdar_university.incident_reporting_system.service.impl;

import com.bahrdar_university.incident_reporting_system.exception.ApiException;
import com.bahrdar_university.incident_reporting_system.service.interfaces.IImageStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

@Service
public class ImageStorageService implements IImageStorageService {

    public static final int MAX_IMAGES = 3;
    public static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final long MAX_PIXELS = 36_000_000L;

    public record ValidatedImage(byte[] bytes, String contentType, String extension, String originalName) {
    }

    public record StoredImage(String storedFileName, String originalName, String contentType, long size) {
    }

    private final Path root;

    public ImageStorageService(@Value("${ucsirs.upload-dir:./uploads}") String uploadDir) throws IOException {
        this.root = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(root);
    }

    /** Validates every file; throws a 400 with a clear message before anything is written. */
    public List<ValidatedImage> validate(List<MultipartFile> files) {
        List<MultipartFile> present = new java.util.ArrayList<>();
        if (files != null) {
            for (MultipartFile f : files) {
                if (f != null && !f.isEmpty()) {
                    present.add(f);
                }
            }
        }
        if (present.size() > MAX_IMAGES) {
            throw ApiException.badRequest("You can attach at most " + MAX_IMAGES + " images to one report.");
        }
        return present.stream().map(this::validateOne).toList();
    }

    private ValidatedImage validateOne(MultipartFile file) {
        String display = sanitizeName(file.getOriginalFilename(), "image");
        if (file.getSize() > MAX_BYTES) {
            throw ApiException.badRequest("\"" + display + "\" is larger than 5 MB.");
        }
        String declared = file.getContentType() == null ? "" : file.getContentType().toLowerCase();
        if (!declared.equals("image/jpeg") && !declared.equals("image/png")) {
            throw ApiException.badRequest("\"" + display + "\" is not allowed. Only JPG and PNG images are accepted.");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw ApiException.badRequest("\"" + display + "\" could not be read.");
        }
        if (bytes.length > MAX_BYTES) {
            throw ApiException.badRequest("\"" + display + "\" is larger than 5 MB.");
        }
        String detected = detectType(bytes);
        if (detected == null || !detected.equals(declared)) {
            throw ApiException.badRequest("\"" + display + "\" is not a valid JPG or PNG image.");
        }
        checkDecodable(bytes, display);
        String ext = detected.equals("image/png") ? ".png" : ".jpg";
        return new ValidatedImage(bytes, detected, ext, display);
    }

    /** Content-type verification by magic bytes - the browser-supplied type is never trusted alone. */
    static String detectType(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        byte[] png = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        if (b.length >= png.length) {
            for (int i = 0; i < png.length; i++) {
                if (b[i] != png[i]) {
                    return null;
                }
            }
            return "image/png";
        }
        return null;
    }

    private void checkDecodable(byte[] bytes, String display) {
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> readers = in == null ? null : ImageIO.getImageReaders(in);
            if (readers == null || !readers.hasNext()) {
                throw ApiException.badRequest("\"" + display + "\" is not a valid JPG or PNG image.");
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(in);
                long pixels = (long) reader.getWidth(0) * reader.getHeight(0);
                if (pixels <= 0 || pixels > MAX_PIXELS) {
                    throw ApiException.badRequest("\"" + display + "\" has unsupported dimensions.");
                }
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException e) {
            if (e instanceof ApiException api) {
                throw api;
            }
            throw ApiException.badRequest("\"" + display + "\" is not a valid JPG or PNG image.");
        }
    }

    /** Writes the file under a random UUID name; the user-supplied name is never used on disk. */
    public StoredImage store(ValidatedImage image) {
        String stored = UUID.randomUUID() + image.extension();
        try {
            Files.write(resolveInsideRoot(stored), image.bytes(), StandardOpenOption.CREATE_NEW);
        } catch (IOException e) {
            throw new IllegalStateException("Could not store uploaded image", e);
        }
        return new StoredImage(stored, image.originalName(), image.contentType(), image.bytes().length);
    }

    public Resource load(String storedFileName) {
        Path p = resolveInsideRoot(storedFileName);
        if (!Files.isRegularFile(p)) {
            throw ApiException.notFound("Image not found.");
        }
        return new FileSystemResource(p);
    }

    public void deleteQuietly(String storedFileName) {
        try {
            Files.deleteIfExists(resolveInsideRoot(storedFileName));
        } catch (IOException | RuntimeException ignored) {
            // best effort clean-up
        }
    }

    public Path getRoot() {
        return root;
    }

    private Path resolveInsideRoot(String name) {
        Path p = root.resolve(name).normalize();
        if (!p.startsWith(root)) {
            throw ApiException.badRequest("Invalid file name.");
        }
        return p;
    }

    static String sanitizeName(String original, String fallback) {
        if (original == null) {
            return fallback;
        }
        String name = original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1);
        name = name.replaceAll("[^A-Za-z0-9._ \\-]", "_").trim();
        if (name.length() > 100) {
            name = name.substring(name.length() - 100);
        }
        return name.isBlank() ? fallback : name;
    }
}

package com.helishop.core.modules.media.service;

import com.helishop.core.common.exception.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.file.*;
import java.util.UUID;

@Service
@Slf4j
public class SellerImages {
    public static String url(String value) {
        if (value == null || value.isBlank()) return null;
        String clean = value.strip();
        try {
            var uri = URI.create(clean);
            if (("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                    && uri.getHost() != null && uri.getUserInfo() == null) return clean;
            if (clean.matches("/uploads/[A-Za-z0-9_./-]+") && !clean.contains("..")) return clean;
        } catch (IllegalArgumentException ex) {
            throw new AppException(ErrorCode.INVALID_REQUEST, "Đường dẫn ảnh không hợp lệ");
        }
        throw new AppException(ErrorCode.INVALID_REQUEST, "Ảnh cần URL http/https hoặc đường dẫn /uploads/");
    }

    public String store(Long shopId, MultipartFile file) {
        if (file.getSize() > 5 * 1024 * 1024L) throw new AppException(ErrorCode.FILE_TOO_LARGE);
        try (var raw = file.getInputStream(); var input = new MemoryCacheImageInputStream(raw)) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw invalid();
            var reader = readers.next();
            try {
                reader.setInput(input);
                String format = reader.getFormatName().toLowerCase(java.util.Locale.ROOT);
                if (!("jpeg".equals(format) || "png".equals(format)) || !("image/" + format).equals(file.getContentType())
                        || (long) reader.getWidth(0) * reader.getHeight(0) > 16000000) throw invalid();
                var image = reader.read(0);
                String name = shopId + "-" + UUID.randomUUID() + "." + format;
                Path dir = Files.createDirectories(Path.of("uploads", "shops"));
                try (var output = Files.newOutputStream(dir.resolve(name), StandardOpenOption.CREATE_NEW)) {
                    if (!ImageIO.write(image, format, output)) throw invalid();
                }
                return "/uploads/shops/" + name;
            } finally { reader.dispose(); }
        } catch (javax.imageio.IIOException ex) {
            throw invalid();
        } catch (IOException ex) {
            log.error("Không thể lưu ảnh shop {}", shopId, ex);
            throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION, "Không thể lưu ảnh");
        }
    }

    private AppException invalid() {
        return new AppException(ErrorCode.INVALID_REQUEST, "Cần ảnh PNG hoặc JPEG hợp lệ tối đa 16 megapixel");
    }
}

package com.snow.trade.aftersale.service;

import com.snow.trade.common.BizException;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.List;

/** 以实际解码格式为准。先限制大小和像素数，再解码以拒绝损坏的图片。 */
record Evidence(String type, byte[] bytes) {
    static List<Evidence> validate(List<MultipartFile> images) {
        if (images == null || images.isEmpty() || images.size() > 4) {
            throw new BizException(400, "请上传 1 至 4 张售后凭证图片");
        }
        return images.stream().map(Evidence::read).toList();
    }

    private static Evidence read(MultipartFile file) {
        if (file.isEmpty() || file.getSize() > 3 * 1024 * 1024) {
            throw new BizException(400, "单张图片不能为空或超过 3 MB");
        }
        try {
            byte[] bytes = file.getBytes();
            try (var in = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
                Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
                if (!readers.hasNext()) throw new IOException();
                ImageReader reader = readers.next();
                try {
                    String type = switch (reader.getFormatName().toUpperCase(java.util.Locale.ROOT)) {
                        case "JPEG" -> "image/jpeg";
                        case "PNG" -> "image/png";
                        default -> throw new IOException();
                    };
                    reader.setInput(in, true, true);
                    if ((long) reader.getWidth(0) * reader.getHeight(0) > 16_000_000) {
                        throw new BizException(400, "图片分辨率过高，请压缩后再提交");
                    }
                    reader.read(0).flush();
                    return new Evidence(type, bytes);
                } finally {
                    reader.dispose();
                }
            }
        } catch (IOException | IllegalArgumentException | IndexOutOfBoundsException ex) {
            throw new BizException(400, "请上传有效的 JPG 或 PNG 图片");
        }
    }
}

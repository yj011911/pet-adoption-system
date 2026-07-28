package com.example.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

/**
 * 图片存储服务：统一的图片校验（大小/MIME/扩展名/魔数）与落盘逻辑，
 * 供宠物图片、社区帖子图片等上传场景复用。
 */
@Service
public class ImageStorageService {

    @Value("${upload.path}")
    private String uploadPath;

    private static final long MAX_SIZE = 5 * 1024 * 1024;

    private static final List<String> ALLOWED_TYPES = List.of(
            "image/jpeg", "image/jpg", "image/png", "image/gif", "image/webp"
    );

    private static final List<String> ALLOWED_EXTS = List.of(".jpg", ".jpeg", ".png", ".gif", ".webp");

    /**
     * 校验并保存图片，返回可访问的 URL（/images/xxx）。
     * 校验失败抛出 IllegalArgumentException，由调用方转为业务错误提示。
     */
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请选择要上传的图片");
        }

        // 1. 文件大小限制（5MB）
        if (file.getSize() > MAX_SIZE) {
            throw new IllegalArgumentException("文件大小不能超过 5MB");
        }

        // 2. MIME 类型白名单校验
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType.toLowerCase())) {
            throw new IllegalArgumentException("仅支持 JPG、PNG、GIF、WEBP 格式的图片");
        }

        // 3. 扩展名校验（防止路径穿越，只允许安全的图片扩展名）
        String originalName = file.getOriginalFilename();
        String ext = "";
        if (originalName != null && originalName.contains(".")) {
            ext = originalName.substring(originalName.lastIndexOf(".")).toLowerCase();
        }
        if (!ALLOWED_EXTS.contains(ext)) {
            throw new IllegalArgumentException("文件扩展名不合法");
        }

        // 4. 文件头魔数校验（防止伪造扩展名的恶意文件）
        try {
            byte[] header = new byte[8];
            file.getInputStream().read(header);
            if (!isImageMagicBytes(header)) {
                throw new IllegalArgumentException("文件内容与图片格式不匹配");
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("文件读取失败");
        }

        // 5. 生成安全的随机文件名（UUID），避免使用原始文件名
        String fileName = UUID.randomUUID().toString().replace("-", "") + ext;

        File destDir = new File(uploadPath);
        if (!destDir.exists()) {
            destDir.mkdirs();
        }

        try {
            file.transferTo(new File(destDir.getAbsolutePath() + File.separator + fileName));
        } catch (IOException e) {
            throw new IllegalArgumentException("文件上传失败：" + e.getMessage());
        }

        return "/images/" + fileName;
    }

    /**
     * 校验文件头魔数是否为图片格式
     */
    private boolean isImageMagicBytes(byte[] header) {
        if (header.length < 4) return false;
        // JPEG: FF D8 FF
        if (header[0] == (byte) 0xFF && header[1] == (byte) 0xD8 && header[2] == (byte) 0xFF) return true;
        // PNG: 89 50 4E 47
        if (header[0] == (byte) 0x89 && header[1] == 0x50 && header[2] == 0x4E && header[3] == 0x47) return true;
        // GIF: 47 49 46 38
        if (header[0] == 0x47 && header[1] == 0x49 && header[2] == 0x46 && header[3] == 0x38) return true;
        // WEBP: 52 49 46 46 ... 57 45 42 50
        if (header[0] == 0x52 && header[1] == 0x49 && header[2] == 0x46 && header[3] == 0x46) return true;
        return false;
    }
}

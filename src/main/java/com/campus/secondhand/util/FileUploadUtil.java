
package com.campus.secondhand.util;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.UUID;

public class FileUploadUtil {

    // 图片保存目录：项目运行目录下的 uploads
    private static final String UPLOAD_DIR = "uploads";

    // 允许上传的图片类型
    private static final Set<String> ALLOWED_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp"
    );

    // 最大图片大小：5MB
    private static final long MAX_SIZE = 5 * 1024 * 1024;

    /**
     * 上传图片并返回访问路径
     */
    public static String uploadImage(MultipartFile file, String folder) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请选择要上传的图片！");
        }

        // 检查文件大小
        if (file.getSize() > MAX_SIZE) {
            throw new IllegalArgumentException("图片大小不能超过5MB！");
        }

        // 检查 MIME 类型
        String contentType = file.getContentType();

        if (contentType == null || !ALLOWED_TYPES.contains(contentType)) {
            throw new IllegalArgumentException("仅支持 JPG、PNG、WEBP 格式图片！");
        }

        // 根据 MIME 类型确定扩展名，不信任客户端原始文件名
        String extension = switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> throw new IllegalArgumentException("不支持的图片格式！");
        };

        try {
            // 规范化目录，防止目录穿越
            Path basePath = Paths.get(UPLOAD_DIR)
                    .toAbsolutePath()
                    .normalize();

            Path targetDirectory = basePath.resolve(folder).normalize();

            if (!targetDirectory.startsWith(basePath)) {
                throw new IllegalArgumentException("非法上传目录！");
            }

            Files.createDirectories(targetDirectory);

            // 使用随机文件名，避免重名覆盖
            String fileName = UUID.randomUUID() + extension;

            Path targetPath = targetDirectory.resolve(fileName).normalize();

            if (!targetPath.startsWith(targetDirectory)) {
                throw new IllegalArgumentException("非法文件路径！");
            }

            // 保存文件
            file.transferTo(targetPath);

            // 返回供前端访问的 URL
            return "/" + UPLOAD_DIR + "/" + folder + "/" + fileName;

        } catch (IOException e) {
            throw new RuntimeException("图片上传失败：" + e.getMessage(), e);
        }
    }
}


package com.campus.secondhand.controller;

import com.campus.secondhand.entity.User;
import com.campus.secondhand.mapper.UserMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.Resource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Path;
import java.nio.file.Paths;

@RestController
@RequestMapping("/api/user/admin")
public class MerchantAuditController {

    private final UserMapper userMapper;

    public MerchantAuditController(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    /**
     * 管理员查看商家的营业执照或身份证图片
     * type：business-license 或 id-card
     */
    @GetMapping("/{id}/documents/{type}")
    public ResponseEntity<Resource> getMerchantDocument(
            @PathVariable Long id,
            @PathVariable String type,
            HttpServletRequest request) {

        // 再次确认当前用户是管理员
        String role = (String) request.getAttribute("role");
        if (!"ADMIN".equalsIgnoreCase(role)) {
            return ResponseEntity.status(403).build();
        }

        User user = userMapper.selectById(id);

        if (user == null || !"MERCHANT".equalsIgnoreCase(user.getRole())) {
            return ResponseEntity.notFound().build();
        }

        String imagePath;

        if ("business-license".equals(type)) {
            imagePath = user.getBusinessLicenseUrl();
        } else if ("id-card".equals(type)) {
            imagePath = user.getIdCardUrl();
        } else {
            return ResponseEntity.badRequest().build();
        }

        if (imagePath == null || imagePath.isBlank()) {
            return ResponseEntity.notFound().build();
        }

        try {
            // 只允许访问 uploads/merchants 目录下的文件
            Path basePath = Paths.get("uploads/merchants")
                    .toAbsolutePath().normalize();

            String relativePath = imagePath.replace("\\", "/");

            if (!relativePath.startsWith("/uploads/merchants/")) {
                return ResponseEntity.badRequest().build();
            }

            Path filePath = Paths.get(relativePath.substring(1))
                    .toAbsolutePath().normalize();

            if (!filePath.startsWith(basePath)) {
                return ResponseEntity.badRequest().build();
            }

            Resource resource = new FileSystemResource(filePath);

            if (!resource.exists() || !resource.isReadable()) {
                return ResponseEntity.notFound().build();
            }

            String fileName = filePath.getFileName().toString()
                    .toLowerCase();

            MediaType mediaType;

            if (fileName.endsWith(".jpg") || fileName.endsWith(".jpeg")) {
                mediaType = MediaType.IMAGE_JPEG;
            } else if (fileName.endsWith(".png")) {
                mediaType = MediaType.IMAGE_PNG;
            } else if (fileName.endsWith(".webp")) {
                mediaType = MediaType.parseMediaType("image/webp");
            } else {
                return ResponseEntity.badRequest().build();
            }

            return ResponseEntity.ok()
                    .contentType(mediaType)
                    .header(
                            HttpHeaders.CONTENT_DISPOSITION,
                            "inline; filename=\"" + filePath.getFileName() + "\""
                    )
                    .body(resource);

        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}

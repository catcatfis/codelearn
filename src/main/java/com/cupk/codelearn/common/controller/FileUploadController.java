package com.cupk.codelearn.common.controller;

import com.cupk.codelearn.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

/**
 * 文件上传控制器
 */
@Tag(name = "文件上传")
@RestController
@RequestMapping("/upload")
@Slf4j
public class FileUploadController {

    private static final String UPLOAD_DIR = System.getProperty("user.dir") + File.separator + "uploads";

    @Operation(summary = "上传图片文件")
    @PostMapping("/image")
    public R<String> uploadImage(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        return uploadFile(file, "image", new String[]{"jpg", "jpeg", "png", "gif", "webp"}, 10 * 1024 * 1024, request);
    }

    @Operation(summary = "上传视频文件")
    @PostMapping("/video")
    public R<String> uploadVideo(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        return uploadFile(file, "video", new String[]{"mp4", "webm", "ogg"}, 100 * 1024 * 1024, request);
    }

    private R<String> uploadFile(MultipartFile file, String type, String[] allowedExts, long maxSize, HttpServletRequest request) {
        if (file == null || file.isEmpty()) {
            return R.error("文件不能为空");
        }

        if (file.getSize() > maxSize) {
            return R.error("文件大小超过限制");
        }

        String originalName = file.getOriginalFilename();
        String ext = getExtension(originalName);
        if (ext == null || !isAllowed(ext, allowedExts)) {
            return R.error("不支持的文件格式，允许: " + String.join(", ", allowedExts));
        }

        try {
            Path dir = Paths.get(UPLOAD_DIR, type);
            if (!Files.exists(dir)) {
                Files.createDirectories(dir);
            }

            String fileName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
            Path target = dir.resolve(fileName);
            file.transferTo(target.toFile());

            String baseUrl = request.getScheme() + "://" + request.getServerName() + ":" + request.getServerPort();
            String url = baseUrl + "/api/uploads/" + type + "/" + fileName;
            log.info("上传{}成功: {}", type, url);
            return R.ok(url);
        } catch (IOException e) {
            log.error("上传{}失败", type, e);
            return R.error("上传失败: " + e.getMessage());
        }
    }

    private String getExtension(String filename) {
        if (filename == null) return null;
        int idx = filename.lastIndexOf('.');
        return idx > 0 ? filename.substring(idx + 1).toLowerCase() : null;
    }

    private boolean isAllowed(String ext, String[] allowed) {
        for (String a : allowed) {
            if (a.equalsIgnoreCase(ext)) return true;
        }
        return false;
    }
}

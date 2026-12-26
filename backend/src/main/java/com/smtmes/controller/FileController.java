package com.smtmes.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/files")
public class FileController {

    @PostMapping("/upload")
    public Map<String, Object> upload(@RequestParam("file") MultipartFile file) throws IOException {
        Map<String, Object> out = new LinkedHashMap<>();
        if (file.isEmpty()) {
            out.put("success", false);
            out.put("message", "文件为空");
            return out;
        }
        Path dir = Paths.get("uploads");
        Files.createDirectories(dir);
        String original = file.getOriginalFilename() == null ? "image.jpg" : file.getOriginalFilename();
        String ext = "";
        int dot = original.lastIndexOf('.');
        if (dot >= 0) {
            ext = original.substring(dot).toLowerCase();
        }
        String name = UUID.randomUUID().toString().replace("-", "") + ext;
        file.transferTo(dir.resolve(name).toAbsolutePath().toFile());
        out.put("success", true);
        out.put("url", "/uploads/" + name);
        return out;
    }
}

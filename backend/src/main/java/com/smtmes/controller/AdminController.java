package com.smtmes.controller;

import com.smtmes.service.DemoResetService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final DemoResetService demoResetService;

    public AdminController(DemoResetService demoResetService) {
        this.demoResetService = demoResetService;
    }

    @PostMapping("/reset-demo")
    public Map<String, Object> resetDemo() {
        return demoResetService.reset();
    }
}

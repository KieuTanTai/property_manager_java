package com.example.gateway.presentation.controller;

import com.example.gateway.application.service.ModuleProxyService;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GatewayProxyController {
    private final ModuleProxyService proxyService;

    public GatewayProxyController(ModuleProxyService proxyService) {
        this.proxyService = proxyService;
    }

    @RequestMapping("/api/**")
    public ResponseEntity<byte[]> proxy(HttpServletRequest request) throws IOException {
        return proxyService.forward(request);
    }
}

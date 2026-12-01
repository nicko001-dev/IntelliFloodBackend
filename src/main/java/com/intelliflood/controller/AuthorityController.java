package com.intelliflood.controller;

import com.intelliflood.dto.DashboardOut;
import com.intelliflood.service.AuthorityService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/authorities")
public class AuthorityController {

    private final AuthorityService authorityService;

    public AuthorityController(AuthorityService authorityService) {
        this.authorityService = authorityService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardOut> dashboard() {
        return ResponseEntity.ok(authorityService.dashboard());
    }
}

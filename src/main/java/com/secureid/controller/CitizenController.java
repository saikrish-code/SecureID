package com.secureid.controller;

import com.secureid.dto.CitizenResponse;
import com.secureid.dto.RegisterCitizenRequest;
import com.secureid.service.CitizenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/citizens")
@Tag(name = "Citizens (OFFICER, ADMIN)")
@SecurityRequirement(name = "bearerAuth")
public class CitizenController {

    private final CitizenService service;

    public CitizenController(CitizenService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Register a citizen")
    public ResponseEntity<CitizenResponse> register(@Valid @RequestBody RegisterCitizenRequest request) {
        CitizenResponse created = service.register(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a citizen and their documents")
    public CitizenResponse get(@PathVariable Long id) {
        return service.get(id);
    }
}

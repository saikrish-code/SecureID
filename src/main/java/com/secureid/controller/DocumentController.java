package com.secureid.controller;

import com.secureid.dto.DocumentResponse;
import com.secureid.dto.IssueDocumentRequest;
import com.secureid.dto.VerifyResponse;
import com.secureid.service.DocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@Tag(name = "Documents (revoke: ADMIN only)")
@SecurityRequirement(name = "bearerAuth")
public class DocumentController {

    private final DocumentService service;

    public DocumentController(DocumentService service) {
        this.service = service;
    }

    @PostMapping("/citizens/{citizenId}/documents")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Issue a document to a citizen")
    public DocumentResponse issue(@PathVariable Long citizenId, @Valid @RequestBody IssueDocumentRequest request) {
        return service.issue(citizenId, request);
    }

    @GetMapping("/documents/{documentNumber}/verify")
    @Operation(summary = "Verify a document (status, format, expiry)")
    public VerifyResponse verify(@PathVariable String documentNumber) {
        return service.verify(documentNumber);
    }

    @PostMapping("/documents/{documentNumber}/revoke")
    @Operation(summary = "Revoke a document")
    public DocumentResponse revoke(@PathVariable String documentNumber) {
        return service.revoke(documentNumber);
    }
}

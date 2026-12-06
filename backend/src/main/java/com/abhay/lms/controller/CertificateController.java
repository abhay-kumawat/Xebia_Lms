package com.abhay.lms.controller;

import com.abhay.lms.dto.assessment.AssessmentDtos.PublicCertificateVerificationResponse;
import com.abhay.lms.response.ApiResponse;
import com.abhay.lms.service.CertificateService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/certificates")
public class CertificateController {

    private final CertificateService certificateService;

    public CertificateController(CertificateService certificateService) {
        this.certificateService = certificateService;
    }

    @GetMapping("/verify/{certificateId}")
    public ResponseEntity<ApiResponse> verifyCertificate(@PathVariable String certificateId) {
        PublicCertificateVerificationResponse result = certificateService.verifyPublicCertificate(certificateId);
        return ResponseEntity.ok(new ApiResponse("Certificate verification completed", result));
    }
}

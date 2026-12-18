
package com.paylink.reconciliation.api;

import com.paylink.reconciliation.application.ReconciliationService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reconciliation")
public class ReconciliationController {

    private final ReconciliationService service;

    public ReconciliationController(ReconciliationService service) {
        this.service = service;
    }

    @PostMapping(
            value = "/settlements",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ReconciliationService.Result upload(
            @RequestParam String billerCode,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate reportDate,
            @RequestPart MultipartFile file
    ) throws IOException {

        return service.importSettlement(
                billerCode,
                reportDate,
                file.getInputStream()
        );
    }

    @GetMapping("/{reportId}/discrepancies")
    public List<Map<String, Object>> discrepancies(
            @PathVariable long reportId
    ) {

        return service.discrepancies(reportId);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleInvalidSettlement(
            IllegalArgumentException exception
    ) {

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Map.of(
                        "error",
                        exception.getMessage() == null
                                ? "Invalid settlement CSV"
                                : exception.getMessage()
                ));
    }
}

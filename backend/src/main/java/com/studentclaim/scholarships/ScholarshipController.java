package com.studentclaim.scholarships;

import com.studentclaim.scholarships.ScholarshipCatalogDtos.ScholarshipRecord;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.ScholarshipSummary;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/scholarships")
public class ScholarshipController {

    private final ScholarshipCatalogService catalogService;

    public ScholarshipController(ScholarshipCatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public ResponseEntity<List<ScholarshipSummary>> listScholarships() {
        return ResponseEntity.ok(catalogService.getSummaries());
    }

    @GetMapping("/{code}")
    public ResponseEntity<ScholarshipRecord> getScholarshipByCode(@PathVariable String code) {
        return catalogService.findByCode(code)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}

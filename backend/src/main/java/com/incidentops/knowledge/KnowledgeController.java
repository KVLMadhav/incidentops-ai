package com.incidentops.knowledge;

import com.incidentops.incident.IncidentDtos.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/teams/{teamId}/knowledge")
public class KnowledgeController {
    private final KnowledgeService service;
    public KnowledgeController(KnowledgeService service) { this.service = service; }

    @PostMapping("/documents")
    public ResponseEntity<KnowledgeService.DocumentView> ingest(Authentication auth, @PathVariable String teamId,
                                                                @Valid @RequestBody KnowledgeService.IngestRequest request) {
        var result = service.ingest(auth.getName(), teamId, request);
        return ResponseEntity.status(result.unchanged() ? 200 : 201).body(result);
    }

    @GetMapping("/documents")
    public PageResponse<KnowledgeService.DocumentView> list(Authentication auth, @PathVariable String teamId,
            @RequestParam(defaultValue = "false") boolean includeSuperseded,
            @RequestParam(defaultValue = "0") @Min(0) @Max(10000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.list(auth.getName(), teamId, includeSuperseded, page, size);
    }

    @GetMapping("/documents/{documentId}")
    public KnowledgeService.DocumentDetail detail(Authentication auth, @PathVariable String teamId, @PathVariable String documentId) {
        return service.detail(auth.getName(), teamId, documentId);
    }

    @GetMapping("/search")
    public KnowledgeService.SearchResponse search(Authentication auth, @PathVariable String teamId,
            @RequestParam @NotBlank @Size(max = KnowledgeService.MAX_QUERY) String q,
            @RequestParam(defaultValue = "HYBRID") HybridRanker.Mode mode,
            @RequestParam(required = false) String serviceId,
            @RequestParam(defaultValue = "5") @Min(1) @Max(KnowledgeService.MAX_RESULTS) int limit) {
        return service.search(auth.getName(), teamId, q, mode, serviceId, limit);
    }
}

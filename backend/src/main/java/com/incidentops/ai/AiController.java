package com.incidentops.ai;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/teams/{teamId}")
public class AiController {
    private final AiInvestigationService service;
    public AiController(AiInvestigationService service) { this.service = service; }

    @GetMapping("/ai/status")
    public AiInvestigationService.Status status(Authentication auth, @PathVariable String teamId) { return service.status(auth.getName(), teamId); }

    @PostMapping("/incidents/{incidentId}/ai-investigation")
    public ResponseEntity<AiInvestigationService.InvestigationView> run(Authentication auth, @PathVariable String teamId, @PathVariable String incidentId) {
        return ResponseEntity.status(201).body(service.investigate(auth.getName(), teamId, incidentId));
    }

    @GetMapping("/incidents/{incidentId}/ai-investigations")
    public List<AiInvestigationService.InvestigationView> list(Authentication auth, @PathVariable String teamId, @PathVariable String incidentId) {
        return service.list(auth.getName(), teamId, incidentId);
    }
}

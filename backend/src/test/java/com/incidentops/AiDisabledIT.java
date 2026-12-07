package com.incidentops;

import com.incidentops.entity.*;
import com.incidentops.identity.team.*;
import com.incidentops.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import java.time.Instant;
import java.util.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Runs on H2 with the default (AI disabled) configuration: AI endpoints say so, everything else keeps working. */
@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test")
class AiDisabledIT {
    @Autowired MockMvc mvc; @Autowired JdbcTemplate jdbc; @Autowired UserRepository users; @Autowired AuthSessionRepository sessions;
    @Autowired TeamRepository teams; @Autowired TeamMemberRepository members; @Autowired PasswordEncoder passwords; @Autowired JwtEncoder encoder;
    User admin, viewer; Team team;

    @BeforeEach void seed() {
        members.deleteAll(); teams.deleteAll(); sessions.deleteAll(); users.deleteAll();
        String hash = passwords.encode("Test-password-123!");
        admin = users.save(new User("ai-off-admin@example.test", "Admin", hash, Role.ADMIN));
        viewer = users.save(new User("ai-off-viewer@example.test", "Viewer", hash, Role.VIEWER));
        team = teams.save(new Team("AI Off Team"));
        members.saveAll(List.of(new TeamMember(team.getId(), admin.getId(), Role.ADMIN), new TeamMember(team.getId(), viewer.getId(), Role.VIEWER)));
    }
    @Test void statusReportsDisabledAndInvestigationIsRefusedWithAStableCode() throws Exception {
        mvc.perform(get("/api/v1/teams/" + team.getId() + "/ai/status").header("Authorization", bearer(viewer)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.enabled").value(false));
        mvc.perform(post("/api/v1/teams/" + team.getId() + "/incidents/missing/ai-investigation").header("Authorization", bearer(admin)))
            .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.code").value("AI_DISABLED"));
        mvc.perform(post("/api/v1/teams/" + team.getId() + "/incidents/missing/ai-investigation").header("Authorization", bearer(viewer)))
            .andExpect(status().isForbidden());
    }
    @Test void ordinaryApisStayHealthyWithAiOff() throws Exception {
        mvc.perform(get("/api/v1/teams/" + team.getId() + "/incidents").header("Authorization", bearer(admin))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/teams/" + team.getId() + "/summary").header("Authorization", bearer(admin))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/teams/" + team.getId() + "/notifications").header("Authorization", bearer(admin))).andExpect(status().isOk());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }
    private String bearer(User user) {
        Instant now = Instant.now(); var session = sessions.saveAndFlush(new AuthSession(user.getId(), now.plusSeconds(3600)));
        var claims = JwtClaimsSet.builder().issuer("incident-ops").audience(List.of("incident-ops-api")).subject(user.getId())
            .claim("sid", session.getId()).issuedAt(now).notBefore(now).expiresAt(now.plusSeconds(900)).id(UUID.randomUUID().toString()).build();
        return "Bearer " + encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }
}

package cl.krisis.api;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class HealthController {
    @Value("${krisis.demo-mode:true}") private boolean demoMode;
    private final ObjectProvider<JdbcTemplate> jdbcProvider;

    public HealthController(ObjectProvider<JdbcTemplate> jdbcProvider) {
        this.jdbcProvider = jdbcProvider;
    }

    @GetMapping("/api/v1/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("application", "KRISIS API");
        body.put("mode", demoMode ? "DEMO_IN_MEMORY" : "ORACLE");
        if (demoMode) {
            body.put("status", "UP");
            body.put("database", "not_configured_demo_mode");
            return ResponseEntity.ok(body);
        }
        try {
            JdbcTemplate jdbc = jdbcProvider.getObject();
            Integer result = jdbc.queryForObject("SELECT 1 FROM dual", Integer.class);
            body.put("status", result != null && result == 1 ? "UP" : "DOWN");
            body.put("database", "oracle_connected");
            return ResponseEntity.ok(body);
        } catch (Exception ex) {
            body.put("status", "DOWN");
            body.put("database", "oracle_disconnected");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(body);
        }
    }

    @GetMapping("/api/v1/info")
    public Map<String, Object> info() {
        return Map.of("application", "KRISIS", "apiVersion", "v1", "demoMode", demoMode,
            "persistence", demoMode ? "IN_MEMORY" : "ORACLE",
            "catalogSource", demoMode ? "DEMO" : "ORACLE_TEMPORARY_UNTIL_MONGODB",
            "audioStorage", "BROWSER_INDEXEDDB_ONLY",
            "mongodbIntegration", "PENDING");
    }
}

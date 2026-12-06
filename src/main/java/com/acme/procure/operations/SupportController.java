package com.acme.procure.operations;

import java.sql.SQLException;
import java.util.Map;
import javax.sql.DataSource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/support")
public class SupportController {
  private final DataSource source;

  public SupportController(DataSource source) {
    this.source = source;
  }

  @GetMapping("/bundle")
  @PreAuthorize("hasRole('MANAGER')")
  public Map<String, String> bundle() throws SQLException {
    try (var connection = source.getConnection()) {
      return Map.of("service", "procureflow", "database", connection.isValid(2) ? "UP" : "DOWN");
    }
  }
}

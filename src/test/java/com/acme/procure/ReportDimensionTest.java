package com.acme.procure;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.acme.procure.common.JsonCodec;
import com.acme.procure.reporting.*;
import com.acme.procure.security.Actor;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class ReportDimensionTest {
  private final Actor actor = new Actor(UUID.randomUUID(), UUID.randomUUID(), "user@example.test", "ANALYST");

  @Test
  void exportOfLegacyDefinitionUsesTheSameDefaultDimensionAsPreview() {
    var jdbc = mock(JdbcTemplate.class);
    var id = UUID.randomUUID();
    when(jdbc.queryForList("SELECT * FROM report_definition WHERE organization_id=? AND id=?",
        actor.organizationId(), id)).thenReturn(List.of(Map.of("options", "{\"dimension\":\"retired\"}")));
    var definitions = new ReportRepository(jdbc, new JsonCodec(new ObjectMapper()));
    var query = new AggregateQuery(jdbc);
    new ReportExportService(definitions, query).export(actor, id);
    query.execute(actor.organizationId(), "status");
    for (String column : List.of("department", "status")) {
      verify(jdbc).queryForList("SELECT " + column + " AS label, SUM(total) AS amount FROM invoice WHERE organization_id=? GROUP BY 1 ORDER BY 1", actor.organizationId());
    }
  }
}

package com.acme.procure;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.acme.procure.common.ApiException;
import com.acme.procure.document.*;
import com.acme.procure.security.Actor;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class DocumentPreviewTest {
  private final Actor actor = new Actor(UUID.randomUUID(), UUID.randomUUID(), "user@example.test", "ANALYST");

  @Test
  void previewUsesBothOwnershipAndArchivePredicates() {
    var jdbc = mock(JdbcTemplate.class);
    var service = new DocumentService(new DocumentRepository(jdbc));
    String sql = "SELECT title,body FROM document WHERE organization_id=? AND id=? AND archived=false";
    when(jdbc.queryForList(sql, actor.organizationId(), 7L))
        .thenReturn(List.of(Map.of("title", "Memo", "body", "Draft")));
    assertEquals("Memo\n\nDraft", service.preview(actor, 7L));
    assertEquals(404, assertThrows(ApiException.class, () -> service.preview(actor, 8L)).status().value());
    verify(jdbc).queryForList(sql, actor.organizationId(), 8L);
  }
}

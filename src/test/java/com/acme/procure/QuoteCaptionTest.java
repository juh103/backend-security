package com.acme.procure;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.acme.procure.common.JsonCodec;
import com.acme.procure.worker.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class QuoteCaptionTest {
  @Test
  void assemblerKeepsProfileOwnershipAndTreatsSupplierNameAsLiteral() {
    UUID org = UUID.randomUUID();
    var profiles = mock(PresentationProfile.class);
    when(profiles.load(org)).thenReturn(Map.of(
        "totalCaption", "#{#supplier} | ${total} #{#currency}", "currency", "KRW"));
    var assembler = new QuoteDocumentAssembler(profiles, new PresentationOptions(),
        new CaptionRenderer(), new JsonCodec(new ObjectMapper()));
    assertEquals("Supplier ${total} | 20 KRW", assembler.assemble(Map.of(
        "organization_id", org, "supplier_name", "Supplier ${total}", "total", 20,
        "preferences", "{\"locale\":\"ko-KR\",\"totalCaption\":\"obsolete\",\"currency\":\"USD\"}")));
  }
}

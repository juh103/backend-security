package com.acme.procure;

import static org.junit.jupiter.api.Assertions.*;

import com.acme.procure.common.CsvWriter;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CsvWriterTest {
  @Test
  void csvPreservesColumnsAndNumbersAndEncodesFormulaPrefixesAsText() {
    var row = Map.<String, Object>of("name", " @name", "note", "a,\"b\"", "amount", -8);
    assertEquals("name,note,amount\r\n\"' @name\",\"a,\"\"b\"\"\",\"-8\"\r\n",
        CsvWriter.write(List.of("name", "note", "amount"), List.of(row)));
  }
}

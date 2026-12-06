package com.acme.procure;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.acme.procure.operations.SupportController;
import java.sql.Connection;
import java.util.Map;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;

class SupportControllerTest {
  @Test
  void supportResponseContainsOnlyServiceHealth() throws Exception {
    var source = mock(DataSource.class);
    var connection = mock(Connection.class);
    when(source.getConnection()).thenReturn(connection);
    when(connection.isValid(2)).thenReturn(true);
    assertEquals(Map.of("service", "procureflow", "database", "UP"), new SupportController(source).bundle());
    verify(connection).close();
  }
}

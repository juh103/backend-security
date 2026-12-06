package com.acme.procure.worker;

import java.util.*;
import org.springframework.stereotype.Component;

@Component
public class PresentationOptions {
  public Map<String, Object> resolve(
      Map<String, Object> defaults, Map<String, Object> preferences) {
    Map<String, Object> resolved = new LinkedHashMap<>(defaults);
    if (preferences.get("locale") instanceof String locale) {
      resolved.put("locale", locale);
    }
    return Collections.unmodifiableMap(resolved);
  }
}

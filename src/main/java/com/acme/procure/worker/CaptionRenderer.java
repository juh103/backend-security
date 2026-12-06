package com.acme.procure.worker;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class CaptionRenderer {
  // The two literal field syntaxes were used by different profile migrations.
  private static final Pattern FIELD =
      Pattern.compile("#\\{#(supplier|total|currency)\\}|\\$\\{(supplier|total|currency)\\}");

  public String render(String template, Map<String, Object> variables) {
    return FIELD.matcher(template).replaceAll(match -> {
      String key = match.group(1) != null ? match.group(1) : match.group(2);
      return Matcher.quoteReplacement(String.valueOf(variables.get(key)));
    });
  }
}

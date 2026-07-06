package com.imscpaas.sms.util;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class TemplateRenderer {

    private static final Pattern VARIABLE_PATTERN = Pattern.compile("\\{\\{([^}]+)}}");

    public String render(String template, Map<String, String> variables) {
        if (template == null || template.isEmpty()) {
            return template;
        }
        if (variables == null || variables.isEmpty()) {
            return template;
        }

        StringBuilder result = new StringBuilder();
        Matcher matcher = VARIABLE_PATTERN.matcher(template);
        int lastEnd = 0;

        while (matcher.find()) {
            result.append(template, lastEnd, matcher.start());
            String varName = matcher.group(1).trim();
            String value = variables.get(varName);
            if (value != null) {
                result.append(value);
            } else {
                result.append(matcher.group(0));
            }
            lastEnd = matcher.end();
        }
        result.append(template.substring(lastEnd));

        return result.toString();
    }

    public String extractVariables(String template) {
        if (template == null || template.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        Matcher matcher = VARIABLE_PATTERN.matcher(template);
        while (matcher.find()) {
            if (!sb.isEmpty()) {
                sb.append(",");
            }
            sb.append(matcher.group(1).trim());
        }
        return sb.toString();
    }

    public boolean hasUnsubstitutedVariables(String template) {
        if (template == null) {
            return false;
        }
        return VARIABLE_PATTERN.matcher(template).find();
    }
}

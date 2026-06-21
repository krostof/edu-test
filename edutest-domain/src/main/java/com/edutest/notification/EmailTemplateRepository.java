package com.edutest.notification;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads email templates from JSON at startup.
 *
 * Default location: classpath:email-templates/templates.json. Override via
 * {@code app.email.templates-location} for per-environment customisation.
 * Templates are immutable after load — restart to pick up changes.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailTemplateRepository {

    private final ObjectMapper objectMapper;

    @Value("${app.email.templates-location:classpath:email-templates/templates.json}")
    private Resource templatesResource;

    private record Template(String subject, String body) {}

    private final Map<String, Template> templates = new HashMap<>();

    @PostConstruct
    void load() throws IOException {
        try (InputStream in = templatesResource.getInputStream()) {
            JsonNode root = objectMapper.readTree(in);
            JsonNode tplNode = root.path("templates");
            if (!tplNode.isObject()) {
                throw new IllegalStateException(
                        "Email templates JSON must have a top-level 'templates' object");
            }

            tplNode.fields().forEachRemaining(entry -> {
                String name = entry.getKey();
                JsonNode node = entry.getValue();
                String subject = node.path("subject").asText("");
                List<String> lines = new ArrayList<>();
                JsonNode bodyNode = node.path("body");
                if (bodyNode.isArray()) {
                    bodyNode.forEach(line -> lines.add(line.asText("")));
                } else if (bodyNode.isTextual()) {
                    lines.add(bodyNode.asText());
                }
                templates.put(name, new Template(subject, String.join("\n", lines)));
            });

            log.info("Loaded {} email templates from {}", templates.size(),
                    templatesResource.getDescription());
        }
    }

    public String subject(String name) {
        return find(name).subject();
    }

    public String body(String name) {
        return find(name).body();
    }

    private Template find(String name) {
        Template tpl = templates.get(name);
        if (tpl == null) {
            throw new IllegalArgumentException("No email template named: " + name);
        }
        return tpl;
    }
}

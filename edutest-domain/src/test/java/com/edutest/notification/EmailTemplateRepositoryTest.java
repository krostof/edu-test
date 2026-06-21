package com.edutest.notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmailTemplateRepositoryTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("Returns subject and joined body from array")
    void returnsArrayBody() throws Exception {
        String json = """
                {
                  "templates": {
                    "test-tpl": {
                      "subject": "Hi {{name}}",
                      "body": ["Line 1 {{name}}", "Line 2"]
                    }
                  }
                }
                """;
        EmailTemplateRepository repo = newRepoWith(json);

        assertThat(repo.subject("test-tpl")).isEqualTo("Hi {{name}}");
        assertThat(repo.body("test-tpl")).isEqualTo("Line 1 {{name}}\nLine 2");
        assertThat(repo.body("test-tpl").replace("{{name}}", "Bob")).isEqualTo("Line 1 Bob\nLine 2");
    }

    @Test
    @DisplayName("Returns single-line string body")
    void returnsStringBody() throws Exception {
        String json = """
                {
                  "templates": {
                    "single": {
                      "subject": "Subj",
                      "body": "One line {{x}}"
                    }
                  }
                }
                """;
        EmailTemplateRepository repo = newRepoWith(json);

        assertThat(repo.body("single").replace("{{x}}", "42")).isEqualTo("One line 42");
    }

    @Test
    @DisplayName("Throws on unknown template name")
    void throwsOnUnknown() throws Exception {
        String json = """
                { "templates": { "a": { "subject": "S", "body": [] } } }
                """;
        EmailTemplateRepository repo = newRepoWith(json);

        assertThatThrownBy(() -> repo.body("nonexistent"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("nonexistent");
    }

    @Test
    @DisplayName("Throws when JSON has no 'templates' object")
    void throwsOnMalformedJson() throws Exception {
        String json = """
                { "wrong": "shape" }
                """;
        assertThatThrownBy(() -> newRepoWith(json))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("templates");
    }

    private EmailTemplateRepository newRepoWith(String json) throws Exception {
        EmailTemplateRepository repo = new EmailTemplateRepository(objectMapper);
        ReflectionTestUtils.setField(repo, "templatesResource",
                new ByteArrayResource(json.getBytes()));
        ReflectionTestUtils.invokeMethod(repo, "load");
        return repo;
    }
}

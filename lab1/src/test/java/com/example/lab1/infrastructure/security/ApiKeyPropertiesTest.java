package com.example.lab1.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApiKeyPropertiesTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(PropertiesConfiguration.class);

    @Test
    void nullKeys_ShouldBeRejected() {
        assertThatThrownBy(() -> new ApiKeyProperties("X-API-KEY", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("app.security.api-keys");
    }

    @Test
    void onlyBlankKeys_ShouldBeRejected() {
        assertThatThrownBy(() -> new ApiKeyProperties("X-API-KEY", Arrays.asList(" ", "", null)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void blankAndNullKeys_ShouldBeDroppedWhenAKeyRemains() {
        ApiKeyProperties properties = new ApiKeyProperties("X-API-KEY", Arrays.asList("first", " ", "", null, "second"));

        assertThat(properties.apiKeys()).containsExactly("first", "second");
        assertThat(properties.apiKeyHeader()).isEqualTo("X-API-KEY");
    }

    @Test
    void startup_ShouldFailWhenPropertyIsMissing() {
        contextRunner.run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure()).rootCause()
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("No API key configured");
        });
    }

    @Test
    void startup_ShouldFailWhenPropertyIsEmpty() {
        // this is what "app.security.api-keys=${API_KEYS:}" resolves to when API_KEYS is not set
        contextRunner.withPropertyValues("app.security.api-keys=").run(context ->
                assertThat(context).hasFailed());
    }

    @Test
    void startup_ShouldSucceedWithAConfiguredKey() {
        contextRunner.withPropertyValues("app.security.api-keys=some-key,other-key").run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getBean(ApiKeyProperties.class).apiKeys())
                    .isEqualTo(List.of("some-key", "other-key"));
        });
    }

    @Configuration
    @EnableConfigurationProperties(ApiKeyProperties.class)
    static class PropertiesConfiguration {
    }
}

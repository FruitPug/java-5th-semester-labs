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

    private static final String DIGEST = TestApiKeys.sha256Hex("some-key");
    private static final String OTHER_DIGEST = TestApiKeys.sha256Hex("other-key");

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(PropertiesConfiguration.class);

    @Test
    void nullHashes_ShouldBeRejected() {
        assertThatThrownBy(() -> new ApiKeyProperties("X-API-KEY", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("app.security.api-key-hashes");
    }

    @Test
    void onlyBlankHashes_ShouldBeRejected() {
        assertThatThrownBy(() -> new ApiKeyProperties("X-API-KEY", Arrays.asList(" ", "", null)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void blankAndNullHashes_ShouldBeDroppedWhenADigestRemains() {
        ApiKeyProperties properties =
                new ApiKeyProperties("X-API-KEY", Arrays.asList(DIGEST, " ", "", null, OTHER_DIGEST));

        assertThat(properties.apiKeyHashes()).containsExactly(DIGEST, OTHER_DIGEST);
        assertThat(properties.apiKeyHeader()).isEqualTo("X-API-KEY");
    }

    @Test
    void digestsAreNormalizedToLowerCase() {
        ApiKeyProperties properties = new ApiKeyProperties("X-API-KEY", List.of(DIGEST.toUpperCase()));

        assertThat(properties.apiKeyHashes()).containsExactly(DIGEST);
    }

    @Test
    void plainTextKey_ShouldBeRejectedWithoutEchoingIt() {
        assertThatThrownBy(() -> new ApiKeyProperties("X-API-KEY", List.of(DIGEST, "my-plain-text-key")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Entry 2")
                .hasMessageContaining("SHA-256")
                .satisfies(exception -> assertThat(exception.getMessage()).doesNotContain("my-plain-text-key"));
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
        contextRunner.withPropertyValues("app.security.api-key-hashes=").run(context ->
                assertThat(context).hasFailed());
    }

    @Test
    void startup_ShouldFailWhenAPlainTextKeyIsConfigured() {
        contextRunner.withPropertyValues("app.security.api-key-hashes=dev-api-key").run(context ->
                assertThat(context).hasFailed());
    }

    @Test
    void startup_ShouldSucceedWithConfiguredDigests() {
        contextRunner.withPropertyValues("app.security.api-key-hashes=" + DIGEST + "," + OTHER_DIGEST).run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getBean(ApiKeyProperties.class).apiKeyHashes())
                    .isEqualTo(List.of(DIGEST, OTHER_DIGEST));
        });
    }

    @Configuration
    @EnableConfigurationProperties(ApiKeyProperties.class)
    static class PropertiesConfiguration {
    }
}

package com.bigfito.booking.adapter.in.web;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.validation.BindValidationException;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.UncheckedIOException;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("The service does not start without a password for its API")
class ApiSecurityPropertiesTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withInitializer(ApiSecurityPropertiesTest::useOnlyApplicationYml)
            .withUserConfiguration(PropertiesConfiguration.class);

    @Test
    void failsWhenThePasswordIsMissing() {
        runner.run(context -> assertThat(context).getFailure()
                .rootCause().isInstanceOf(BindValidationException.class).hasMessageContaining("password"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void failsWhenThePasswordIsBlank(String password) {
        runner.withPropertyValues("BOOKING_API_PASSWORD=" + password).run(context -> assertThat(context).hasFailed());
    }

    @Test
    void startsWithAPasswordAndTheDefaultUsername() {
        runner.withPropertyValues("BOOKING_API_PASSWORD=a-password").run(context ->
                assertThat(context.getBean(ApiSecurityProperties.class))
                        .isEqualTo(new ApiSecurityProperties("booking-client", "a-password")));
    }

    @Test
    void doesNotShowThePasswordAsText() {
        assertThat(new ApiSecurityProperties("client", "a-password")).asString().doesNotContain("a-password");
    }

    /** Leaves out the variables and the .env file of this machine, which could define the password. */
    private static void useOnlyApplicationYml(ConfigurableApplicationContext context) {
        MutablePropertySources sources = context.getEnvironment().getPropertySources();
        sources.remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
        sources.remove(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME);
        try {
            new YamlPropertySourceLoader().load("application", new ClassPathResource("application.yml"))
                    .forEach(sources::addLast);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Configuration
    @EnableConfigurationProperties(ApiSecurityProperties.class)
    static class PropertiesConfiguration {
    }
}

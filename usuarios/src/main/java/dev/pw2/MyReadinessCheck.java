package dev.pw2;

import java.sql.Connection;

import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.HealthCheckResponseBuilder;
import org.eclipse.microprofile.health.Readiness;

import io.agroal.api.AgroalDataSource;
import jakarta.inject.Inject;

@Readiness
public class MyReadinessCheck implements HealthCheck {
    @Inject
    AgroalDataSource dataSource;

    @Override
    public HealthCheckResponse call() {
        HealthCheckResponseBuilder response = HealthCheckResponse.named("Database connection health check");

        try (Connection connection = dataSource.getConnection()) {
            if (connection.isValid(2)) {
                return response.up().build();
            }
        } catch (Exception e) {
            response.withData("error", String.valueOf(e.getMessage()));
        }
        return response.down().build();
    }
}

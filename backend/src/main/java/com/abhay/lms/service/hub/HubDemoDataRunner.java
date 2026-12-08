package com.abhay.lms.service.hub;

import com.abhay.lms.repository.CourseRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Component
@Profile("!test")
@Order(10)
public class HubDemoDataRunner implements CommandLineRunner {

    private final HubDemoDataService demoDataService;
    private final CourseRepository courseRepository;

    public HubDemoDataRunner(HubDemoDataService demoDataService, CourseRepository courseRepository) {
        this.demoDataService = demoDataService;
        this.courseRepository = courseRepository;
    }

    @Override
    public void run(String... args) {
        // Run asynchronously so Spring Boot / Tomcat binds its HTTP port immediately
        // and auth endpoints (/api/auth/login, /api/auth/google) never wait on demo seeding.
        CompletableFuture.runAsync(() -> {
            try {
                // Allow container healthchecks on PORT to pass before touching Neon connection pool
                Thread.sleep(5000);
                if (courseRepository.findBySlug("demo-data-engineering-postgresql").isPresent()) {
                    System.out.println("[HubDemoDataRunner] Demo catalog already present; skipping startup re-seed.");
                    return;
                }
                Map<String, Object> summary = demoDataService.seedDemoEcosystem(null, null);
                System.out.println("[HubDemoDataRunner] Faculty demo data ready: " + summary);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                System.err.println("[HubDemoDataRunner] Demo data seed skipped safely: " + e.getMessage());
            }
        });
    }
}

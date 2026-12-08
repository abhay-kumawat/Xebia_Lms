package com.abhay.lms.service.hub;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@Profile("!test")
@Order(10)
public class HubDemoDataRunner implements CommandLineRunner {

    private final HubDemoDataService demoDataService;

    public HubDemoDataRunner(HubDemoDataService demoDataService) {
        this.demoDataService = demoDataService;
    }

    @Override
    public void run(String... args) {
        try {
            Map<String, Object> summary = demoDataService.seedDemoEcosystem(null, null);
            System.out.println("[HubDemoDataRunner] Faculty demo data ready: " + summary);
        } catch (Exception e) {
            System.err.println("[HubDemoDataRunner] Demo data seed skipped safely: " + e.getMessage());
        }
    }
}

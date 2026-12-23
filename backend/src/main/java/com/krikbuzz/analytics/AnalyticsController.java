package com.krikbuzz.analytics;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AnalyticsController {

    private final AnalyticsService analytics;

    AnalyticsController(AnalyticsService analytics) {
        this.analytics = analytics;
    }

    @GetMapping("/api/matches/{id}/analytics")
    AnalyticsCalculator.Analytics analytics(@PathVariable String id,
            @RequestParam(required = false) @Min(1) @Max(2) Integer innings) {
        return analytics.forInnings(id, innings);
    }
}

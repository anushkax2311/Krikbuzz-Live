package com.krikbuzz.ball;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class BallController {

    private final BallService balls;

    BallController(BallService balls) {
        this.balls = balls;
    }

    record BallsResponse(List<BallFrame> balls) {
    }

    @GetMapping("/api/matches/{id}/balls")
    BallsResponse since(@PathVariable String id, @RequestParam(defaultValue = "0") @Min(0) long since,
            @RequestParam(required = false) @Min(1) @Max(500) Integer tail) {
        // tail=N means "just the latest N balls", so a client need not download a whole day of history.
        return new BallsResponse(tail == null ? balls.since(id, since) : balls.tail(id, tail));
    }
}

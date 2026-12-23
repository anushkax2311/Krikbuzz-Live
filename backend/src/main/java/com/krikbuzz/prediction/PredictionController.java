package com.krikbuzz.prediction;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/matches/{id}/predictions")
class PredictionController {

    private final PredictionService predictions;

    PredictionController(PredictionService predictions) {
        this.predictions = predictions;
    }

    record PredictionRequest(
            @NotNull @Min(1) @Max(2) Integer innings,
            @NotNull @Min(1) @Max(20) Integer over,
            @NotNull @Pattern(regexp = "0-5|6-10|11\\+", message = "must be 0-5, 6-10 or 11+") String bucket) {
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    PredictionView place(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
            @Valid @RequestBody PredictionRequest body) {
        return predictions.place(Long.parseLong(jwt.getSubject()), id, body.innings(), body.over(),
                Bucket.fromLabel(body.bucket()));
    }

    @GetMapping
    List<PredictionView> mine(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return predictions.mine(Long.parseLong(jwt.getSubject()), id);
    }
}

package com.krikbuzz.prediction;

public record PredictionView(long id, int cycle, int innings, int over, String bucket, String status, int points) {
}

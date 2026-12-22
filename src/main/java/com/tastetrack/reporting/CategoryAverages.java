package com.tastetrack.reporting;

public record CategoryAverages(
        double taste,
        double quality,
        double quantity,
        double hygiene,
        double overall,
        int sampleSize
) {
}

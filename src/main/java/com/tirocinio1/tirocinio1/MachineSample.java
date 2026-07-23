package com.tirocinio1.tirocinio1;

public record MachineSample(
        boolean active,
        boolean alarm1,
        boolean alarm2,
        double velocity,
        double temperature
) {
}

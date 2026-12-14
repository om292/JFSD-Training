
package com.ridehailing.time;

import java.time.LocalDateTime;
import java.util.Objects;

public class SimulatedClock {

    private LocalDateTime currentTime;

    public SimulatedClock(LocalDateTime startTime) {
        this.currentTime = Objects.requireNonNull(
                startTime,
                "Start time cannot be null"
        );
    }

    public LocalDateTime now() {
        return currentTime;
    }

    public LocalDateTime advanceMinutes(long minutes) {

        if (minutes < 0) {
            throw new IllegalArgumentException(
                    "Cannot move clock backwards"
            );
        }

        currentTime = currentTime.plusMinutes(minutes);
        return currentTime;
    }

    public LocalDateTime advanceHours(long hours) {

        if (hours < 0) {
            throw new IllegalArgumentException(
                    "Cannot move clock backwards"
            );
        }

        currentTime = currentTime.plusHours(hours);
        return currentTime;
    }

    public LocalDateTime advanceTo(LocalDateTime targetTime) {

        Objects.requireNonNull(targetTime);

        if (targetTime.isBefore(currentTime)) {
            throw new IllegalArgumentException(
                    "Cannot move clock backwards"
            );
        }

        currentTime = targetTime;
        return currentTime;
    }

    @Override
    public String toString() {
        return currentTime.toString();
    }
}

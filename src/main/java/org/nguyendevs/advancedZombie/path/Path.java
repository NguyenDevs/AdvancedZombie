package org.nguyendevs.advancedZombie.path;

import java.util.List;
import java.util.Optional;

public record Path(List<PathStep> steps) {

    public Path {
        steps = List.copyOf(steps);
    }

    public Optional<PathStep> firstStepWithActions() {
        for (PathStep step : steps) {
            if (!step.actions().isEmpty()) {
                return Optional.of(step);
            }
        }
        return Optional.empty();
    }
}

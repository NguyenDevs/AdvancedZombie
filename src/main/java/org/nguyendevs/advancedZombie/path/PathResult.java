package org.nguyendevs.advancedZombie.path;

import java.util.Optional;

public record PathResult(Optional<Path> path, int exploredNodes) {
}

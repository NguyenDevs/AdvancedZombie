package org.nguyendevs.advancedZombie.path;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;

public final class PathPlanner {

    public PathResult plan(WorldView world, Pos start, Pos goal, List<MovementRule> rules, int maxNodes) {
        if (maxNodes < 1) {
            throw new IllegalArgumentException("maxNodes must be at least 1");
        }
        PathSearchContext context = new PathSearchContext(world, goal);
        if (start.equals(goal)) {
            return new PathResult(Optional.of(new Path(List.of())), 0);
        }

        PriorityQueue<Node> open = new PriorityQueue<>(
                Comparator.comparingDouble(Node::f).thenComparingDouble(Node::g));
        Map<Pos, Double> bestCost = new HashMap<>();
        Map<Pos, PathStep> cameFrom = new HashMap<>();

        bestCost.put(start, 0.0);
        open.add(new Node(start, 0.0, heuristic(start, goal)));

        int explored = 0;
        while (!open.isEmpty() && explored < maxNodes) {
            Node current = open.poll();
            Double known = bestCost.get(current.pos());
            if (known == null || current.g() > known) {
                continue;
            }
            explored++;
            if (current.pos().equals(goal)) {
                return new PathResult(Optional.of(reconstruct(cameFrom, goal)), explored);
            }

            final Node node = current;
            for (MovementRule rule : rules) {
                rule.expand(context, node.pos(), (to, cost, actions) -> {
                    if (!Double.isFinite(cost) || cost <= 0.0 || !context.isLoaded(to)) {
                        return;
                    }
                    double nextCost = node.g() + cost;
                    Double previous = bestCost.get(to);
                    if (previous != null && nextCost >= previous) {
                        return;
                    }
                    bestCost.put(to, nextCost);
                    cameFrom.put(to, new PathStep(node.pos(), to, cost, actions));
                    open.add(new Node(to, nextCost, nextCost + heuristic(to, goal)));
                });
            }
        }

        return new PathResult(Optional.empty(), explored);
    }

    private static Path reconstruct(Map<Pos, PathStep> cameFrom, Pos goal) {
        List<PathStep> reversed = new ArrayList<>();
        Pos cursor = goal;
        while (cursor != null) {
            PathStep step = cameFrom.get(cursor);
            if (step == null) {
                break;
            }
            reversed.add(step);
            cursor = step.from();
        }
        Collections.reverse(reversed);
        return new Path(reversed);
    }

    private static double heuristic(Pos from, Pos to) {
        int horizontal = Math.abs(from.x() - to.x()) + Math.abs(from.z() - to.z());
        int vertical = Math.abs(from.y() - to.y());
        return Math.max(horizontal, vertical);
    }

    private record Node(Pos pos, double g, double f) {
    }
}

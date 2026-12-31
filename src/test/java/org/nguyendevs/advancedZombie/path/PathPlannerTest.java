package org.nguyendevs.advancedZombie.path;

import org.junit.jupiter.api.Test;
import org.nguyendevs.advancedZombie.action.Action;
import org.nguyendevs.advancedZombie.path.rule.BreakThroughRule;
import org.nguyendevs.advancedZombie.path.rule.DigDownRule;
import org.nguyendevs.advancedZombie.path.rule.FallRule;
import org.nguyendevs.advancedZombie.path.rule.JumpRule;
import org.nguyendevs.advancedZombie.path.rule.WalkRule;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PathPlannerTest {

    private static final BlockSnapshot STONE =
            new BlockSnapshot("STONE", false, true, false, 1.5, false);
    private static final BlockSnapshot DIRT =
            new BlockSnapshot("DIRT", false, true, false, 0.5, false);
    private static final BlockSnapshot LAVA =
            new BlockSnapshot("LAVA", true, false, true, 0.0, false);

    private final PathPlanner planner = new PathPlanner();

    @Test
    void clearStraightPathHasNoActions() {
        FakeWorld world = flatWorld();
        PathResult result = planner.plan(
                world, new Pos(0, 64, 0), new Pos(3, 64, 0), walkRules(), 200);

        Path path = result.path().orElseThrow();
        assertEquals(3, path.steps().size());
        assertTrue(path.steps().stream().allMatch(step -> step.actions().isEmpty()));
        assertEquals(new Pos(3, 64, 0), path.steps().getLast().to());
    }

    @Test
    void openDoorIsUsedInsteadOfBreakingWall() {
        FakeWorld world = flatWorld();
        for (int z = -6; z <= 6; z++) {
            if (z == 2) {
                continue;
            }
            world.set(new Pos(2, 64, z), STONE);
            world.set(new Pos(2, 65, z), STONE);
        }

        PathResult result = planner.plan(
                world, new Pos(0, 64, 0), new Pos(5, 64, 0), breakingRules(), 600);

        Path path = result.path().orElseThrow();
        assertTrue(path.firstStepWithActions().isEmpty(), "path through the door must not include actions");
        assertTrue(path.steps().stream().anyMatch(step -> step.to().equals(new Pos(2, 64, 2))),
                "path should go through the open doorway");
    }

    @Test
    void closedWallIsBrokenWhenNoOtherPathExists() {
        FakeWorld world = flatWorld();
        for (int z = -6; z <= 6; z++) {
            world.set(new Pos(2, 64, z), STONE);
            world.set(new Pos(2, 65, z), STONE);
        }

        PathResult result = planner.plan(
                world, new Pos(0, 64, 0), new Pos(4, 64, 0), breakingRules(), 600);

        Path path = result.path().orElseThrow();
        PathStep breakStep = path.firstStepWithActions().orElseThrow();
        assertEquals(new Pos(1, 64, 0), breakStep.from());
        assertEquals(new Pos(2, 64, 0), breakStep.to());
        assertEquals(2, breakStep.actions().size());
        List<Pos> broken = new ArrayList<>();
        for (Action action : breakStep.actions()) {
            assertTrue(action instanceof RecordingAction);
            broken.add(((RecordingAction) action).pos());
        }
        assertEquals(List.of(new Pos(2, 64, 0), new Pos(2, 65, 0)), broken);
        assertEquals(new Pos(4, 64, 0), path.steps().getLast().to());
    }

    @Test
    void closedWallIsImpassableWithoutBreakingAbility() {
        FakeWorld world = flatWorld();
        for (int z = -6; z <= 6; z++) {
            world.set(new Pos(2, 64, z), STONE);
            world.set(new Pos(2, 65, z), STONE);
        }

        PathResult result = planner.plan(
                world, new Pos(0, 64, 0), new Pos(4, 64, 0), walkRules(), 600);

        assertTrue(result.path().isEmpty());
    }

    @Test
    void jumpUpOneBlock() {
        FakeWorld world = flatWorld();
        for (int x = 1; x <= 4; x++) {
            for (int z = -1; z <= 1; z++) {
                world.set(new Pos(x, 64, z), STONE);
            }
        }

        PathResult result = planner.plan(
                world, new Pos(0, 64, 0), new Pos(3, 65, 0), walkRules(), 600);

        Path path = result.path().orElseThrow();
        assertTrue(path.firstStepWithActions().isEmpty());
        assertTrue(path.steps().stream().anyMatch(step -> step.to().y() == 65 && step.from().y() == 64));
        assertEquals(new Pos(3, 65, 0), path.steps().getLast().to());
    }

    @Test
    void digDownOneBlock() {
        FakeWorld world = new FakeWorld();
        world.set(new Pos(0, 63, 0), STONE);
        world.set(new Pos(0, 62, 0), STONE);

        PathResult result = planner.plan(
                world, new Pos(0, 64, 0), new Pos(0, 63, 0), breakingRules(), 200);

        Path path = result.path().orElseThrow();
        assertEquals(1, path.steps().size());
        PathStep step = path.steps().getFirst();
        assertEquals(new Pos(0, 63, 0), step.to());
        assertEquals(1, step.actions().size());
        RecordingAction action = (RecordingAction) step.actions().getFirst();
        assertEquals(new Pos(0, 63, 0), action.pos());
    }

    @Test
    void respectsNodeLimit() {
        FakeWorld world = flatWorld();
        int maxNodes = 5;

        PathResult result = planner.plan(
                world, new Pos(0, 64, 0), new Pos(40, 64, 40), walkRules(), maxNodes);

        assertTrue(result.path().isEmpty());
        assertTrue(result.exploredNodes() <= maxNodes);
        assertEquals(maxNodes, result.exploredNodes());
    }

    @Test
    void doesNotWalkIntoLava() {
        FakeWorld world = flatWorld();
        world.set(new Pos(1, 64, 0), LAVA);
        world.set(new Pos(1, 65, 0), LAVA);
        for (int z = -1; z <= 1; z++) {
            world.set(new Pos(1, 63, z), STONE);
        }

        PathResult result = planner.plan(
                world, new Pos(0, 64, 0), new Pos(2, 64, 0), walkRules(), 600);

        Path path = result.path().orElseThrow();
        for (PathStep step : path.steps()) {
            assertFalse(step.to().equals(new Pos(1, 64, 0)));
            assertFalse(step.to().equals(new Pos(1, 65, 0)));
        }
        assertEquals(new Pos(2, 64, 0), path.steps().getLast().to());
    }

    private static FakeWorld flatWorld() {
        FakeWorld world = new FakeWorld();
        for (int x = -6; x <= 12; x++) {
            for (int z = -6; z <= 6; z++) {
                world.set(new Pos(x, 63, z), STONE);
            }
        }
        return world;
    }

    private static List<MovementRule> walkRules() {
        return List.of(new WalkRule(), new JumpRule(), new FallRule());
    }

    private static List<MovementRule> breakingRules() {
        Predicate<BlockSnapshot> canBreak = block -> block.id().equals("STONE") || block.id().equals("DIRT");
        ToDoubleFunction<BlockSnapshot> ticks = block -> Math.max(5.0, block.hardness() * 5.0);
        BreakActionFactory factory = (pos, block, breakTicks) -> new RecordingAction(pos, breakTicks);
        return List.of(
                new WalkRule(),
                new JumpRule(),
                new FallRule(),
                new BreakThroughRule(canBreak, ticks, factory, 1.0),
                new DigDownRule(canBreak, ticks, factory, 1.0)
        );
    }

    private static final class FakeWorld implements WorldView {

        private final Map<Pos, BlockSnapshot> blocks = new HashMap<>();

        void set(Pos pos, BlockSnapshot block) {
            blocks.put(pos, block);
        }

        @Override
        public BlockSnapshot blockAt(int x, int y, int z) {
            return blocks.getOrDefault(new Pos(x, y, z), BlockSnapshot.AIR);
        }

        @Override
        public boolean isChunkLoaded(int chunkX, int chunkZ) {
            return true;
        }
    }

    private record RecordingAction(Pos pos, double ticks) implements Action {

        @Override
        public Result start() {
            return Result.RUNNING;
        }

        @Override
        public Result tick() {
            return Result.RUNNING;
        }

        @Override
        public void cancel() {
        }
    }
}

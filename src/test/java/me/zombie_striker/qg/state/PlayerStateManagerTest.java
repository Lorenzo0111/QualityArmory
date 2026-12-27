package me.zombie_striker.qg.state;

import java.util.UUID;

import static me.zombie_striker.qg.FoundationRegressionSuite.check;
import static me.zombie_striker.qg.FoundationRegressionSuite.equal;

public final class PlayerStateManagerTest {
    private static final UUID FIRST = new UUID(0, 1);
    private static final UUID SECOND = new UUID(0, 2);

    public static void run() {
        quitClearsOnlyTheLeavingPlayersIgnoreFlags();
        shutdownClearsBothIgnoreFlagsForAllPlayers();
    }

    private static void quitClearsOnlyTheLeavingPlayersIgnoreFlags() {
        PlayerStateManager state = new PlayerStateManager();
        state.getIgnoredClicks().add(FIRST);
        check(!state.getIgnoredDropReloads().contains(FIRST), "ignoring a click must not also ignore a drop reload");
        state.getIgnoredDropReloads().add(FIRST);
        state.getIgnoredClicks().add(SECOND);
        state.getIgnoredDropReloads().add(SECOND);
        state.getScoping().add(FIRST);
        state.getBloodLevel().put(FIRST, 20.0);

        state.onQuit(FIRST);
        state.onQuit(FIRST);

        check(!state.getIgnoredClicks().contains(FIRST), "rejoining starts without a stale click flag");
        check(!state.getIgnoredDropReloads().contains(FIRST), "rejoining starts without a stale drop flag");
        check(state.getIgnoredClicks().contains(SECOND), "another player's click flag is preserved");
        check(state.getIgnoredDropReloads().contains(SECOND), "another player's drop flag is preserved");
        check(state.getScoping().contains(FIRST), "rejoining must still undo scope effects");
        equal(20.0, state.getBloodLevel().get(FIRST), "bleeding state survives the relog");
    }

    private static void shutdownClearsBothIgnoreFlagsForAllPlayers() {
        PlayerStateManager state = new PlayerStateManager();
        state.getIgnoredClicks().add(FIRST);
        state.getIgnoredDropReloads().add(SECOND);

        state.shutdown();

        check(state.getIgnoredClicks().isEmpty(), "shutdown clears ignored clicks even without reload tasks");
        check(state.getIgnoredDropReloads().isEmpty(), "shutdown clears ignored drops even without reload tasks");
    }
}

package me.zombie_striker.qg;

import java.util.Arrays;

import static me.zombie_striker.qg.FoundationRegressionSuite.check;
import static me.zombie_striker.qg.FoundationRegressionSuite.equal;

final class GithubUpdaterTest {
    static void run() {
        equal("[3, 12, 0]", Arrays.toString(GithubUpdater.parseVersion("v3.12.0")), "release tag");
        equal("[3, 12, 0]", Arrays.toString(GithubUpdater.parseVersion("3.12.0-SNAPSHOT")), "plugin version");
        equal("[3]", Arrays.toString(GithubUpdater.parseVersion("3")), "major-only version");
        rejects("latest");
        rejects("v3.2147483648");

        ordered("2.2.9", "2.2.10");
        ordered("2.9.20", "2.10.0");
        ordered("2.99.99", "3");
        ordered("3.0", "3.0.0.1");
        equal(0, compare("3", "v3.0.0"), "trailing zero components");
        equal(0, compare("v3.0.4", "3.0.4"), "tag and installed release equivalence");
    }

    private static void rejects(String value) {
        try {
            GithubUpdater.parseVersion(value);
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("Expected version to be rejected: " + value);
    }

    private static void ordered(String older, String newer) {
        check(compare(older, newer) < 0, older + " should precede " + newer);
        check(compare(newer, older) > 0, newer + " should follow " + older);
    }

    private static int compare(String first, String second) {
        return GithubUpdater.compare(GithubUpdater.parseVersion(first), GithubUpdater.parseVersion(second));
    }
}

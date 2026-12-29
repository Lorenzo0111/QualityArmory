package me.zombie_striker.qg.utils;

import static me.zombie_striker.qg.FoundationRegressionSuite.check;
import static me.zombie_striker.qg.FoundationRegressionSuite.equal;

public final class LocalUtilsTest {
    public static void run() {
        check(LocalUtils.isHexColorSupported(), "the project's Spigot dependency should provide hex colors");
        equal("", LocalUtils.colorize(""), "empty messages are preserved");
        equal("price $5 #tag", LocalUtils.colorize("price $5 #tag"), "unformatted text is preserved");
        equal("&#12345 / &#12ZZ00", LocalUtils.colorize("&#12345 / &#12ZZ00"),
                "incomplete and malformed hex tokens are preserved");
        String first = "\u00a7x\u00a7a\u00a71\u00a7b\u00a72\u00a7c\u00a73";
        String second = "\u00a7x\u00a70\u00a70\u00a71\u00a71\u00a72\u00a72";
        equal(first + "one " + second + first + "$5 \\tail\u00a7r",
                LocalUtils.colorize("&#a1b2c3one &#001122&#a1b2c3$5 \\tail&r"),
                "multiple and adjacent hex tokens coexist with legacy formatting and literal text");
    }
}

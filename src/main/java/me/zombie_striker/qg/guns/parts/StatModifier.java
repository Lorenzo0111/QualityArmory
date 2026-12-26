package me.zombie_striker.qg.guns.parts;

import me.zombie_striker.qg.guns.Gun;
import org.bukkit.ChatColor;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * A change to a {@link Stat}. In the item files it is written as people would say it:
 * {@code "+10"}, {@code "-20%"}, {@code "x1.5"} or {@code "=4"}.
 */
public final class StatModifier {

    /** In the order they are applied when several parts change the same stat. */
    public enum Operation {
        SET, ADD, MULTIPLY
    }

    private final Stat stat;
    private final Operation operation;
    private final double amount;

    public StatModifier(Stat stat, Operation operation, double amount) {
        this.stat = stat;
        this.operation = operation;
        this.amount = amount;
    }

    /**
     * @throws IllegalArgumentException if the text is not a valid modifier.
     */
    public static StatModifier parse(Stat stat, String text) {
        String value = text.trim();
        if (value.isEmpty())
            throw new IllegalArgumentException("empty modifier");
        try {
            if (value.endsWith("%"))
                return new StatModifier(stat, Operation.MULTIPLY, 1 + number(value.substring(0, value.length() - 1)) / 100);
            switch (value.charAt(0)) {
                case '=':
                    return new StatModifier(stat, Operation.SET, number(value.substring(1)));
                case 'x':
                case '*':
                    return new StatModifier(stat, Operation.MULTIPLY, number(value.substring(1)));
                default:
                    return new StatModifier(stat, Operation.ADD, number(value));
            }
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("\"" + text + "\" is not like +10, -20%, x1.5 or =4");
        }
    }

    private static double number(String text) {
        double value = Double.parseDouble(text.trim());
        if (Double.isNaN(value) || Double.isInfinite(value))
            throw new NumberFormatException();
        return value;
    }

    /**
     * Reads the {@code modifiers} section of an item file. Invalid entries are reported and skipped.
     */
    public static List<StatModifier> parseAll(Map<String, Object> values, Consumer<String> onError) {
        List<StatModifier> modifiers = new ArrayList<>();
        for (Map.Entry<String, Object> entry : values.entrySet()) {
            Stat stat = Stat.byKey(entry.getKey());
            if (stat == null) {
                onError.accept("unknown stat \"" + entry.getKey() + "\"");
                continue;
            }
            try {
                modifiers.add(parse(stat, String.valueOf(entry.getValue())));
            } catch (IllegalArgumentException e) {
                onError.accept(entry.getKey() + ": " + e.getMessage());
            }
        }
        return modifiers;
    }

    /**
     * Applies modifiers from any number of parts. The order of the parts doesn't change the result.
     */
    public static void applyAll(Gun gun, Collection<StatModifier> modifiers) {
        for (Operation operation : Operation.values())
            for (StatModifier modifier : modifiers)
                if (modifier.operation == operation)
                    modifier.apply(gun);
    }

    private void apply(Gun gun) {
        switch (operation) {
            case SET:
                stat.set(gun, amount);
                break;
            case ADD:
                stat.set(gun, stat.get(gun) + amount);
                break;
            case MULTIPLY:
                stat.set(gun, stat.get(gun) * amount);
                break;
        }
    }

    public Stat getStat() {
        return stat;
    }

    public Operation getOperation() {
        return operation;
    }

    public double getAmount() {
        return amount;
    }

    /**
     * @return A lore line, green when the change is good for the shooter and red when it isn't.
     */
    public String describe() {
        if (operation == Operation.SET)
            return ChatColor.GRAY + stat.getDisplayName() + ": " + ChatColor.WHITE + format(amount);
        double change = operation == Operation.MULTIPLY ? (amount - 1) * 100 : amount;
        boolean good = change > 0 == stat.isHigherBetter();
        return (good ? ChatColor.GREEN : ChatColor.RED) + (change > 0 ? "+" : "") + format(change)
                + (operation == Operation.MULTIPLY ? "% " : " ") + ChatColor.GRAY + stat.getDisplayName();
    }

    /**
     * @return The number with at most two decimals, the same in every server language.
     */
    public static String format(double value) {
        return new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT)).format(value);
    }
}

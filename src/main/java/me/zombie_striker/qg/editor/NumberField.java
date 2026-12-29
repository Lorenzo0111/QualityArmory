package me.zombie_striker.qg.editor;

import com.cryptomorin.xseries.XMaterial;
import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.config.MessagesConfig;
import me.zombie_striker.qg.guns.parts.StatModifier;
import org.bukkit.event.inventory.ClickType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/**
 * A number changed in steps, ten times bigger while sneaking.
 */
final class NumberField extends EditorField {
    private final double step;
    private final double min;
    private final double max;
    private final boolean whole;

    /**
     * @param step a whole number for settings that can't have decimals.
     */
    NumberField(String path, XMaterial icon, double step, double min, double max, Function<CustomBaseObject, Object> fallback) {
        super(path, icon, fallback);
        this.step = step;
        this.min = min;
        this.max = max;
        this.whole = step % 1 == 0;
    }

    @Override
    protected void click(ItemDraft draft, ClickType click, Runnable input) {
        if (click == ClickType.DROP) {
            input.run();
            return;
        }
        double change = step * (click.isShiftClick() ? 10 : 1) * (click.isRightClick() ? -1 : 1);
        Object current = get(draft);
        draft.set(getPath(), limit((current instanceof Number ? ((Number) current).doubleValue() : 0) + change));
    }

    @Override
    protected Object parse(String text) {
        try {
            double number = Double.parseDouble(text.trim().replace(',', '.'));
            return Double.isNaN(number) || Double.isInfinite(number) ? null : limit(number);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Object limit(double value) {
        double limited = Math.max(min, Math.min(max, value));
        if (whole) return (int) Math.round(limited);
        // Without this, steps of 0.1 end up as 0.30000000000000004
        return BigDecimal.valueOf(limited).setScale(4, RoundingMode.HALF_UP).doubleValue();
    }

    @Override
    protected String format(Object value) {
        return value instanceof Number ? StatModifier.format(((Number) value).doubleValue()) : super.format(value);
    }

    @Override
    protected List<String> getHints() {
        return Collections.singletonList(MessagesConfig.format(QAMain.getMessages().editor.hintNumber,
                "step", StatModifier.format(step), "big", StatModifier.format(step * 10)));
    }
}

package me.zombie_striker.qg.editor;

import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.utils.FoliaRunnable;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Uses the next chat message of a player as a value instead of sending it.
 */
public final class ChatInput implements Listener {
    private static final String CANCEL = "cancel";
    private static final Map<UUID, Consumer<String>> WAITING = new ConcurrentHashMap<>();

    /**
     * @param onText called with the text, or null if the player changed their mind.
     */
    static void ask(Player player, String question, Consumer<String> onText) {
        WAITING.put(player.getUniqueId(), onText);
        ItemEditor.send(player, question);
        player.sendMessage(ItemEditor.messages().chatCancel);
    }

    static void cancel(Player player) {
        WAITING.remove(player.getUniqueId());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent e) {
        Consumer<String> onText = WAITING.remove(e.getPlayer().getUniqueId());
        if (onText == null) return;
        e.setCancelled(true);
        String text = e.getMessage().replace(ChatColor.COLOR_CHAR, '&').trim();
        FoliaRunnable.runEntityTask(QAMain.getInstance(), e.getPlayer(), () -> onText.accept(text.equalsIgnoreCase(CANCEL) ? null : text));
    }
}

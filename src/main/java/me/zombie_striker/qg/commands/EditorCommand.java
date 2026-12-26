package me.zombie_striker.qg.commands;

import me.zombie_striker.qg.editor.ItemEditor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

final class EditorCommand extends SubCommand {

    EditorCommand() {
        super("editor");
    }

    @Override
    public boolean isSuggested(CommandSender sender) {
        return sender.hasPermission(ItemEditor.PERMISSION);
    }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        if (hasPermission(sender, ItemEditor.PERMISSION))
            ItemEditor.open((Player) sender);
        return true;
    }
}

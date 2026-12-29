package me.zombie_striker.qg.commands;

import me.zombie_striker.qg.QAMain;

/**
 * Builds the {@code /qualityarmory} command.
 */
public final class Commands {

    private Commands() {
    }

    public static CommandRegistry create(QAMain plugin) {
        return new CommandRegistry()
                .register(new VersionCommand(plugin))
                .register(new DebugCommand())
                .register(new DumpItemCommand())
                .register(new CreateNewAmmoCommand(plugin))
                .register(new SendResourcepackCommand())
                .register(new GetResourcepackCommand())
                .register(new ListItemIdsCommand())
                .register(new ReloadCommand(plugin))
                .register(new DropCommand())
                .register(new GiveCommand())
                .registerPlayer(new OverrideCommand())
                .registerPlayer(new CraftCommand())
                .registerPlayer(new ShopCommand())
                .registerPlayer(new GunsmithCommand())
                .registerPlayer(new EditorCommand())
                .suggestInOrder("give", "drop", "getResourcepack", "sendResourcepack", "version", "dumpItem", "shop", "craft", "gunsmith", "editor", "reload");
    }
}

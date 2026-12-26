package me.zombie_striker.qg.commands;

import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.gui.menus.GunsmithMenu;
import me.zombie_striker.qg.handlers.IronsightsHandler;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

final class GunsmithCommand extends SubCommand {

    GunsmithCommand() {
        super("gunsmith");
    }

    @Override
    public boolean isSuggested(CommandSender sender) {
        return QAMain.getConfiguration().attachments.enabled;
    }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        if (!QAMain.getConfiguration().attachments.enabled) return false;
        Player player = (Player) sender;
        // While aiming, the gun is in the other hand
        IronsightsHandler.unAim(player);
        if (!QualityArmory.isGun(player.getItemInHand())) {
            sendPrefixed(sender, QAMain.getMessages().commands.holdGunRequired);
            return true;
        }
        GunsmithMenu.open(player, player.getInventory().getHeldItemSlot());
        return true;
    }
}

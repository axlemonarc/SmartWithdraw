package com.smartwithdraw.listener;

import com.smartwithdraw.SmartWithdraw;
import com.smartwithdraw.security.NoteKeys;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.meta.ItemMeta;
import com.smartwithdraw.security.NoteInfo;
import com.smartwithdraw.security.NoteValidator;
import com.smartwithdraw.util.Lang;
import com.smartwithdraw.util.SoundUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class NoteExpiryListener implements Listener {

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        stripTimestamps(event.getPlayer());
        scanAndDestroy(event.getPlayer());
    }

    // Lets notes made before this patch stack with new ones.
    private void stripTimestamps(Player player) {
        NamespacedKey created = new NamespacedKey(
                SmartWithdraw.getInstance(), NoteKeys.NOTE_CREATED);

        for (ItemStack item : player.getInventory().getContents()) {
            Optional<NoteInfo> info = NoteValidator.getInfo(item);
            if (info.isEmpty() || info.get().currency().expiryDays() > 0) continue;

            ItemMeta meta = item.getItemMeta();
            meta.getPersistentDataContainer().remove(created);
            item.setItemMeta(meta);
        }
    }

    public static void scanAndDestroy(Player player) {

        List<ItemStack> toRemove = new ArrayList<>();

        for (ItemStack item : player.getInventory().getContents()) {

            Optional<NoteInfo> info = NoteValidator.getInfo(item);
            if (info.isEmpty()) continue;
            if (!NoteValidator.isExpired(info.get())) continue;

            toRemove.add(item);
        }

        if (toRemove.isEmpty()) return;

        for (ItemStack item : toRemove) {

            Optional<NoteInfo> info = NoteValidator.getInfo(item);
            player.getInventory().remove(item);

            if (info.isEmpty()) continue;

            NoteInfo note = info.get();
            SoundUtil.play(player, "expire");

            Lang.send(player, "note-expired", Map.of(
                    "amount",   note.currency().format(note.value()),
                    "currency", note.currency().name(),
                    "type",     SmartWithdraw.getInstance().getConfig()
                                    .getString("notes.type-label", "Satchel")
            ));
        }

        player.updateInventory();
    }
}

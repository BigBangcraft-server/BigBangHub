package com.bigbangcraft.icon;

import com.destroystokyo.paper.profile.ProfileProperty;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

public final class BigMonCraftIcon extends JavaPlugin implements Listener {
    private static final String HOLDER = "com.bigbangcraft.hub.paper.CompassMenuController$MenuHolder";
    private static final NamespacedKey ACTION = NamespacedKey.fromString("bigbanghub:menu-action");
    // Community head #14987, https://mcheads.ru/en/decoration/ctlf
    private static final String SKIN = "https://textures.minecraft.net/texture/"
            + "5fe47640843744cd5796979d1196fb938317ec42b09fccb2c545ee4c925ac2bd";
    private ResolvableProfile profile;

    @Override
    public void onEnable() {
        String json = "{\"textures\":{\"SKIN\":{\"url\":\"" + SKIN + "\"}}}";
        String value = Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
        profile = ResolvableProfile.resolvableProfile()
                .uuid(UUID.nameUUIDFromBytes(SKIN.getBytes(StandardCharsets.UTF_8)))
                .name("BigMonCraft")
                .addProperty(new ProfileProperty("textures", value)).build();
        getServer().getPluginManager().registerEvents(this, this);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        decorate(event.getInventory());
    }

    void decorate(Inventory inventory) {
        var holder = inventory.getHolder(false);
        if (holder == null || !HOLDER.equals(holder.getClass().getName())) return;
        // Work only on the copy already filtered by BigBangHub's permission check.
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            var item = inventory.getItem(slot);
            if (item == null || item.getType() != Material.REDSTONE_LAMP) continue;
            if (!Integer.toString(slot).equals(item.getPersistentDataContainer().get(ACTION, PersistentDataType.STRING))) continue;
            var name = item.getData(DataComponentTypes.CUSTOM_NAME);
            if (name == null || !PlainTextComponentSerializer.plainText().serialize(name).startsWith("BigMonCraft •")) continue;
            var head = item.withType(Material.PLAYER_HEAD);
            head.setData(DataComponentTypes.PROFILE, profile);
            inventory.setItem(slot, head);
            return;
        }
    }
}

package com.kisieldrop.inventories;

import com.kisieldrop.Main;
import com.kisieldrop.managers.DropManager;
import com.kisieldrop.managers.UserManager;
import com.kisieldrop.objects.Drop;
import com.kisieldrop.objects.User;
import com.kisieldrop.utils.HexUtil;
import dev.triumphteam.gui.builder.item.ItemBuilder;
import dev.triumphteam.gui.guis.BaseGui;
import dev.triumphteam.gui.guis.Gui;
import dev.triumphteam.gui.guis.GuiItem;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class DropInventory {

    private final DropManager dropManager;
    private final UserManager userManager;

    public DropInventory(DropManager dropManager, UserManager userManager) {
        this.dropManager = dropManager;
        this.userManager = userManager;
    }

    public void showInventory(Player player) {
        User user = userManager.getUser(player);
        if (user == null) {
            player.sendMessage(HexUtil.color("&cTwoje dane nie są jeszcze załadowane. Spróbuj ponownie za chwilę."));
            return;
        }

        String title = "&8Drop z kamienia.";
        BaseGui gui = Gui.gui()
                .title(Component.text(HexUtil.color(title)))
                .rows(6)
                .create();

        configureGuiAppearance(gui);
        addControlItems(gui, user, player);
        addDropItems(gui, user);

        gui.setDefaultClickAction(event -> event.setCancelled(true));
        gui.open(player);
    }

    private void configureGuiAppearance(BaseGui gui) {
        Integer[] yellowGlass = {1, 7, 9, 17, 36, 44, 46, 52};
        Integer[] whiteGlass = {2, 3, 4, 5, 6, 18, 26, 27, 35, 47, 48, 49, 50, 51};
        Integer[] orangeGlass = {0, 8, 45, 53};

        Arrays.stream(yellowGlass).forEach(slot -> gui.setItem(slot, ItemBuilder.from(Material.YELLOW_STAINED_GLASS_PANE).setName(" ").asGuiItem()));
        Arrays.stream(whiteGlass).forEach(slot -> gui.setItem(slot, ItemBuilder.from(Material.WHITE_STAINED_GLASS_PANE).setName(" ").asGuiItem()));
        Arrays.stream(orangeGlass).forEach(slot -> gui.setItem(slot, ItemBuilder.from(Material.ORANGE_STAINED_GLASS_PANE).setName(" ").asGuiItem()));
    }

    private void addControlItems(BaseGui gui, User user, Player player) {
        gui.setItem(37, createEnableAllItem(user, gui));
        gui.setItem(38, createDisableAllItem(user, gui));
        gui.setItem(40, createInfoItem(user));
        gui.setItem(43, createCobblestoneItem(user, gui));
    }

    private GuiItem createEnableAllItem(User user, BaseGui gui) {
        return ItemBuilder.from(Material.LIME_DYE).setName(HexUtil.color("&aWłącz cały drop")).asGuiItem(event -> {
            user.getDisableDrops().clear();
            refreshGui(gui, user);
        });
    }

    private GuiItem createDisableAllItem(User user, BaseGui gui) {
        return ItemBuilder.from(Material.RED_DYE).setName(HexUtil.color("&cWyłącz cały drop")).asGuiItem(event -> {
            List<String> allDrops = dropManager.getDrop().stream()
                    .map(d -> d.getMaterial().toString())
                    .collect(Collectors.toList());
            user.setDisableDrops(allDrops);
            refreshGui(gui, user);
        });
    }

    private GuiItem createInfoItem(User user) {
        return ItemBuilder.from(Material.BOOK)
                .setName(HexUtil.color("&eInformacje"))
                .setLore(
                        "",
                        HexUtil.color("&f» &7TurboDrop dla Gracza&8: " + (user.getTurboDrop() > System.currentTimeMillis() ? "&a✔" : "&c✖")),
                        HexUtil.color("&f» &7TurboDrop dla Serwera&8: " + (Main.getInstance().getConfig().getLong("turbodrop") > System.currentTimeMillis() ? "&a✔" : "&c✖")),
                        ""
                ).asGuiItem();
    }

    private GuiItem createCobblestoneItem(User user, BaseGui gui) {
        return ItemBuilder.from(Material.COBBLESTONE)
                .setName(HexUtil.color("&7Drop bruku"))
                .setLore("", HexUtil.color("&f» &7Aktywny&8: &6" + (user.isCancelled() ? "&a✔" : "&c✖")), "")
                .asGuiItem(event -> {
                    user.setCancelled(!user.isCancelled());
                    gui.updateItem(43, createCobblestoneItem(user, gui));
                });
    }

    private void addDropItems(BaseGui gui, User user) {
        for (Drop drop : dropManager.getDrop()) {
            gui.addItem(createDropItem(drop, user, gui));
        }
    }

    private GuiItem createDropItem(Drop drop, User user, BaseGui gui) {
        boolean isDisabled = user.getDisableDrops().contains(drop.getMaterial().toString());
        return ItemBuilder.from(drop.getMaterial())
                .setName(HexUtil.color(drop.getCustomName()))
                .setLore(
                        "",
                        HexUtil.color("&f» &7Szansa&8: &6" + drop.getChance()),
                        HexUtil.color("&f» &7EXP&8: &6" + drop.getExperience()),
                        HexUtil.color("&f» &7Poniżej Y&8: &6" + drop.getBlockY()),
                        HexUtil.color("&f» &7Ilość&8: &6" + drop.getMinAmount() + "-" + drop.getMaxAmount()),
                        HexUtil.color("&f» &7Fortuna&8: &6" + (drop.isFortune() ? "&a✔" : "&c✖")),
                        HexUtil.color("&f» &7Aktywny&8: &6" + (isDisabled ? "&c✖" : "&a✔")),
                        ""
                )
                .asGuiItem(event -> {
                    String materialName = Objects.requireNonNull(event.getCurrentItem()).getType().toString();
                    if (user.getDisableDrops().contains(materialName)) {
                        user.removeCancel(materialName);
                    } else {
                        user.addCancel(materialName);
                    }
                    // Find the slot of the clicked item and update it
                    int slot = event.getSlot();
                    gui.updateItem(slot, createDropItem(drop, user, gui));
                });
    }

    private void refreshGui(BaseGui gui, User user) {
        // This is a simplified refresh. It re-adds all drop items.
        // A more complex implementation could update only the changed items.
        gui.getGuiItems().keySet().removeIf(slot -> slot < 36); // Remove old drop items
        addDropItems(gui, user);
        gui.update();
    }
}
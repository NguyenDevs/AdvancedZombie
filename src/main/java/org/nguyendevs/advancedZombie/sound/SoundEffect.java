package org.nguyendevs.advancedZombie.sound;

import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public enum SoundEffect {

    GUI_OPEN(Sound.BLOCK_CHEST_OPEN, 0.7f, 1.2f),
    GUI_CLOSE(Sound.BLOCK_CHEST_CLOSE, 0.7f, 1.2f),
    GUI_NAVIGATE(Sound.UI_BUTTON_CLICK, 0.6f, 1.4f),
    GUI_PAGE(Sound.ITEM_BOOK_PAGE_TURN, 0.6f, 1.2f),
    GUI_TOGGLE_ON(Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.5f),
    GUI_TOGGLE_OFF(Sound.UI_BUTTON_CLICK, 0.6f, 0.9f),
    GUI_EDIT_OPEN(Sound.BLOCK_NOTE_BLOCK_PLING, 0.6f, 1.4f),
    GUI_EDIT_SUCCESS(Sound.ENTITY_VILLAGER_YES, 0.7f, 1.2f),
    GUI_EDIT_ERROR(Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f),
    GUI_EDIT_CANCEL(Sound.UI_BUTTON_CLICK, 0.6f, 0.7f),
    GUI_SAVE(Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.4f),
    COMMAND_SUCCESS(Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6f, 1.2f),
    COMMAND_RELOAD(Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.2f),
    COMMAND_SYNTAX_ERROR(Sound.ENTITY_VILLAGER_NO, 0.7f, 0.9f),
    COMMAND_ERROR(Sound.ENTITY_ITEM_BREAK, 0.6f, 0.8f),
    PERMISSION_DENIED(Sound.ENTITY_VILLAGER_NO, 0.9f, 0.6f),
    UNDEAD_RAGE(Sound.ENTITY_ZOMBIE_VILLAGER_AMBIENT, 0.55f, 0.7f),
    FORCE_OF_THE_UNDEAD(Sound.BLOCK_ENCHANTMENT_TABLE_USE, 0.45f, 1.2f),
    MOB_CRITICAL_STRIKE(Sound.ENTITY_PLAYER_ATTACK_CRIT, 0.7f, 1.0f),
    ARMOR_PIERCING(Sound.ENTITY_ITEM_BREAK, 0.55f, 0.8f),
    TANKY_MONSTERS(Sound.ITEM_SHIELD_BLOCK, 0.55f, 0.8f),
    SILVERFISH_SUMMON(Sound.ENTITY_SILVERFISH_AMBIENT, 0.6f, 0.8f),
    SILVERFISH_DEBUFF(Sound.ENTITY_SILVERFISH_HURT, 0.55f, 1.2f),
    SILVERFISH_PARASITE(Sound.ENTITY_SILVERFISH_DEATH, 0.55f, 0.9f);

    private final Sound sound;
    private final float volume;
    private final float pitch;

    SoundEffect(Sound sound, float volume, float pitch) {
        this.sound = sound;
        this.volume = volume;
        this.pitch = pitch;
    }

    public Sound sound() {
        return sound;
    }

    public float volume() {
        return volume;
    }

    public float pitch() {
        return pitch;
    }

    public void play(CommandSender sender) {
        if (sender instanceof Player player) {
            play(player);
        }
    }

    public void play(Player player) {
        player.playSound(player.getLocation(), sound, volume, pitch);
    }

    public void play(Location location) {
        if (location.getWorld() != null) {
            location.getWorld().playSound(location, sound, volume, pitch);
        }
    }
}

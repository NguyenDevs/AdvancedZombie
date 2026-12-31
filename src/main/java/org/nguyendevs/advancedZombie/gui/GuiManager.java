package org.nguyendevs.advancedZombie.gui;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;
import org.nguyendevs.advancedZombie.AdvancedZombie;
import org.nguyendevs.advancedZombie.config.ConfigException;
import org.nguyendevs.advancedZombie.config.ConfigLoader;
import org.nguyendevs.advancedZombie.gui.draft.DraftFile;
import org.nguyendevs.advancedZombie.gui.input.ParseError;
import org.nguyendevs.advancedZombie.gui.schema.BuiltinSchemas;
import org.nguyendevs.advancedZombie.gui.schema.FeatureSchema;
import org.nguyendevs.advancedZombie.gui.schema.OptionSchema;
import org.nguyendevs.advancedZombie.gui.schema.OptionType;
import org.nguyendevs.advancedZombie.sound.SoundEffect;
import org.nguyendevs.advancedZombie.zombie.ZombieProfile;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public final class GuiManager implements Listener {

    private static final int SIZE = 54;
    private static final int CONTENT_SIZE = 45;
    private static final int SLOT_PREV = 45;
    private static final int SLOT_BACK = 47;
    private static final int SLOT_PAGE = 49;
    private static final int SLOT_CLOSE = 51;
    private static final int SLOT_NEXT = 53;

    private final AdvancedZombie plugin;
    private final FeatureSchema globalSchema = BuiltinSchemas.globalConfig();
    private final FeatureSchema profileSchema = BuiltinSchemas.profile();
    private final Map<UUID, GuiSession> sessions = new HashMap<>();
    private final Set<UUID> awaitingInput = ConcurrentHashMap.newKeySet();
    private BukkitTask tickerTask;

    public GuiManager(AdvancedZombie plugin) {
        this.plugin = plugin;
    }

    public void start() {
        if (tickerTask != null) {
            tickerTask.cancel();
        }
        tickerTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
    }

    public void openMain(Player player) {
        GuiSession session = sessions.computeIfAbsent(player.getUniqueId(),
                id -> new GuiSession(id, "player:" + id));
        openMenu(session, new MenuState(MenuKind.MAIN, 0, null), SoundEffect.GUI_OPEN);
    }

    public void closeAll() {
        if (tickerTask != null) {
            tickerTask.cancel();
            tickerTask = null;
        }
        List<GuiSession> snapshot = new ArrayList<>(sessions.values());
        for (GuiSession session : snapshot) {
            Player player = Bukkit.getPlayer(session.playerId);
            if (player != null && player.isOnline()) {
                session.internalTransition = true;
                try {
                    player.closeInventory();
                } finally {
                    session.internalTransition = false;
                }
            }
            cleanup(session);
        }
        sessions.clear();
        awaitingInput.clear();
    }

    private void tick() {
        if (sessions.isEmpty()) {
            return;
        }
        int now = Bukkit.getCurrentTick();
        for (GuiSession session : new ArrayList<>(sessions.values())) {
            PendingInput pending = session.pendingInput;
            if (pending == null || now < pending.deadlineTick) {
                continue;
            }
            session.pendingInput = null;
            awaitingInput.remove(session.playerId);
            Player player = Bukkit.getPlayer(session.playerId);
            if (player == null || !player.isOnline()) {
                cleanup(session);
                continue;
            }
            player.sendMessage(plugin.messageService().get("gui.editor.timeout"));
            SoundEffect.GUI_EDIT_CANCEL.play(player);
            openMenu(session, pending.returnState, null);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onInventoryClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof GuiHolder holder)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!holder.owner().equals(player.getUniqueId())) {
            return;
        }
        GuiSession session = sessions.get(player.getUniqueId());
        if (session == null || session.currentMenu == null) {
            return;
        }
        ActiveMenu menu = session.currentMenu;
        if (menu.inventory != top) {
            return;
        }
        if (event.getClickedInventory() == null || !event.getClickedInventory().equals(top)) {
            return;
        }
        if (!player.hasPermission("advancedzombie.gui.view")) {
            player.sendMessage(plugin.messageService().get("general.no-permission"));
            SoundEffect.PERMISSION_DENIED.play(player);
            return;
        }
        Consumer<Player> action = menu.actions.get(event.getRawSlot());
        if (action != null) {
            action.accept(player);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof GuiHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        if (hasOpenGui(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (hasOpenGui(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    private boolean hasOpenGui(Player player) {
        if (!sessions.containsKey(player.getUniqueId())) {
            return false;
        }
        return player.getOpenInventory().getTopInventory().getHolder() instanceof GuiHolder;
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof GuiHolder holder)) {
            return;
        }
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }
        GuiSession session = sessions.get(player.getUniqueId());
        if (session == null || !holder.owner().equals(player.getUniqueId())) {
            return;
        }
        if (session.internalTransition || session.pendingInput != null) {
            return;
        }
        handleRealClose(player, session);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        GuiSession session = sessions.get(event.getPlayer().getUniqueId());
        if (session != null) {
            cleanup(session);
        }
    }

    @EventHandler
    public void onAsyncChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        if (!awaitingInput.contains(player.getUniqueId())) {
            return;
        }
        event.setCancelled(true);
        String text = PlainTextComponentSerializer.plainText().serialize(event.message());
        Bukkit.getScheduler().runTask(plugin, () -> handleChatInput(player, text));
    }

    private void handleRealClose(Player player, GuiSession session) {
        List<DraftFile> dirty = new ArrayList<>();
        for (DraftFile draft : session.drafts.values()) {
            if (draft.isDirty()) {
                dirty.add(draft);
            }
        }
        if (dirty.isEmpty()) {
            SoundEffect.GUI_CLOSE.play(player);
            cleanup(session);
            return;
        }
        try {
            validateDrafts(dirty);
        } catch (ConfigException exception) {
            player.sendMessage(plugin.messageService().get(
                    "gui.editor.validate-failed", "error", exception.getMessage()));
            SoundEffect.GUI_EDIT_ERROR.play(player);
            reopenLater(session, player);
            return;
        }
        try {
            for (DraftFile draft : dirty) {
                plugin.configManager().saveUserFile(draft.path(), draft.yaml());
            }
        } catch (ConfigException exception) {
            player.sendMessage(plugin.messageService().get(
                    "gui.editor.save-failed", "error", exception.getMessage()));
            SoundEffect.GUI_EDIT_ERROR.play(player);
            reopenLater(session, player);
            return;
        }
        for (DraftFile draft : dirty) {
            draft.markClean();
        }
        boolean reloaded = true;
        try {
            plugin.reloadPluginConfig();
        } catch (ConfigException exception) {
            reloaded = false;
            plugin.getLogger().warning("Reload after GUI save failed: " + exception.getMessage());
            player.sendMessage(plugin.messageService().get(
                    "gui.editor.save-failed", "error", exception.getMessage()));
            SoundEffect.GUI_EDIT_ERROR.play(player);
        }
        SoundEffect.GUI_CLOSE.play(player);
        if (reloaded) {
            SoundEffect.GUI_SAVE.play(player);
        }
        cleanup(session);
    }

    private void reopenLater(GuiSession session, Player player) {
        MenuState state = session.currentMenu == null
                ? new MenuState(MenuKind.MAIN, 0, null)
                : session.currentMenu.state;
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline() && sessions.get(player.getUniqueId()) == session) {
                openMenu(session, state, null);
            }
        });
    }

    private void validateDrafts(List<DraftFile> drafts) {
        for (DraftFile draft : drafts) {
            try {
                String path = draft.path();
                if (path.equals("config.yml")) {
                    ConfigLoader.loadGlobal(draft.yaml());
                } else if (path.equals("profiles.yml")) {
                    ConfigLoader.loadProfiles(draft.yaml());
                } else if (path.startsWith("features/") && path.endsWith(".yml")) {
                    String id = path.substring("features/".length(), path.length() - ".yml".length());
                    ConfigLoader.validateFeature(id, draft.yaml());
                }
            } catch (ConfigException exception) {
                throw new ConfigException(draft.path() + ": " + exception.getMessage());
            }
        }
    }

    private void handleChatInput(Player player, String text) {
        GuiSession session = sessions.get(player.getUniqueId());
        if (session == null || session.pendingInput == null) {
            return;
        }
        PendingInput pending = session.pendingInput;
        session.pendingInput = null;
        awaitingInput.remove(player.getUniqueId());
        if (text.equalsIgnoreCase("cancel")) {
            player.sendMessage(plugin.messageService().get("gui.editor.cancelled"));
            SoundEffect.GUI_EDIT_CANCEL.play(player);
            openMenu(session, pending.returnState, null);
            return;
        }
        OptionSchema.EditOutcome outcome = pending.option.parseInput(text);
        if (!outcome.ok()) {
            sendInputError(player, pending, text, outcome);
            pending.deadlineTick = (long) Bukkit.getCurrentTick()
                    + plugin.config().global().guiInputTimeoutSeconds() * 20L;
            session.pendingInput = pending;
            awaitingInput.add(player.getUniqueId());
            return;
        }
        applyValue(pending.draft, pending.path, pending.option, outcome.storedValue());
        SoundEffect.GUI_EDIT_SUCCESS.play(player);
        openMenu(session, pending.returnState, null);
    }

    @SuppressWarnings("unchecked")
    private void applyValue(DraftFile draft, String path, OptionSchema option, Object stored) {
        switch (option.type()) {
            case STRING_LIST -> draft.setStringList(path, (List<String>) stored);
            case STRING_MAP -> draft.setStringMap(path, (Map<String, Object>) stored);
            default -> draft.setValue(path, stored);
        }
    }

    private void sendInputError(Player player, PendingInput pending, String raw, OptionSchema.EditOutcome outcome) {
        if (outcome.parseError() == ParseError.RANGE) {
            player.sendMessage(plugin.messageService().get(
                    "gui.editor.out-of-range",
                    "value", raw,
                    "min", formatNumber(pending.option.min()),
                    "max", formatNumber(pending.option.max())
            ));
        } else {
            String validationKey;
            if (outcome.parseError() != ParseError.NONE) {
                validationKey = switch (outcome.parseError()) {
                    case INTEGER -> "validation.integer";
                    case NUMBER -> "validation.number";
                    case LIST_ITEM -> "validation.list-item";
                    case MAP_FORMAT -> "validation.map-format";
                    case MAP_DUPLICATE -> "validation.map-duplicate";
                    default -> "validation.number";
                };
            } else {
                validationKey = outcome.validationKey();
            }
            player.sendMessage(plugin.messageService().get(
                    "gui.editor.invalid",
                    "value", raw,
                    "error", plugin.messageService().raw(validationKey)
            ));
        }
        SoundEffect.GUI_EDIT_ERROR.play(player);
    }

    private boolean canEdit(Player player, GuiSession session, DraftFile draft) {
        if (!player.hasPermission("advancedzombie.gui.edit")) {
            player.sendMessage(plugin.messageService().get("gui.editor.edit-no-permission"));
            SoundEffect.PERMISSION_DENIED.play(player);
            return false;
        }
        if (!plugin.configLocks().tryLock(draft.path(), session.ownerId)) {
            player.sendMessage(plugin.messageService().get("gui.editor.locked"));
            SoundEffect.GUI_EDIT_ERROR.play(player);
            return false;
        }
        session.locks.add(draft.path());
        return true;
    }

    private void toggleBoolean(
            Player player,
            GuiSession session,
            DraftFile draft,
            String path,
            MenuState state
    ) {
        if (!canEdit(player, session, draft)) {
            return;
        }
        boolean next = !draft.getBoolean(path, false);
        draft.setValue(path, next);
        SoundEffect sound = next ? SoundEffect.GUI_TOGGLE_ON : SoundEffect.GUI_TOGGLE_OFF;
        openMenu(session, state, sound);
    }

    private void beginInput(
            Player player,
            GuiSession session,
            DraftFile draft,
            OptionSchema option,
            String path,
            MenuState state
    ) {
        if (!canEdit(player, session, draft)) {
            return;
        }
        long deadline = (long) Bukkit.getCurrentTick()
                + plugin.config().global().guiInputTimeoutSeconds() * 20L;
        session.pendingInput = new PendingInput(draft, option, path, state, deadline);
        awaitingInput.add(player.getUniqueId());
        session.internalTransition = true;
        try {
            player.closeInventory();
        } finally {
            session.internalTransition = false;
        }
        SoundEffect.GUI_EDIT_OPEN.play(player);
        String promptKey = switch (option.type()) {
            case STRING_LIST -> "gui.editor.prompt-list";
            case STRING_MAP -> "gui.editor.prompt-map";
            default -> "gui.editor.prompt";
        };
        player.sendMessage(plugin.messageService().get(
                promptKey,
                "option", PlainTextComponentSerializer.plainText().serialize(
                        plugin.messageService().get(option.labelKey()))
        ));
    }

    private void openMenu(GuiSession session, MenuState state, SoundEffect sound) {
        Player player = Bukkit.getPlayer(session.playerId);
        if (player == null || !player.isOnline()) {
            cleanup(session);
            return;
        }
        ActiveMenu menu = buildMenu(session, state);
        session.internalTransition = true;
        try {
            session.currentMenu = menu;
            player.openInventory(menu.inventory);
        } finally {
            session.internalTransition = false;
        }
        if (sound != null) {
            sound.play(player);
        }
    }

    private DraftFile getDraft(GuiSession session, String path) {
        DraftFile existing = session.drafts.get(path);
        if (existing != null) {
            return existing;
        }
        DraftFile created = new DraftFile(path, plugin.configManager().readUserFile(path));
        session.drafts.put(path, created);
        return created;
    }

    private ActiveMenu buildMenu(GuiSession session, MenuState state) {
        GuiHolder holder = new GuiHolder(session.playerId);
        Component title = buildTitle(session, state);
        Inventory inventory = Bukkit.createInventory(holder, SIZE, title);
        holder.setInventory(inventory);
        Map<Integer, Consumer<Player>> actions = new HashMap<>();
        List<Entry> entries = new ArrayList<>();
        String basePath = null;

        switch (state.kind) {
            case MAIN -> {
                for (FeatureSchema schema : featureSchemas()) {
                    boolean enabled = isFeatureEnabled(session, schema.id());
                    ItemStack item = icon(
                            schema.icon(),
                            plugin.messageService().get(schema.labelKey()),
                            List.of(
                                    plugin.messageService().get(enabled
                                            ? "gui.feature-icon.lore-enabled" : "gui.feature-icon.lore-disabled"),
                                    plugin.messageService().get(schema.descriptionKey()),
                                    plugin.messageService().get("gui.feature-icon.lore-open")
                            )
                    );
                    String id = schema.id();
                    entries.add(new Entry(item, player -> {
                        GuiSession s = sessions.get(player.getUniqueId());
                        if (s == null) {
                            return;
                        }
                        s.mainPage = state.page;
                        openMenu(s, new MenuState(MenuKind.FEATURE, 0, id), SoundEffect.GUI_NAVIGATE);
                    }));
                }
            }
            case FEATURE -> {
                FeatureSchema schema = schema(state.target);
                if (schema != null) {
                    String path = "features/" + schema.id() + ".yml";
                    DraftFile draft = getDraft(session, path);
                    boolean locked = plugin.configLocks().isLockedByOther(path, session.ownerId);
                    if (schema.hasEnabled()) {
                        boolean enabled = draft.getBoolean("enabled", true);
                        List<Component> lore = new ArrayList<>();
                        lore.add(plugin.messageService().get(enabled
                                ? "gui.item.status-on" : "gui.item.status-off"));
                        lore.add(plugin.messageService().get("gui.item.click-toggle"));
                        if (locked) {
                            lore.add(plugin.messageService().get("gui.item.locked"));
                        }
                        ItemStack item = icon(
                                schema.icon(),
                                plugin.messageService().get("gui.item.toggle-name",
                                        "value", plugin.messageService().raw(enabled
                                                ? "gui.value.true" : "gui.value.false")),
                                lore
                        );
                        entries.add(new Entry(item, player -> {
                            GuiSession s = sessions.get(player.getUniqueId());
                            if (s != null) {
                                toggleBoolean(player, s, draft, "enabled",
                                        new MenuState(MenuKind.FEATURE, state.page, schema.id()));
                            }
                        }));
                    }
                    addOptionEntries(entries, session, draft, schema.options(), "", path, state, locked);
                }
            }
            case GENERAL -> {
                DraftFile draft = getDraft(session, "config.yml");
                boolean locked = plugin.configLocks().isLockedByOther("config.yml", session.ownerId);
                addOptionEntries(entries, session, draft, globalSchema.options(),
                        "", "config.yml", state, locked);
            }
            case PROFILE_LIST -> {
                DraftFile draft = getDraft(session, "profiles.yml");
                ConfigurationSection profiles = draft.yaml().getConfigurationSection("profiles");
                if (profiles != null) {
                    for (String name : profiles.getKeys(false)) {
                        String base = "profiles." + name;
                        double chance = draft.getDouble(base + ".spawn-chance", 0.0);
                        List<String> abilities = draft.getStringList(base + ".abilities");
                        String tool = draft.getString(base + ".tool", "");
                        String toolDisplay = tool == null || tool.isBlank()
                                ? plugin.messageService().raw("gui.value.none") : tool;
                        List<Component> profileLore = new ArrayList<>();
                        profileLore.add(plugin.messageService().get("gui.profile-icon.lore-chance",
                                "value", formatNumber(chance)));
                        List<String> abilityLines = LoreWrap.wrap(
                                abilities.isEmpty()
                                        ? plugin.messageService().raw("gui.value.none")
                                        : String.join(", ", abilities),
                                34
                        );
                        for (int i = 0; i < abilityLines.size(); i++) {
                            profileLore.add(plugin.messageService().get(
                                    i == 0 ? "gui.profile-icon.lore-abilities"
                                            : "gui.profile-icon.continuation",
                                    "value", abilityLines.get(i)
                            ));
                        }
                        List<String> toolLines = LoreWrap.wrap(toolDisplay, 34);
                        for (int i = 0; i < toolLines.size(); i++) {
                            profileLore.add(plugin.messageService().get(
                                    i == 0 ? "gui.profile-icon.lore-tool"
                                            : "gui.profile-icon.continuation",
                                    "value", toolLines.get(i)
                            ));
                        }
                        profileLore.add(plugin.messageService().get("gui.feature-icon.lore-open"));
                        ItemStack item = icon(
                                Material.PLAYER_HEAD,
                                plugin.messageService().get("gui.profile-icon.name", "profile", name),
                                profileLore
                        );
                        entries.add(new Entry(item, player -> {
                            GuiSession s = sessions.get(player.getUniqueId());
                            if (s == null) {
                                return;
                            }
                            s.profileListPage = state.page;
                            openMenu(s, new MenuState(MenuKind.PROFILE_DETAIL, 0, name),
                                    SoundEffect.GUI_NAVIGATE);
                        }));
                    }
                }
            }
            case PROFILE_DETAIL -> {
                String name = state.target == null ? "" : state.target;
                DraftFile draft = getDraft(session, "profiles.yml");
                boolean locked = plugin.configLocks().isLockedByOther("profiles.yml", session.ownerId);
                addOptionEntries(entries, session, draft, profileSchema.options(),
                        "profiles." + name + ".", "profiles.yml", state, locked);
            }
            default -> {
            }
        }

        int totalPages = Math.max(1, (entries.size() + CONTENT_SIZE - 1) / CONTENT_SIZE);
        int page = Math.max(0, Math.min(state.page, totalPages - 1));
        int start = page * CONTENT_SIZE;
        int end = Math.min(entries.size(), start + CONTENT_SIZE);
        List<Entry> pageEntries = entries.subList(start, end);
        List<Integer> contentSlots = GuiLayout.slots(pageEntries.size());
        for (int i = 0; i < pageEntries.size(); i++) {
            Entry entry = pageEntries.get(i);
            int slot = contentSlots.get(i);
            inventory.setItem(slot, entry.item);
            if (entry.click != null) {
                actions.put(slot, entry.click);
            }
        }

        if (state.kind == MenuKind.MAIN) {
            if (page > 0) {
                addButton(inventory, actions, SLOT_PREV, Material.ARROW, "gui.buttons.prev",
                        player -> navigate(player, state, page - 1));
            }
            addButton(inventory, actions, SLOT_BACK, Material.COMPARATOR, "gui.buttons.general",
                    player -> navigate(player, new MenuState(MenuKind.GENERAL, 0, null), SoundEffect.GUI_NAVIGATE));
            addPageInfo(inventory, page, totalPages);
            addButton(inventory, actions, SLOT_CLOSE, Material.PLAYER_HEAD, "gui.buttons.profiles",
                    player -> navigate(player, new MenuState(MenuKind.PROFILE_LIST, 0, null),
                            SoundEffect.GUI_NAVIGATE));
            if (page < totalPages - 1) {
                addButton(inventory, actions, SLOT_NEXT, Material.ARROW, "gui.buttons.next",
                        player -> navigate(player, state, page + 1));
            }
        } else {
            if (page > 0) {
                addButton(inventory, actions, SLOT_PREV, Material.ARROW, "gui.buttons.prev",
                        player -> navigate(player, state, page - 1));
            }
            addButton(inventory, actions, SLOT_BACK, Material.ARROW, "gui.buttons.back", player -> back(player, state));
            addPageInfo(inventory, page, totalPages);
            addButton(inventory, actions, SLOT_CLOSE, Material.BARRIER, "gui.buttons.close",
                    Player::closeInventory);
            if (page < totalPages - 1) {
                addButton(inventory, actions, SLOT_NEXT, Material.ARROW, "gui.buttons.next",
                        player -> navigate(player, state, page + 1));
            }
        }
        fillBottomBar(inventory);
        return new ActiveMenu(holder, inventory, actions, new MenuState(state.kind, page, state.target));
    }

    private void addOptionEntries(
            List<Entry> entries,
            GuiSession session,
            DraftFile draft,
            List<OptionSchema> options,
            String pathPrefix,
            String draftPath,
            MenuState state,
            boolean locked
    ) {
        for (OptionSchema option : options) {
            String path = pathPrefix.isEmpty() ? option.path() : pathPrefix + option.path();
            List<Component> lore = new ArrayList<>();
            List<String> valueLines = formatValueLines(option, draft, path);
            lore.add(plugin.messageService().get("gui.item.current-value", "value", valueLines.get(0)));
            for (int i = 1; i < valueLines.size(); i++) {
                lore.add(plugin.messageService().get("gui.item.continuation", "value", valueLines.get(i)));
            }
            lore.add(plugin.messageService().get("gui.item.type",
                    "type", plugin.messageService().raw("gui.option-type."
                            + option.type().name().toLowerCase().replace('_', '-'))));
            if (option.hasRange()) {
                lore.add(plugin.messageService().get("gui.item.range",
                        "min", formatNumber(option.min()),
                        "max", formatNumber(option.max())));
            }
            lore.add(plugin.messageService().get(option.descriptionKey()));
            lore.add(plugin.messageService().get("gui.item.click-edit"));
            if (locked) {
                lore.add(plugin.messageService().get("gui.item.locked"));
            }
            ItemStack item = icon(option.icon(), plugin.messageService().get(option.labelKey()), lore);
            entries.add(new Entry(item, player -> {
                GuiSession s = sessions.get(player.getUniqueId());
                if (s == null) {
                    return;
                }
                if (option.type() == OptionType.BOOLEAN) {
                    toggleBoolean(player, s, draft, path, new MenuState(state.kind, state.page, state.target));
                } else {
                    beginInput(player, s, draft, option, path,
                            new MenuState(state.kind, state.page, state.target));
                }
            }));
        }
    }

    private void addButton(
            Inventory inventory,
            Map<Integer, Consumer<Player>> actions,
            int slot,
            Material material,
            String messageKey,
            Consumer<Player> click
    ) {
        inventory.setItem(slot, icon(material, plugin.messageService().get(messageKey), List.of()));
        actions.put(slot, click);
    }

    private void addPageInfo(Inventory inventory, int page, int totalPages) {
        inventory.setItem(SLOT_PAGE, icon(
                Material.PAPER,
                plugin.messageService().get("gui.buttons.page",
                        "page", page + 1,
                        "pages", totalPages),
                List.of()
        ));
    }

    private void navigate(Player player, MenuState target, SoundEffect sound) {
        GuiSession session = sessions.get(player.getUniqueId());
        if (session != null) {
            openMenu(session, target, sound);
        }
    }

    private void navigate(Player player, MenuState sameKind, int page) {
        navigate(player, new MenuState(sameKind.kind, page, sameKind.target), SoundEffect.GUI_PAGE);
    }

    private void back(Player player, MenuState state) {
        GuiSession session = sessions.get(player.getUniqueId());
        if (session == null) {
            return;
        }
        MenuState previous = switch (state.kind) {
            case PROFILE_DETAIL -> new MenuState(MenuKind.PROFILE_LIST, session.profileListPage, null);
            case FEATURE, GENERAL, PROFILE_LIST -> new MenuState(MenuKind.MAIN, session.mainPage, null);
            default -> new MenuState(MenuKind.MAIN, 0, null);
        };
        openMenu(session, previous, SoundEffect.GUI_NAVIGATE);
    }

    private Component buildTitle(GuiSession session, MenuState state) {
        Component title = switch (state.kind) {
            case MAIN -> plugin.messageService().get("gui.main.title");
            case FEATURE -> {
                FeatureSchema schema = schema(state.target);
                String label = schema == null
                        ? String.valueOf(state.target)
                        : PlainTextComponentSerializer.plainText().serialize(
                        plugin.messageService().get(schema.labelKey()));
                yield plugin.messageService().get("gui.feature.title", "feature", label);
            }
            case GENERAL -> plugin.messageService().get("gui.general.title");
            case PROFILE_LIST -> plugin.messageService().get("gui.profiles.title");
            case PROFILE_DETAIL -> plugin.messageService().get("gui.profile.title",
                    "profile", state.target == null ? "" : state.target);
        };
        return noItalic(title);
    }

    private FeatureSchema schema(String id) {
        if (id == null) {
            return null;
        }
        for (FeatureSchema schema : featureSchemas()) {
            if (schema.id().equals(id)) {
                return schema;
            }
        }
        return null;
    }

    private List<FeatureSchema> featureSchemas() {
        return plugin.goalManager().abilities().featureSchemas();
    }

    private boolean isFeatureEnabled(GuiSession session, String id) {
        DraftFile draft = session.drafts.get("features/" + id + ".yml");
        if (draft != null) {
            return draft.getBoolean("enabled", true);
        }
        return plugin.config().featureEnabled(id);
    }

    private String formatValue(OptionSchema option, DraftFile draft, String path) {
        return switch (option.type()) {
            case BOOLEAN -> plugin.messageService().raw(
                    draft.getBoolean(path, false) ? "gui.value.true" : "gui.value.false");
            case INTEGER -> String.valueOf(draft.getInt(path, 0));
            case DOUBLE -> formatNumber(draft.getDouble(path, 0.0));
            case STRING -> {
                String value = draft.getString(path, "");
                yield value == null || value.isBlank()
                        ? plugin.messageService().raw("gui.value.none") : value;
            }
            case STRING_LIST -> {
                List<String> values = draft.getStringList(path);
                yield values.isEmpty()
                        ? plugin.messageService().raw("gui.value.none") : String.join(", ", values);
            }
            case STRING_MAP -> {
                Map<String, String> values = draft.getStringMap(path);
                if (values.isEmpty()) {
                    yield plugin.messageService().raw("gui.value.none");
                }
                List<String> parts = new ArrayList<>();
                for (Map.Entry<String, String> entry : values.entrySet()) {
                    parts.add(entry.getKey() + ":" + entry.getValue());
                }
                yield String.join(", ", parts);
            }
        };
    }

    private List<String> formatValueLines(OptionSchema option, DraftFile draft, String path) {
        String value = formatValue(option, draft, path);
        if (option.type() == OptionType.BOOLEAN
                || option.type() == OptionType.INTEGER
                || option.type() == OptionType.DOUBLE) {
            return List.of(value);
        }
        List<String> lines = LoreWrap.wrap(value, 34);
        return lines.isEmpty() ? List.of(value) : lines;
    }

    private void fillBottomBar(Inventory inventory) {
        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        for (int slot = 45; slot < SIZE; slot++) {
            if (inventory.getItem(slot) == null) {
                inventory.setItem(slot, filler);
            }
        }
    }

    private static Component noItalic(Component component) {
        return component.decoration(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    private static String formatNumber(double value) {
        if (Double.isFinite(value) && value == Math.rint(value) && Math.abs(value) < 1.0E15) {
            return Long.toString((long) value);
        }
        return Double.toString(value);
    }

    private ItemStack icon(Material material, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(material == null ? Material.STONE : material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(noItalic(name));
            meta.lore(lore.stream().map(GuiManager::noItalic).toList());
            item.setItemMeta(meta);
        }
        return item;
    }

    private void cleanup(GuiSession session) {
        for (String path : session.locks) {
            plugin.configLocks().release(path, session.ownerId);
        }
        session.locks.clear();
        awaitingInput.remove(session.playerId);
        sessions.remove(session.playerId);
        session.drafts.clear();
        session.pendingInput = null;
        session.currentMenu = null;
    }

    private enum MenuKind {
        MAIN,
        FEATURE,
        GENERAL,
        PROFILE_LIST,
        PROFILE_DETAIL
    }

    private record MenuState(MenuKind kind, int page, String target) {
    }

    private record Entry(ItemStack item, Consumer<Player> click) {
    }

    private record ActiveMenu(
            GuiHolder holder,
            Inventory inventory,
            Map<Integer, Consumer<Player>> actions,
            MenuState state
    ) {
    }

    private static final class PendingInput {
        private final DraftFile draft;
        private final OptionSchema option;
        private final String path;
        private final MenuState returnState;
        private long deadlineTick;

        private PendingInput(
                DraftFile draft,
                OptionSchema option,
                String path,
                MenuState returnState,
                long deadlineTick
        ) {
            this.draft = draft;
            this.option = option;
            this.path = path;
            this.returnState = returnState;
            this.deadlineTick = deadlineTick;
        }
    }

    private static final class GuiSession {
        private final UUID playerId;
        private final String ownerId;
        private final Map<String, DraftFile> drafts = new LinkedHashMap<>();
        private final Set<String> locks = new HashSet<>();
        private ActiveMenu currentMenu;
        private PendingInput pendingInput;
        private boolean internalTransition;
        private int mainPage;
        private int profileListPage;

        private GuiSession(UUID playerId, String ownerId) {
            this.playerId = playerId;
            this.ownerId = ownerId;
        }
    }
}

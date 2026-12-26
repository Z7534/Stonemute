package de.Z7534.stonemute.config;

import de.Z7534.stonemute.Stonemute;
import de.Z7534.stonemute.mute.MuteService;
import de.Z7534.stonemute.util.SmallCapsUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.file.FileConfiguration;

public final class StonemuteConfig {

    private static final String DEFAULT_MUTED_ACTIONBAR =
            "<dark_gray>» <red>ᴅᴜ ʙɪꜱᴛ ɢᴇᴍᴜᴛᴇᴛ <dark_gray>| <gray>ɢʀᴜɴᴅ: <white><reason> <dark_gray>| <gray>ᴅᴀᴜᴇʀ: <yellow><duration>";

    private final int refreshIntervalSeconds;
    private final boolean checkAllServerScopes;
    private final String bypassPermission;
    private final String mutedMessage;
    private final String mutedMessageSmallCaps;
    private final boolean hasDynamicPlaceholders;
    private final Component cachedStaticMutedComponent;
    private final int notifyCooldownSeconds;

    public StonemuteConfig(Stonemute plugin) {
        FileConfiguration config = plugin.getConfig();
        this.refreshIntervalSeconds = Math.max(1, config.getInt("settings.refresh-interval-seconds", 10));
        this.checkAllServerScopes = config.getBoolean("settings.check-all-server-scopes", true);
        this.bypassPermission = config.getString("settings.bypass-permission", "stonemute.bypass");
        this.mutedMessage = config.getString("messages.muted-actionbar", DEFAULT_MUTED_ACTIONBAR);
        this.mutedMessageSmallCaps = SmallCapsUtil.toSmallCaps(this.mutedMessage);
        this.hasDynamicPlaceholders = this.mutedMessageSmallCaps.contains("<reason>")
                || this.mutedMessageSmallCaps.contains("<duration>");
        this.cachedStaticMutedComponent = this.hasDynamicPlaceholders
                ? null
                : MiniMessage.miniMessage().deserialize(this.mutedMessageSmallCaps);
        this.notifyCooldownSeconds = Math.max(0, config.getInt("messages.notify-cooldown-seconds", 5));
    }

    public int refreshIntervalSeconds() {
        return refreshIntervalSeconds;
    }

    public boolean checkAllServerScopes() {
        return checkAllServerScopes;
    }

    public String bypassPermission() {
        return bypassPermission;
    }

    public String mutedMessage() {
        return mutedMessage;
    }

    public int notifyCooldownSeconds() {
        return notifyCooldownSeconds;
    }

    public Component buildMutedComponent(MuteService.MuteInfo info) {
        if (!hasDynamicPlaceholders && cachedStaticMutedComponent != null) {
            return cachedStaticMutedComponent;
        }
        String reason = (info != null && info.reason() != null && !info.reason().isBlank())
                ? info.reason()
                : "Kein Grund";
        String duration = (info != null)
                ? info.formatRemainingSmallCaps(System.currentTimeMillis())
                : SmallCapsUtil.toSmallCaps("Permanent");
        return MiniMessage.miniMessage().deserialize(
                mutedMessageSmallCaps,
                TagResolver.resolver(
                        Placeholder.unparsed("reason", SmallCapsUtil.toSmallCaps(reason)),
                        Placeholder.unparsed("duration", duration)
                )
        );
    }
}

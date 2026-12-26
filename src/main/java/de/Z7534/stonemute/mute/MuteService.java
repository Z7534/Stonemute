package de.Z7534.stonemute.mute;

import de.Z7534.stonemute.Stonemute;
import de.Z7534.stonemute.config.StonemuteConfig;
import de.Z7534.stonemute.util.SmallCapsUtil;
import litebans.api.Database;
import litebans.api.Entry;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.net.InetSocketAddress;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Haelt den Mute-Status (inkl. Grund & Ablaufzeit) aller Online-Spieler in einem Cache.
 * Der Voicechat-Thread liest nur aus diesem Cache und fragt nie die Datenbank ab.
 */
public final class MuteService {

    public record MuteInfo(String reason, long untilMillis) {
        public boolean isPermanent() {
            return untilMillis <= 0L;
        }

        public boolean isExpired(long nowMillis) {
            return !isPermanent() && nowMillis >= untilMillis;
        }

        public String formatRemainingSmallCaps(long nowMillis) {
            if (isPermanent()) {
                return SmallCapsUtil.toSmallCaps("Permanent");
            }
            long remainingSeconds = Math.max(1L, (untilMillis - nowMillis + 999L) / 1000L);
            long days = remainingSeconds / 86400L;
            long hours = (remainingSeconds % 86400L) / 3600L;
            long minutes = (remainingSeconds % 3600L) / 60L;
            long seconds = remainingSeconds % 60L;

            StringBuilder sb = new StringBuilder();
            if (days > 0) {
                sb.append(days).append('t');
                if (hours > 0) sb.append(' ').append(hours).append("std");
                if (minutes > 0) sb.append(' ').append(minutes).append("min");
            } else if (hours > 0) {
                sb.append(hours).append("std");
                if (minutes > 0) sb.append(' ').append(minutes).append("min");
            } else if (minutes > 0) {
                sb.append(minutes).append("min");
                if (seconds > 0) sb.append(' ').append(seconds).append("sek");
            } else {
                sb.append(seconds).append("sek");
            }
            return SmallCapsUtil.toSmallCaps(sb.toString());
        }
    }

    private final Stonemute plugin;
    private volatile StonemuteConfig settings;

    private final Map<UUID, MuteInfo> muted = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastNotified = new ConcurrentHashMap<>();

    private BukkitTask refreshTask;

    public MuteService(Stonemute plugin, StonemuteConfig settings) {
        this.plugin = plugin;
        this.settings = settings;
    }

    public void start() {
        long ticks = settings.refreshIntervalSeconds() * 20L;
        refreshTask = Bukkit.getScheduler().runTaskTimer(plugin, this::refreshAll, ticks, ticks);
        refreshAll();
    }

    public void updateSettings(StonemuteConfig newSettings) {
        this.settings = newSettings;
        if (refreshTask != null) {
            refreshTask.cancel();
            long ticks = settings.refreshIntervalSeconds() * 20L;
            refreshTask = Bukkit.getScheduler().runTaskTimer(plugin, this::refreshAll, ticks, ticks);
        }
    }

    public void shutdown() {
        if (refreshTask != null) {
            refreshTask.cancel();
            refreshTask = null;
        }
        muted.clear();
        lastNotified.clear();
    }

    public MuteInfo getMuteInfo(UUID uuid) {
        MuteInfo info = muted.get(uuid);
        if (info == null) {
            return null;
        }
        if (info.isExpired(System.currentTimeMillis())) {
            muted.remove(uuid, info);
            return null;
        }
        return info;
    }

    public boolean isMuted(UUID uuid) {
        return getMuteInfo(uuid) != null;
    }

    /** Begrenzt, wie oft ein gemuteter Spieler den Hinweis bekommt. */
    public boolean shouldNotify(UUID uuid) {
        long now = System.currentTimeMillis();
        long cooldownMillis = settings.notifyCooldownSeconds() * 1000L;
        Long previous = lastNotified.get(uuid);
        if (previous != null && now - previous < cooldownMillis) {
            return false;
        }
        lastNotified.put(uuid, now);
        return true;
    }

    public void forget(UUID uuid) {
        muted.remove(uuid);
        lastNotified.remove(uuid);
    }

    /** Muss auf dem Main-Thread aufgerufen werden (liest Bukkit-Spielerdaten). */
    public void refreshAll() {
        if (!plugin.isEnabled()) {
            return;
        }
        Map<UUID, String> snapshot = new HashMap<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            snapshot.put(player.getUniqueId(), ipOf(player));
        }
        if (snapshot.isEmpty()) {
            return;
        }
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> snapshot.forEach(this::check));
    }

    /** Muss auf dem Main-Thread aufgerufen werden. */
    public void refresh(Player player) {
        if (!plugin.isEnabled()) {
            return;
        }
        UUID uuid = player.getUniqueId();
        String ip = ipOf(player);
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> check(uuid, ip));
    }

    /** Refresht gezielt alle Online-Spieler mit passender IP (fuer IP-Mutes). */
    public void refreshByIp(String targetIp, UUID alreadyRefreshedUuid) {
        if (!plugin.isEnabled() || targetIp == null || targetIp.isBlank()) {
            return;
        }
        Map<UUID, String> matched = new HashMap<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (alreadyRefreshedUuid != null && alreadyRefreshedUuid.equals(player.getUniqueId())) {
                continue;
            }
            String playerIp = ipOf(player);
            if (targetIp.equals(playerIp)) {
                matched.put(player.getUniqueId(), playerIp);
            }
        }
        if (!matched.isEmpty()) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> matched.forEach(this::check));
        }
    }

    private void check(UUID uuid, String ip) {
        try {
            Database database = Database.get();
            String scope = settings.checkAllServerScopes() ? Database.ANY_SERVER_SCOPE : null;
            Entry entry = database.getMute(uuid, ip, scope);
            long now = System.currentTimeMillis();
            if (Bukkit.getPlayer(uuid) != null) {
                if (entry != null && entry.isActive() && !entry.isExpired(now)) {
                    String reason = entry.getReason();
                    if (reason == null || reason.isBlank()) {
                        reason = "Kein Grund";
                    } else {
                        reason = reason.trim();
                    }
                    long until = entry.isPermanent() ? -1L : entry.getDateEnd();
                    muted.put(uuid, new MuteInfo(reason, until));
                } else {
                    muted.remove(uuid);
                }
            } else {
                muted.remove(uuid);
            }
        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "Mute-Abfrage bei LiteBans fehlgeschlagen fuer " + uuid, e);
        }
    }

    private static String ipOf(Player player) {
        InetSocketAddress address = player.getAddress();
        if (address == null || address.getAddress() == null) {
            return null;
        }
        return address.getAddress().getHostAddress();
    }
}

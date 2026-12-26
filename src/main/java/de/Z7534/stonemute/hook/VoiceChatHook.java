package de.Z7534.stonemute.hook;

import de.Z7534.stonemute.Stonemute;
import de.Z7534.stonemute.mute.MuteService;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

public final class VoiceChatHook implements VoicechatPlugin {

    private final Stonemute plugin;
    private final MuteService muteService;
    private final LuckPermsHook luckPermsHook;

    public VoiceChatHook(Stonemute plugin, MuteService muteService, LuckPermsHook luckPermsHook) {
        this.plugin = plugin;
        this.muteService = muteService;
        this.luckPermsHook = luckPermsHook;
    }

    @Override
    public String getPluginId() {
        return "stonemute";
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(MicrophonePacketEvent.class, this::onMicrophonePacket);
    }

    // Wird auf dem Voicechat-Thread aufgerufen: nur Cache-Zugriffe, keine Datenbank!
    private void onMicrophonePacket(MicrophonePacketEvent event) {
        VoicechatConnection connection = event.getSenderConnection();
        if (connection == null) {
            return;
        }

        UUID uuid = connection.getPlayer().getUuid();
        MuteService.MuteInfo muteInfo = muteService.getMuteInfo(uuid);
        if (muteInfo == null) {
            return;
        }
        if (luckPermsHook != null && luckPermsHook.hasBypass(uuid)) {
            return;
        }

        event.cancel();
        notifyMuted(uuid, muteInfo);
    }

    private void notifyMuted(UUID uuid, MuteService.MuteInfo muteInfo) {
        if (!muteService.shouldNotify(uuid) || !plugin.isEnabled()) {
            return;
        }
        Component message = plugin.getSettings().buildMutedComponent(muteInfo);
        Bukkit.getScheduler().runTask(plugin, () -> {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                player.sendActionBar(message);
            }
        });
    }
}

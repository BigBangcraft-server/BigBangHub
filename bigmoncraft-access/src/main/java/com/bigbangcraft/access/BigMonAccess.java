package com.bigbangcraft.access;

import com.velocitypowered.api.event.command.CommandExecuteEvent;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.connection.PostLoginEvent;
import com.velocitypowered.api.event.player.KickedFromServerEvent;
import com.velocitypowered.api.event.player.PlayerChannelRegisterEvent;
import com.velocitypowered.api.event.player.PlayerChannelUnregisterEvent;
import com.velocitypowered.api.event.player.ServerPreConnectEvent;
import com.velocitypowered.api.network.ProtocolVersion;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.messages.ChannelIdentifier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public final class BigMonAccess {
    static final String GUIDE = "https://bigbangcraft.com.br/jogar";
    static final String COMMAND = "/server bigmoncraft";
    private final Map<Player, Session> sessions = new ConcurrentHashMap<>();

    @Subscribe
    public void login(PostLoginEvent event) {
        sessions.put(event.getPlayer(), new Session());
    }

    @Subscribe
    public void logout(DisconnectEvent event) {
        sessions.remove(event.getPlayer());
    }

    @Subscribe
    public void register(PlayerChannelRegisterEvent event) {
        update(event.getPlayer(), event.getChannels(), true);
    }

    @Subscribe
    public void unregister(PlayerChannelUnregisterEvent event) {
        update(event.getPlayer(), event.getChannels(), false);
    }

    private void update(Player player, List<ChannelIdentifier> channels, boolean registered) {
        Session session = sessions.get(player);
        if (session != null && channels.stream().anyMatch(c -> c.getId().equals("cobblemon:battle_initialize"))) {
            session.battle = registered;
        }
    }

    // The compass can retry automatically. Only a player command confirms a previous prompt.
    @Subscribe(priority = -100)
    public void command(CommandExecuteEvent event) {
        if (event.getCommandSource() instanceof Player player && event.getResult().isAllowed()
                && event.getInvocationInfo().source() == CommandExecuteEvent.Source.PLAYER
                && COMMAND.substring(1).equalsIgnoreCase(event.getCommand().trim())) {
            Session session = sessions.get(player);
            if (session != null) session.confirm(System.nanoTime());
        }
    }

    @Subscribe(priority = -100)
    public void beforeTransfer(ServerPreConnectEvent event) {
        var target = event.getResult().getServer();
        if (!event.getResult().isAllowed() || target.isEmpty()
                || !target.get().getServerInfo().getName().equalsIgnoreCase("bigmoncraft")) return;
        Player player = event.getPlayer();
        Session session = sessions.get(player);
        // Never change initial routing or a decision made by authentication.
        if (session == null || player.getCurrentServer().isEmpty()) return;
        Decision decision = session.attempt(player.getProtocolVersion() == ProtocolVersion.MINECRAFT_1_21,
                System.nanoTime());
        if (decision == Decision.ALLOW) return;
        event.setResult(ServerPreConnectEvent.ServerResult.denied());
        if (decision != Decision.WAIT) player.sendMessage(guide(decision));
    }

    // BigBangHub redirects a failed connection back to the hub. Redirecting a player
    // already there produces ALREADY_CONNECTED and silently drops the explanation.
    @Subscribe(priority = -100)
    public void failedTransfer(KickedFromServerEvent event) {
        if (!event.kickedDuringServerConnect()
                || !event.getServer().getServerInfo().getName().equalsIgnoreCase("bigmoncraft")
                || !(event.getResult() instanceof KickedFromServerEvent.RedirectPlayer redirect)
                || !redirect.getServer().getServerInfo().getName().equalsIgnoreCase("hubminigame")) return;
        var current = event.getPlayer().getCurrentServer();
        if (current.isPresent() && current.get().getServer().equals(redirect.getServer())) {
            event.setResult(KickedFromServerEvent.Notify.create(Component.text(
                    "Não foi possível entrar no BigMonCraft. Você continua no lobby. Tente novamente em instantes.",
                    NamedTextColor.YELLOW)));
        }
    }

    enum Decision { ALLOW, VERSION, UNKNOWN, WAIT }

    static final class Session {
        volatile boolean battle;
        private Long prompted;
        private Long confirmed;

        synchronized void confirm(long now) {
            if (prompted != null && now - prompted < TimeUnit.MINUTES.toNanos(1)) confirmed = now;
        }

        synchronized Decision attempt(boolean protocol767, long now) {
            boolean explicit = confirmed != null && now - confirmed < TimeUnit.SECONDS.toNanos(2);
            confirmed = null;
            if (protocol767 && (battle || explicit)) {
                prompted = null;
                return Decision.ALLOW;
            }
            if (prompted != null && now - prompted < TimeUnit.SECONDS.toNanos(5)) return Decision.WAIT;
            prompted = now;
            return protocol767 ? Decision.UNKNOWN : Decision.VERSION;
        }
    }

    static Component guide(Decision decision) {
        Component message = Component.text(decision == Decision.VERSION
                ? "BigMonCraft • Sua versão do Minecraft é incompatível."
                : "BigMonCraft • Não foi possível confirmar o Cobblemon.", NamedTextColor.GOLD)
            .append(Component.text("\nInstale ou atualize o modpack para Minecraft Java 1.21.1 com Fabric.\n",
                    NamedTextColor.WHITE))
            .append(Component.text(GUIDE, NamedTextColor.AQUA).decorate(TextDecoration.UNDERLINED)
                    .clickEvent(ClickEvent.openUrl(GUIDE)))
            .append(Component.text("\nAbra o jogo pelo modpack, volte ao lobby e use " + COMMAND + ".",
                    NamedTextColor.WHITE));
        if (decision == Decision.VERSION) return message;
        return message.append(Component.text("\nJá está usando o pacote? ", NamedTextColor.WHITE))
                .append(Component.text("Tentar entrar mesmo assim", NamedTextColor.GREEN)
                        .decorate(TextDecoration.UNDERLINED).clickEvent(ClickEvent.runCommand(COMMAND)))
                .append(Component.text(" (em até 1 minuto).", NamedTextColor.GRAY));
    }
}

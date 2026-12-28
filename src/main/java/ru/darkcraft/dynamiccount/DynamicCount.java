package ru.darkcraft.dynamiccount;

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyPingEvent;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.velocitypowered.api.proxy.server.ServerPing;

import java.util.Optional;
import java.util.concurrent.TimeUnit;

public class DynamicCount {

    private final ProxyServer proxy;

    public DynamicCount(ProxyServer proxy) {
        this.proxy = proxy;
    }

    @Subscribe
    public void onProxyPing(ProxyPingEvent event) {
        String host = event.getConnection()
                .getVirtualHost()
                .map(addr -> addr.getHostString().toLowerCase())
                .orElse("");

        if (!host.equals("darkcraft.mcmem.ru")) {
            return;
        }

        Optional<RegisteredServer> mainOpt = proxy.getServer("main");
        if (mainOpt.isEmpty()) {
            return;
        }

        try {
            ServerPing remote = mainOpt.get().ping().get(1, TimeUnit.SECONDS);
            ServerPing.Builder builder = event.getPing().asBuilder();

            remote.getPlayers().ifPresent(players -> {
                builder.onlinePlayers(players.getOnline());
                builder.maximumPlayers(players.getMaximum());
            });

            event.setPing(builder.build());

        } catch (Exception e) {
            // main не ответил — оставляем пинг как есть
        }
    }
}

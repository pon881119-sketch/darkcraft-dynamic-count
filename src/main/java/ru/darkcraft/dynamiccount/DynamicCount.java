package ru.darkcraft.dynamiccount;

import com.velocitypowered.api.event.PostOrder;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyPingEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.velocitypowered.api.proxy.server.ServerPing;
import org.slf4j.Logger;

import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Plugin(
        id = "darkcraft-dynamiccount",
        name = "DarkCraftDynamicCount",
        version = "1.0.0",
        authors = {"DarkCraft"}
)
public class DynamicCount {

    private static final Set<String> HOSTS = Set.of("darkcraft.mcmem.ru", "77.42.49.75");
    private static final String MAIN_SERVER = "main";

    private final ProxyServer proxy;
    private final Logger logger;

    @com.google.inject.Inject
    @jakarta.inject.Inject
    public DynamicCount(ProxyServer proxy, Logger logger) {
        this.proxy = proxy;
        this.logger = logger;
    }

    @Subscribe
    public void onProxyInit(ProxyInitializeEvent event) {
        logger.info("DarkCraftDynamicCount загружен: онлайн сервера {} для адресов {}", MAIN_SERVER, HOSTS);
    }

    @Subscribe(order = PostOrder.LAST)
    public void onProxyPing(ProxyPingEvent event) {
        try {
            String host = event.getConnection().getVirtualHost()
                    .map(addr -> addr.getHostString().toLowerCase())
                    .orElse("");

            if (host.endsWith(".")) {
                host = host.substring(0, host.length() - 1);
            }
            if (!HOSTS.contains(host)) {
                return;
            }

            Optional<RegisteredServer> mainOpt = proxy.getServer(MAIN_SERVER);
            if (mainOpt.isEmpty()) {
                return;
            }

            ServerPing remote = mainOpt.get().ping().get(2, TimeUnit.SECONDS);
            ServerPing.Builder builder = event.getPing().asBuilder();

            remote.getPlayers().ifPresent(players -> {
                builder.onlinePlayers(players.getOnline());
                builder.maximumPlayers(players.getMax());
            });

            event.setPing(builder.build());
        } catch (Throwable e) {
            logger.debug("Не удалось получить пинг {}: {}", MAIN_SERVER, e.toString());
        }
    }
}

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

    private static final String DOMAIN = "darkcraft.mcmem.ru";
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
        logger.info("DarkCraftDynamicCount загружен: домен {} -> онлайн сервера {}", DOMAIN, MAIN_SERVER);
    }

    @Subscribe(order = PostOrder.LAST)
    public void onProxyPing(ProxyPingEvent event) {
        try {
            String host = event.getConnection().getVirtualHost()
                    .map(addr -> addr.getHostString().toLowerCase())
                    .orElse("<нет>");
            logger.info("[DBG] пинг, хост = '{}'", host);

            if (host.endsWith(".")) {
                host = host.substring(0, host.length() - 1);
            }
            if (!HOSTS.contains(host)) {
                logger.info("[DBG] хост не совпал с {}, пропускаю", DOMAIN);
                return;
            }

            Optional<RegisteredServer> mainOpt = proxy.getServer(MAIN_SERVER);
            if (mainOpt.isEmpty()) {
                logger.info("[DBG] сервер '{}' не найден в velocity.toml", MAIN_SERVER);
                return;
            }

            ServerPing remote = mainOpt.get().ping().get(2, TimeUnit.SECONDS);
            logger.info("[DBG] ответ main: players = {}", remote.getPlayers());

            ServerPing.Builder builder = event.getPing().asBuilder();
            remote.getPlayers().ifPresent(players -> {
                logger.info("[DBG] ставлю {} / {}", players.getOnline(), players.getMax());
                builder.onlinePlayers(players.getOnline());
                builder.maximumPlayers(players.getMax());
            });

            event.setPing(builder.build());
            logger.info("[DBG] пинг изменён");
        } catch (Throwable e) {
            logger.info("[DBG] ошибка: {}", e.toString());
        }
    }
}

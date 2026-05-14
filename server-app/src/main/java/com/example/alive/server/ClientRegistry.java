package com.example.alive.server;

import io.netty.channel.Channel;
import io.netty.channel.group.ChannelGroup;
import io.netty.channel.group.DefaultChannelGroup;
import io.netty.util.concurrent.GlobalEventExecutor;
import org.springframework.stereotype.Component;

@Component
public class ClientRegistry {
    private final ChannelGroup clients = new DefaultChannelGroup(GlobalEventExecutor.INSTANCE);

    public void add(Channel channel) {
        clients.add(channel);
    }

    public void remove(Channel channel) {
        clients.remove(channel);
    }

    public int broadcast(String message) {
        int activeClients = clients.size();
        clients.writeAndFlush(message);
        return activeClients;
    }

    public void closeAll() {
        clients.close().awaitUninterruptibly();
    }
}

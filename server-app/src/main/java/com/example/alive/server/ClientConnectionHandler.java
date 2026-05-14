package com.example.alive.server;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ClientConnectionHandler extends SimpleChannelInboundHandler<String> {
    private static final Logger log = LoggerFactory.getLogger(ClientConnectionHandler.class);

    private final ClientRegistry clientRegistry;

    public ClientConnectionHandler(ClientRegistry clientRegistry) {
        this.clientRegistry = clientRegistry;
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) {
        clientRegistry.add(ctx.channel());
        ctx.writeAndFlush("WELCOME serverAlive=true\n");
        log.info("Client connected: {}", ctx.channel().remoteAddress());
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, String message) {
        log.info("Client {} says: {}", ctx.channel().remoteAddress(), message.trim());
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        clientRegistry.remove(ctx.channel());
        log.info("Client disconnected: {}", ctx.channel().remoteAddress());
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.warn("Closing client {} after error: {}", ctx.channel().remoteAddress(), cause.getMessage());
        ctx.close();
    }
}

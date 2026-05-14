package com.example.alive.client;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ServerAcknowledgementHandler extends SimpleChannelInboundHandler<String> {
    private static final Logger log = LoggerFactory.getLogger(ServerAcknowledgementHandler.class);

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, String message) {
        log.info("Server acknowledgement received: {}", message.trim());
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        log.warn("Server connection closed. Server is not reachable from this client.");
    }

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object event) throws Exception {
        if (event instanceof IdleStateEvent idleEvent && idleEvent.state() == IdleState.READER_IDLE) {
            log.warn("No acknowledgement received for 15 seconds. Server alive=false from this client.");
            ctx.close();
            return;
        }
        super.userEventTriggered(ctx, event);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.warn("Server connection failed: {}", cause.getMessage());
        ctx.close();
    }
}

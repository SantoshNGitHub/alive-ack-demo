package com.example.alive.server;

import java.time.Instant;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.LineBasedFrameDecoder;
import io.netty.handler.codec.string.StringDecoder;
import io.netty.handler.codec.string.StringEncoder;
import io.netty.util.CharsetUtil;
import io.netty.util.concurrent.Future;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

@Component
public class AliveNettyServer implements SmartLifecycle {
    private static final Logger log = LoggerFactory.getLogger(AliveNettyServer.class);

    private final AliveServerProperties properties;
    private final ClientRegistry clientRegistry;
    private EventLoopGroup bossGroup;
    private EventLoopGroup workerGroup;
    private Channel serverChannel;
    private ScheduledFuture<?> acknowledgementTask;
    private volatile boolean running;

    public AliveNettyServer(AliveServerProperties properties, ClientRegistry clientRegistry) {
        this.properties = properties;
        this.clientRegistry = clientRegistry;
    }

    @Override
    public void start() {
        bossGroup = new NioEventLoopGroup(1);
        workerGroup = new NioEventLoopGroup();

        ServerBootstrap bootstrap = new ServerBootstrap()
                .group(bossGroup, workerGroup)
                .channel(NioServerSocketChannel.class)
                .childOption(ChannelOption.SO_KEEPALIVE, true)
                .childHandler(new ChannelInitializer<SocketChannel>() {
                    @Override
                    protected void initChannel(SocketChannel channel) {
                        ChannelPipeline pipeline = channel.pipeline();
                        pipeline.addLast(new LineBasedFrameDecoder(1024));
                        pipeline.addLast(new StringDecoder(CharsetUtil.UTF_8));
                        pipeline.addLast(new StringEncoder(CharsetUtil.UTF_8));
                        pipeline.addLast(new ClientConnectionHandler(clientRegistry));
                    }
                });

        try {
            ChannelFuture bindFuture = bootstrap.bind(properties.port()).sync();
            serverChannel = bindFuture.channel();
            scheduleAcknowledgements();
            running = true;
            log.info("Alive acknowledgement server listening on tcp://localhost:{}", properties.port());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            stop();
            throw new IllegalStateException("Interrupted while starting Netty server", ex);
        }
    }

    @Override
    public void stop() {
        if (acknowledgementTask != null) {
            acknowledgementTask.cancel(false);
        }
        closeChannel(serverChannel);
        clientRegistry.closeAll();
        shutdownGroup(workerGroup);
        shutdownGroup(bossGroup);
        running = false;
        log.info("Alive acknowledgement server stopped");
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    private void scheduleAcknowledgements() {
        long intervalMillis = properties.acknowledgementInterval().toMillis();
        if (intervalMillis <= 0) {
            throw new IllegalArgumentException("alive.server.acknowledgement-interval must be greater than zero");
        }
        acknowledgementTask = workerGroup.next().scheduleAtFixedRate(
                this::sendAcknowledgementToEveryClient,
                intervalMillis,
                intervalMillis,
                TimeUnit.MILLISECONDS
        );
    }

    private void sendAcknowledgementToEveryClient() {
        String acknowledgement = "ACK serverAlive=true time=" + Instant.now() + "\n";
        int delivered = clientRegistry.broadcast(acknowledgement);
        log.info("Sent alive acknowledgement to {} client(s)", delivered);
    }

    private void closeChannel(Channel channel) {
        if (channel != null) {
            channel.close().awaitUninterruptibly();
        }
    }

    private void shutdownGroup(EventLoopGroup group) {
        if (group != null) {
            Future<?> shutdown = group.shutdownGracefully();
            shutdown.awaitUninterruptibly();
        }
    }
}

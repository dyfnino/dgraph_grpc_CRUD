package com.visionvera.vnos.vcms;

import net.devh.boot.grpc.client.inject.GrpcClient;

import java.nio.channels.Channel;

public class MyTest {

    @GrpcClient("")
    private Channel channel;
}

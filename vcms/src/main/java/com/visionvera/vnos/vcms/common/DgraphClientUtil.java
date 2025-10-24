package com.visionvera.vnos.vcms.common;

import io.dgraph.DgraphClient;
import io.dgraph.DgraphGrpc;
import io.grpc.*;
import io.grpc.stub.MetadataUtils;
import org.springframework.stereotype.Component;

public class DgraphClientUtil {

    private static final String DGRAPH_ADDRESS = "10.1.68.60";
    //private static final String DGRAPH_ADDRESS = "192.168.75.128";
    private static final int DGRAPH_PORT = 9080;

    public static DgraphClient createDgraphClient(boolean withAuthHeader)
    {
        ManagedChannel managedChannel = ManagedChannelBuilder.forAddress(DGRAPH_ADDRESS, DGRAPH_PORT).usePlaintext().build();
        DgraphGrpc.DgraphStub dgraphStub = DgraphGrpc.newStub(managedChannel);
        if (withAuthHeader) {
            Metadata metadata = new Metadata();
            metadata.put(
                    Metadata.Key.of("auth-token", Metadata.ASCII_STRING_MARSHALLER), "the-auth-token-value");
            dgraphStub = MetadataUtils.attachHeaders(dgraphStub, metadata);
        }
        return new DgraphClient(dgraphStub);
    }
}

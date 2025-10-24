package com.visionvera.vnos.vcms.component;

import com.visionvera.vnos.newvcms.InstanceServiceGrpc;
import com.visionvera.vnos.oauth2.AuthServiceGrpc;
import com.visionvera.vnos.vfile.FileServiceGrpc;
import io.dgraph.DgraphClient;
import io.dgraph.DgraphGrpc;
import io.grpc.*;
import io.grpc.stub.AbstractStub;
import io.grpc.stub.MetadataUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * @name com.visionvera.vnos.vcms.component.grpcClient
 * @author tanxianchen
 * @date 2022/7/27
 */

@Component
public class GrpcClient {
    @Value("${dgraph.host}")
    private String dgraphHost;

    @Value("${vfile.service.host}")
    private String vfileHost;

    @Value("${instance.service.host}")
    private String instanceHost;
    @Value("${oauth2.service.host}")
    private String oAuth2Host;

    @Bean
    public DgraphClient dgraphClient() {
        ManagedChannel channel = ManagedChannelBuilder.forTarget(dgraphHost).usePlaintext().build();
        DgraphGrpc.DgraphStub stub = DgraphGrpc.newStub(channel);
        return new DgraphClient(stub);
    }

    @Bean
    public FileServiceGrpc.FileServiceBlockingStub fileServiceBlockingStub() {
        ManagedChannel managedChannel = ManagedChannelBuilder.forTarget(vfileHost).usePlaintext().build();
        return FileServiceGrpc.newBlockingStub(managedChannel);
    }
    @Bean
    public AuthServiceGrpc.AuthServiceBlockingStub oAuth2ServiceBlockingStub() {
        ManagedChannel managedChannel = ManagedChannelBuilder.forTarget(oAuth2Host).usePlaintext().build();
        return AuthServiceGrpc.newBlockingStub(managedChannel);
    }

    @Bean
    public InstanceServiceGrpc.InstanceServiceBlockingStub instanceServiceBlockingStub() {
        ManagedChannel channel = ManagedChannelBuilder.forTarget(instanceHost).usePlaintext().build();
        InstanceServiceGrpc.InstanceServiceBlockingStub blockingStub = InstanceServiceGrpc.newBlockingStub(channel);
        Metadata.Key<String> referer = Metadata.Key.of("referer", Metadata.ASCII_STRING_MARSHALLER);
        Metadata metadata = new Metadata();
        metadata.put(referer, "/login/");
        return blockingStub.withInterceptors(MetadataUtils.newAttachHeadersInterceptor(metadata));
    }

    private static <T extends AbstractStub<T>> T attachHeaders(T stub, final Map<String, String> headerMap) {
        Metadata extraHeaders = new Metadata();
        if (headerMap != null) {
            for (String key : headerMap.keySet()) {
                Metadata.Key<String> customHeadKey = Metadata.Key.of(key, Metadata.ASCII_STRING_MARSHALLER);
                extraHeaders.put(customHeadKey, headerMap.get(key));
            }
        }
        return MetadataUtils.attachHeaders(stub, extraHeaders);
    }
}

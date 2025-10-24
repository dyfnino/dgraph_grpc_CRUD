package com.visionvera.vnos.vcms.interceptor;

import com.visionvera.vnos.oauth2.AuthRequest;
import com.visionvera.vnos.oauth2.AuthResponse;
import com.visionvera.vnos.oauth2.AuthServiceGrpc;
import com.visionvera.vnos.vcms.entities.RequestStruct;
import io.grpc.*;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.interceptor.GrpcGlobalServerInterceptor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.ObjectUtils;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Grpc拦截器
 *
 * @author Lu
 */
@Slf4j(topic = "grpcInterceptor")
@GrpcGlobalServerInterceptor
@Component
public class GrpcInterceptor implements ServerInterceptor{
    @Autowired
    private AuthServiceGrpc.AuthServiceBlockingStub authService;

    @Autowired
    private RequestStruct requestStruct;

    @Override
    public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(ServerCall<ReqT, RespT> call, Metadata headers, ServerCallHandler<ReqT, RespT> next) {
        ServerCall<ReqT, RespT> serverCall = new ForwardingServerCall.SimpleForwardingServerCall<ReqT, RespT>(call) {

            @Override
            public void close(Status status, Metadata trailers) {
                try {
                    super.close(status, trailers);
                } catch (Exception e) {
                    log.info("关闭GrpcInterceptor close: headers:{}---status:{}",headers,status);
                }
            }
        };
        //鉴权
//        AuthResponse auth = auth(headers);
//        if (auth.getCode() != 200) {
//            serverCall.close(Status.PERMISSION_DENIED.withDescription(auth.getMessage()),headers);
//            return next.startCall(serverCall, headers);
//        }
        addHeaders(headers);
        return next.startCall(serverCall, headers);
    }


    private AuthResponse auth(Metadata headers) {
        Map<String, String> headerMap = headers.keys().stream().collect(Collectors.toMap(Function.identity(), k -> getHeaderValue(k, headers)));
        return authService.auth(AuthRequest.newBuilder().putAllHeader(headerMap).build());

    }

    public void addHeaders(Metadata headers) {
        Map<String, String> headerMap = headers.keys().stream().collect(Collectors.toMap(Function.identity(), k -> getHeaderValue(k,headers)));
        log.info("GrpcInterceptor-addHeaders:{}",headerMap);
        String token = headers.get(Metadata.Key.of("token", Metadata.ASCII_STRING_MARSHALLER));
        String productId = headers.get(Metadata.Key.of("product-id", Metadata.ASCII_STRING_MARSHALLER));
        String username = headers.get(Metadata.Key.of("user-name", Metadata.ASCII_STRING_MARSHALLER));
        if (!StringUtils.isBlank(token)) {
            requestStruct.setToken(token);
        }
        if (!StringUtils.isBlank(productId)) {
            requestStruct.setProductId(productId);
        }
        if (!StringUtils.isBlank(username)) {
            requestStruct.setUserName(username);
        }
        if (!ObjectUtils.isEmpty(headerMap)) {
            requestStruct.setHeaderMap(headerMap);
        }
    }

    public String getHeaderValue(String key, Metadata headers) {
        try {
            String val = headers.get(Metadata.Key.of(key, Metadata.ASCII_STRING_MARSHALLER));
            return StringUtils.isBlank(val) ? "" : val;
        } catch (Exception e) {
            return "";
        }
    }
}
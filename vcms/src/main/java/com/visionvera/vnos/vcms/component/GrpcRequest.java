package com.visionvera.vnos.vcms.component;

import com.visionvera.vnos.vcms.entities.RequestStruct;
import net.devh.boot.grpc.server.scope.GrpcRequestScope;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Scope;
import org.springframework.context.annotation.ScopedProxyMode;
import org.springframework.stereotype.Component;

/**
 * @author lzc
 * @date 2022/11/16
 * @description
 */

@Component
public class GrpcRequest {
    @Bean
    @Scope(scopeName = GrpcRequestScope.GRPC_REQUEST_SCOPE_NAME,proxyMode = ScopedProxyMode.TARGET_CLASS)
    RequestStruct requestStruct(){
        return new RequestStruct();
    }
}

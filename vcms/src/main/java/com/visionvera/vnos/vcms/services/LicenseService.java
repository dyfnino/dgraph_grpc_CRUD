package com.visionvera.vnos.vcms.services;

import com.visionvera.vnos.license.License;
import com.visionvera.vnos.license.LicenseServiceGrpc;
import com.visionvera.vnos.newvcms.InstanceServiceGrpc;
import io.grpc.stub.StreamObserver;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;

import javax.annotation.Resource;

/**
 * @author tanxianchen
 * @name com.visionvera.vnos.vcms.services
 * @date 2023/6/9
 */
@Slf4j(topic = "LicenseServiceLog")
@GrpcService
public class LicenseService extends LicenseServiceGrpc.LicenseServiceImplBase {
    /**
     * <pre>
     * 导入信息
     * </pre>
     */
    @Override
    public void importLicense(License.LicenseInfo request, StreamObserver<License.Response> responseObserver) {
        License.Response.Builder responseBuilder = License.Response.newBuilder();
        responseObserver.onNext(responseBuilder.build());
        responseObserver.onCompleted();
    }
}

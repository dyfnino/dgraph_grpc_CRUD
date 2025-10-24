package com.visionvera.vnos.vcms;

import com.google.common.base.Optional;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

import io.dgraph.DgraphClient;
import io.dgraph.DgraphGrpc;
import io.grpc.ManagedChannelBuilder;
import lombok.extern.slf4j.Slf4j;

/**
 * @author suhs
 *
 */
@Slf4j
@EnableScheduling
@SpringBootApplication(scanBasePackages = { "com.visionvera.vnos.vcms" })
public class VcmsApplication {

    public static void main(String[] args) {
		 
		 
		SpringApplication app = new SpringApplication(VcmsApplication.class);
		log.debug("系统启动.....");

		app.run(args);
	}
}

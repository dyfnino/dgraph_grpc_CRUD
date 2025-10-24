package com.visionvera.vnos.vcms.entities;

import org.apache.commons.lang3.StringUtils;
import org.springframework.util.ObjectUtils;

import java.util.HashMap;
import java.util.Objects;

/**
 * @author Lu
 */
public class RequestBO {
    private static final ThreadLocal<RequestStruct> REQUEST_THREADLOCAL = new ThreadLocal<>();

    public static void set(RequestStruct requestStruct){
        REQUEST_THREADLOCAL.set(requestStruct);
    }

    public static RequestStruct get(){
        RequestStruct requestStruct = REQUEST_THREADLOCAL.get();
        if(ObjectUtils.isEmpty(requestStruct)){
            requestStruct = new RequestStruct();
        }
        if(StringUtils.isEmpty(requestStruct.getProductId())){
            requestStruct.setProductId("");
        }
        if(StringUtils.isBlank(requestStruct.getToken())){
            requestStruct.setToken("");
        }
        if(ObjectUtils.isEmpty(requestStruct.getHeaderMap())){
            requestStruct.setHeaderMap(new HashMap<>());
        }
        return requestStruct;
    }

    public static void remove(){
        REQUEST_THREADLOCAL.remove();
    }
}

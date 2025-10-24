package com.visionvera.vnos.vcms.entities;

import org.apache.commons.collections4.MapUtils;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.Map;

/**
 * @author Lu
 */
public class RequestStruct {
    private String token;
    private String productId;
    private String userName;
    private Map<String,String> headerMap;

    public RequestStruct() {
    }

    public RequestStruct(String token, String productId, String userName, Map<String, String> headerMap) {
        this.token = token;
        this.productId = productId;
        this.userName = userName;
        this.headerMap = headerMap;
    }

    public String getToken() {
        if (!StringUtils.hasText(token)){
            return "";
        }
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getProductId() {
        if (!StringUtils.hasText(productId)){
            return "";
        }
        return productId;
    }

    public void setProductId(String productId) {
        this.productId = productId;
    }

    public String getUserName() {
        if (!StringUtils.hasText(userName)){
            return "";
        }
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public Map<String, String> getHeaderMap() {
        if(MapUtils.isEmpty(headerMap)){
            return new HashMap<>();
        }
        return headerMap;
    }

    public void setHeaderMap(Map<String, String> headerMap) {
        this.headerMap = headerMap;
    }

    @Override
    public String toString() {
        return "RequestStruct{" +
                "token='" + token + '\'' +
                ", productId='" + productId + '\'' +
                ", userName='" + userName + '\'' +
                ", headerMap=" + headerMap +
                '}';
    }
}

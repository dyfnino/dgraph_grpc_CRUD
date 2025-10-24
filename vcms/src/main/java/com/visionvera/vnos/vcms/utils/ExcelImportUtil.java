package com.visionvera.vnos.vcms.utils;

import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.commons.lang3.tuple.Triple;
import org.apache.poi.hssf.usermodel.HSSFCell;
import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.ss.usermodel.CellBase;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author lzc
 * @date 2022/11/24
 * @description
 */
@Slf4j
@Component
public class ExcelImportUtil {
    @Resource
    private InstanceUtil instanceUtil;

    private List<String> userType = List.of(
            "userlisttype.loginAccount",
            "userlisttype.username",
            "userlisttype.RoleType",
            "userlisttype.phone",
            "userlisttype.loginType",
            "userlisttype.region",
            "userlisttype.loginPassword",
            "userlisttype.ldapServer"
    );

    public Triple<Boolean, List<Map<String, Object>>, String> XssfImportUsers(XSSFSheet xssfSheet) {
        List<Map<String, Object>> list = new ArrayList<>();
        Map<String, String> roleMap = instanceUtil.findRoleMap();
        if (xssfSheet.getLastRowNum() > 1) {
            for (int rowNum = 2; rowNum <= xssfSheet.getLastRowNum(); rowNum++) {
                Map<String, Object> userMap = new HashMap<>();
                userMap.put("uid","_:user"+rowNum);
                userMap.put("instance.isa", List.of("userlisttype"));
                userMap.put("instance.state","1");
                userMap.put("userlisttype.state","1");
                userMap.put("userlisttype.status","1");
                xssfSheet.getRow(0).getCell(0).getCellType();
                short lastCellNum = xssfSheet.getRow(rowNum).getLastCellNum();
                List<Map<String,Object>> client = new ArrayList<>();
                for (int cellNum = 0; cellNum < lastCellNum; cellNum++) {
                    XSSFCell cell = xssfSheet.getRow(rowNum).getCell(cellNum);
                    if (isEmptyCell(cell)) {
                        userMap.put(userType.get(cellNum), "");
                        continue;
                    }
                    Map<String,Object> thirdUserMap = new HashMap<>();
                    String value = getValue(xssfSheet.getRow(rowNum).getCell(cellNum));
                    String type = userType.get(cellNum);
                    thirdUserMap.put("uid","_:client"+rowNum);
                    thirdUserMap.put("ClientUser.status","1");
                    thirdUserMap.put("instance.isa", List.of("ClientUser"));
                    if("userlisttype.ldapServer".equals(type)){
                        thirdUserMap.put("ClientUser.ClientSystem","ldap");
                        thirdUserMap.put("ClientUser.ldapServer",value);
                        client.add(thirdUserMap);
                        continue;
                    }
                    if("userlisttype.loginType".equals(type)){
                        if("UKEY".equals(value)){
                            thirdUserMap.put("ClientUser.ClientSystem","ukey");
                            client.add(thirdUserMap);
                        }
                        if("password".equals(value)) {
                            thirdUserMap.put("ClientUser.ClientSystem","password");
                            client.add(thirdUserMap);
                        }

                    }
                    //用户角色uid列表
                    if ("userlisttype.RoleType".equals(type)) {
                        List<Map<String, String>> userRoleIds =Optional.of(Arrays.stream(value.split("[,，]")).map(roleMap::get).filter(StringUtils::hasText).map(this::roles).collect(Collectors.toList())).get();
                        userMap.put(userType.get(cellNum), userRoleIds);
                        continue;
                    }
                    //密码加密
                    if ("userlisttype.loginPassword".equals(type)) {
                        userMap.put(userType.get(cellNum), DigestUtils.md5Hex(value));
                        continue;
                    }
                    userMap.put(userType.get(cellNum), value);
                    log.info(type);
                }
                userMap.put("userlisttype.ClientUser",client);
                list.add(userMap);
            }
            //xssfSheet
        }
        boolean result = instanceUtil.importUsers(JSONObject.toJSONString(list));

        return Triple.of(result, list, result?"成功":"失败");
    }

    public Map<String,String> roles(String uid){
        Map<String, String> map = new HashMap<>();
        map.put("uid",uid);
        return map;
    }

    public Triple<Boolean, List<Map<String, Object>>, String> HssfImportUsers(HSSFSheet hssfSheet) {
        List<Map<String, Object>> list = new ArrayList<>();
        Map<String, String> roleMap = instanceUtil.findRoleMap();
        if (hssfSheet.getLastRowNum() > 1) {
            for (int rowNum = 2; rowNum <= hssfSheet.getLastRowNum(); rowNum++) {
                Map<String, Object> userMap = new HashMap<>();
                userMap.put("uid","_:user"+rowNum);
                userMap.put("instance.isa", List.of("userlisttype"));
                userMap.put("instance.state","1");
                userMap.put("userlisttype.state","1");
                userMap.put("userlisttype.status","1");
                hssfSheet.getRow(0).getCell(0).getCellType();
                short lastCellNum = hssfSheet.getRow(rowNum).getLastCellNum();
                List<Map<String,Object>> client = new ArrayList<>();

                for (int cellNum = 0; cellNum < lastCellNum; cellNum++) {
                    HSSFCell cell = hssfSheet.getRow(rowNum).getCell(cellNum);
                    if (isEmptyCell(cell)) {
                        userMap.put(userType.get(cellNum), "");
                        continue;
                    }
                    Map<String,Object> thirdUserMap = new HashMap<>();

                    String value = getValue(hssfSheet.getRow(rowNum).getCell(cellNum));
                    String type = userType.get(cellNum);
                    thirdUserMap.put("uid","_:client"+rowNum);
                    thirdUserMap.put("ClientUser.status","1");
                    thirdUserMap.put("instance.isa", List.of("ClientUser"));
                    if("userlisttype.ldapServer".equals(type)){
                        thirdUserMap.put("ClientUser.ClientSystem","ldap");
                        thirdUserMap.put("ClientUser.ldapServer",value);
                        client.add(thirdUserMap);
                        continue;
                    }
                    if("userlisttype.loginType".equals(type)){
                        if("UKEY".equals(value)){
                            thirdUserMap.put("ClientUser.ClientSystem","ukey");
                            client.add(thirdUserMap);
                        }
                        if("password".equals(value)) {
                            thirdUserMap.put("ClientUser.ClientSystem","password");
                            client.add(thirdUserMap);
                        }

                    }
                    //用户角色uid列表
                    if ("userlisttype.RoleType".equals(type)) {
                        List<Map<String, String>> userRoleIds =Optional.of(Arrays.stream(value.split("[,，]")).map(roleMap::get).filter(StringUtils::hasText).map(this::roles).collect(Collectors.toList())).get();
                        userMap.put(userType.get(cellNum), userRoleIds);
                        continue;
                    }
                    //密码加密
                    if ("userlisttype.loginPassword".equals(type)) {
                        userMap.put(userType.get(cellNum), DigestUtils.md5Hex(value));
                        continue;
                    }
                    userMap.put(userType.get(cellNum), value);
                    log.info(type);
                }
                userMap.put("userlisttype.ClientUser",client);
                list.add(userMap);
            }
            //xssfSheet
        }
        boolean result = instanceUtil.importUsers(JSONObject.toJSONString(list));

        return Triple.of(result, list, result?"成功":"失败");

    }

    private String getValue(XSSFCell xssfCell) {
        if (xssfCell.getCellType() == CellType.BOOLEAN) {
            // 返回布尔类型的值
            return String.valueOf(xssfCell.getBooleanCellValue());
        } else if (xssfCell.getCellType() == CellType.NUMERIC) {
            // 返回数值类型的值
            return String.valueOf(xssfCell.getRawValue());

        } else {
            // 返回字符串类型的值
            return String.valueOf(xssfCell.getStringCellValue());
        }
    }
    private String getValue(HSSFCell xssfCell) {
        if (xssfCell.getCellType() == CellType.BOOLEAN) {
            // 返回布尔类型的值
            return String.valueOf(xssfCell.getBooleanCellValue());
        } else if (xssfCell.getCellType() == CellType.NUMERIC) {
            // 返回数值类型的值
            return String.valueOf(xssfCell.getNumericCellValue());

        } else {
            // 返回字符串类型的值
            return String.valueOf(xssfCell.getStringCellValue());
        }
    }

    public static boolean isEmptyCell(CellBase cell) {
        return cell == null || cell.getCellType().equals(CellType.BLANK);
    }

}

package com.visionvera.vnos.vcms.utils;

import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.commons.lang3.tuple.Triple;
import org.apache.poi.hssf.usermodel.HSSFRow;
import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.io.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @author tanxianchen
 * @name com.visionvera.vnos.vcms.utils
 * @date 2022/7/27
 */

@Slf4j(topic = "parseFileLog")
@Component
public class ParseFileUtil {

    @Resource
    InstanceUtil instanceUtil;
    @Resource
    ExcelImportUtil excelImportUtil;

    @Value("${vfile.download.path}")
    private String filePath;

    /**
     * @param fileName -
     * @return
     * @desc
     * @author tanxianchen
     * @date 2022/8/2
     */
    public Triple<Boolean, List<Map<String, Object>>, String> readExcelFile(String fileName) {
        List<Map<String, Object>> list = new ArrayList<>();
        boolean flag = true;
        String message = "";
        String prefix = fileName.substring(fileName.lastIndexOf(".") + 1);
        if (!"xlsx".equals(prefix) && !"xls".equals(prefix)) {
            flag = false;
            message = "文件类型不符";
            log.info("文件类型不符: {}", fileName);
        }
        if (flag) {
            try {
                InputStream inputStream = new FileInputStream(fileName);
                if ("xlsx".equals(prefix)) {
                    XSSFWorkbook xssfWorkbook = new XSSFWorkbook(inputStream);
                    // 循环工作表Sheet
                    for (int numSheet = 0; numSheet < xssfWorkbook.getNumberOfSheets(); numSheet++) {
                        XSSFSheet xssfSheet = xssfWorkbook.getSheetAt(numSheet);
                        if (xssfSheet == null) {
                            continue;
                        }
                        // 读取模型标识
                        String identifier = convertIdentifier(xssfSheet.getRow(0).getCell(0).toString());
                        if("用户信息导入".equalsIgnoreCase(xssfSheet.getRow(0).getCell(0).toString())){
                            return excelImportUtil.XssfImportUsers(xssfSheet);
                        }
                        // 读取文件头
                        XSSFRow headRow = xssfSheet.getRow(1);
                        List<Map<String, String>> headList = revertHeadList(headRow, identifier);
                        // 循环行Row
                        if (xssfSheet.getLastRowNum() > 1) {
                            for (int rowNum = 2; rowNum <= xssfSheet.getLastRowNum(); rowNum++) {
                                Map<String, Object> rowMap = new HashMap<>();
                                Map<String, Object> relMap = new HashMap<>();
                                XSSFRow xssfRow = xssfSheet.getRow(rowNum);
                                if (xssfRow == null) {
                                    continue;
                                }
                                String relation = "";
                                String sourceIdentifier = "";
                                String targetIdentifier;
                                int rel = 0;
                                for (int colNum = 0; colNum < headRow.getLastCellNum(); colNum++) {
                                    String key = headList.get(colNum).keySet().iterator().next();
                                    if (headList.get(colNum).containsKey("relation") || StringUtils.isNotBlank(relation)) {
                                        if (StringUtils.isBlank(relation)) {
                                            relation = headList.get(colNum).get("relation");
                                        } else {
                                            targetIdentifier = headList.get(colNum).get(key).substring(0, headList.get(colNum).get(key).lastIndexOf("."));
                                            if (sourceIdentifier.equals(relation.substring(0, relation.lastIndexOf(".")))) {
                                                Triple<Boolean, String, Integer> checkRes = instanceUtil.checkRelation(relation, sourceIdentifier, targetIdentifier);
                                                if (checkRes.getLeft()) {
                                                    rel = 1;
                                                }
                                            } else {
                                                Triple<Boolean, String, Integer> checkRes = instanceUtil.checkRelation(relation, targetIdentifier, sourceIdentifier);
                                                if (checkRes.getLeft()) {
                                                    rel = 2;
                                                }
                                            }
                                            if (!relMap.containsKey(targetIdentifier + ".status")) {
                                                relMap.put(targetIdentifier + ".status", "1");
                                            }
                                            if (!relMap.containsKey("instance.identifier")) {
                                                relMap.put("instance.identifier", targetIdentifier);
                                            }
                                            if (!relMap.containsKey("instance.isa")) {
                                                relMap.put("instance.isa", JSONObject.toJSONString(new String[]{targetIdentifier}));
                                            }
                                            relMap.put(key, getValue(xssfRow.getCell(colNum)));
                                        }
                                    } else {
                                        if (headList.get(colNum).get(key).lastIndexOf(".") > -1) {
                                            sourceIdentifier = headList.get(colNum).get(key).substring(0, headList.get(colNum).get(key).lastIndexOf("."));
                                        }
                                        if (!rowMap.containsKey(sourceIdentifier + ".status")) {
                                            rowMap.put(sourceIdentifier + ".status", "1");
                                        }
                                        if (!rowMap.containsKey("instance.identifier")) {
                                            rowMap.put("instance.identifier", sourceIdentifier);
                                        }
                                        if (!rowMap.containsKey("instance.isa")) {
                                            rowMap.put("instance.isa", JSONObject.toJSONString(new String[]{sourceIdentifier}));
                                        }
                                        if (Objects.nonNull(xssfRow.getCell(colNum))) {
                                            rowMap.put(headList.get(colNum).get(key), getValue(xssfRow.getCell(colNum)));
                                        }
                                    }
                                }
                                if (StringUtils.isNotBlank(relation) && !relMap.isEmpty()) {
                                    if (rel == 2) {
                                        relMap.put(relation, rowMap);
                                    } else {
                                        rowMap.put(relation, relMap);
                                    }
                                }
                                if (rel == 2) {
                                    list.add(relMap);
                                } else {
                                    list.add(rowMap);
                                }
                            }
                        }
                    }
                } else {
                    HSSFWorkbook hssfWorkbook = new HSSFWorkbook(inputStream);
                    // 循环工作表Sheet
                    for (int numSheet = 0; numSheet < hssfWorkbook.getNumberOfSheets(); numSheet++) {
                        HSSFSheet hssfSheet = hssfWorkbook.getSheetAt(numSheet);
                        if (hssfSheet == null) {
                            continue;
                        }
                        // 读取模型标识
                        if("用户信息导入".equalsIgnoreCase(hssfSheet.getRow(0).getCell(0).toString())){
                            return excelImportUtil.HssfImportUsers(hssfSheet);
                        }
                        // 读取文件头
                        HSSFRow headRow = hssfSheet.getRow(1);
                        String identifier = convertIdentifier(hssfSheet.getRow(0).getCell(0).toString());
                        if("userlisttype".equalsIgnoreCase(hssfSheet.getRow(0).getCell(0).toString())){
                            return excelImportUtil.HssfImportUsers(hssfSheet);
                        }
                        List<Map<String, String>> headList = revertHeadList(headRow, identifier);
                        // 循环行Row
                        if (hssfSheet.getLastRowNum() > 1) {
                            for (int rowNum = 2; rowNum <= hssfSheet.getLastRowNum(); rowNum++) {
                                Map<String, Object> rowMap = new HashMap<>();
                                Map<String, Object> relMap = new HashMap<>();
                                HSSFRow xssfRow = hssfSheet.getRow(rowNum);
                                if (xssfRow == null) {
                                    continue;
                                }
                                String relation = "";
                                String sourceIdentifier = "";
                                String targetIdentifier;
                                int rel = 0;
                                for (int colNum = 0; colNum < headRow.getLastCellNum(); colNum++) {
                                    String key = headList.get(colNum).keySet().iterator().next();
                                    if (headList.get(colNum).containsKey("relation") || StringUtils.isNotBlank(relation)) {
                                        if (StringUtils.isBlank(relation)) {
                                            relation = headList.get(colNum).get("relation");
                                        } else {
                                            targetIdentifier = headList.get(colNum).get(key).substring(0, headList.get(colNum).get(key).lastIndexOf("."));
                                            if (sourceIdentifier.equals(relation.substring(0, relation.lastIndexOf(".")))) {
                                                Triple<Boolean, String, Integer> checkRes = instanceUtil.checkRelation(relation, sourceIdentifier, targetIdentifier);
                                                if (checkRes.getLeft()) {
                                                    rel = 1;
                                                }
                                            } else {
                                                Triple<Boolean, String, Integer> checkRes = instanceUtil.checkRelation(relation, targetIdentifier, sourceIdentifier);
                                                if (checkRes.getLeft()) {
                                                    rel = 2;
                                                }
                                            }
                                            if (!relMap.containsKey(targetIdentifier + ".status")) {
                                                relMap.put(targetIdentifier + ".status", "1");
                                            }
                                            if (!relMap.containsKey("instance.identifier")) {
                                                relMap.put("instance.identifier", targetIdentifier);
                                            }
                                            if (!relMap.containsKey("instance.isa")) {
                                                relMap.put("instance.isa", JSONObject.toJSONString(new String[]{targetIdentifier}));
                                            }
                                            relMap.put(key, getValue(xssfRow.getCell(colNum)));
                                        }
                                    } else {
                                        if (headList.get(colNum).get(key).lastIndexOf(".") > -1) {
                                            sourceIdentifier = headList.get(colNum).get(key).substring(0, headList.get(colNum).get(key).lastIndexOf("."));
                                        }
                                        if (!rowMap.containsKey(sourceIdentifier + ".status")) {
                                            rowMap.put(sourceIdentifier + ".status", "1");
                                        }
                                        if (!rowMap.containsKey("instance.identifier")) {
                                            rowMap.put("instance.identifier", sourceIdentifier);
                                        }
                                        if (!rowMap.containsKey("instance.isa")) {
                                            rowMap.put("instance.isa", JSONObject.toJSONString(new String[]{sourceIdentifier}));
                                        }
                                        if (Objects.nonNull(xssfRow.getCell(colNum))) {
                                            rowMap.put(headList.get(colNum).get(key), getValue(xssfRow.getCell(colNum)));
                                        }
                                    }
                                }
                                if (StringUtils.isNotBlank(relation) && !relMap.isEmpty()) {
                                    if (rel == 2) {
                                        relMap.put(relation, rowMap);
                                    } else {
                                        rowMap.put(relation, relMap);
                                    }
                                }
                                if (rel == 2) {
                                    list.add(relMap);
                                } else {
                                    list.add(rowMap);
                                }
                            }
                        }
                    }
                }
            } catch (Exception e) {
                flag = false;
                message = e.getMessage();
                log.error("读取Excel失败: {}", e.getMessage());
            }
        }

        return Triple.of(flag, list, message);
    }

    public Pair<Boolean, String> writeExcel(List<Map<String, String>> mapList) {
        boolean flag;
        String message;
        long time = System.currentTimeMillis();
        String fileName = filePath + time + "-Result.xlsx";
        try {
            XSSFWorkbook xssfWorkbook = new XSSFWorkbook();
            XSSFSheet xssfSheet = xssfWorkbook.createSheet();
            int length = mapList.get(0).keySet().size();

            CellStyle cellStyle = xssfWorkbook.createCellStyle();
            Font font = xssfWorkbook.createFont();
            font.setColor(Font.COLOR_NORMAL);
            font.setBold(true);
            font.setFontName("微软雅黑");
            cellStyle.setFont(font);
            cellStyle.setAlignment(HorizontalAlignment.CENTER);
            cellStyle.setBorderBottom(BorderStyle.THIN);
            cellStyle.setBorderTop(BorderStyle.THIN);
            cellStyle.setBorderLeft(BorderStyle.THIN);
            cellStyle.setBorderRight(BorderStyle.THIN);

            CellRangeAddress rangeAddress = new CellRangeAddress(0, 0, 0, length - 1);
            xssfSheet.addMergedRegion(rangeAddress);
            XSSFRow desRow = xssfSheet.createRow(0);
            desRow.createCell(0).setCellValue("导出结果");
            desRow.getCell(0).setCellStyle(cellStyle);
            XSSFRow headRow = xssfSheet.createRow(1);
            xssfSheet.setDefaultColumnWidth(20);
            List<Map<String, String>> header = getHeadList(mapList.get(0).keySet());
            for (int i = 0; i < length; i++) {
                headRow.createCell(i).setCellValue(header.get(i).values().stream().iterator().next());
                headRow.getCell(i).setCellStyle(cellStyle);
            }

            for (int i = 0; i < mapList.size(); i++) {
                XSSFRow dataRow = xssfSheet.createRow(2 + i);
                Map<String, String> stringMap = mapList.get(i);
                for (int j = 0; j < length; j++) {
                    String key = header.get(j).keySet().stream().iterator().next();
                    dataRow.createCell(j).setCellValue(stringMap.getOrDefault(key, ""));
                }
            }
            File path = new File(filePath);
            if (!path.exists()) {
                path.mkdir();
            }
            File f = new File(fileName);
            if (f.exists()) {
                f.delete();
                f.createNewFile();
            } else {
                f.createNewFile();
            }
            FileOutputStream outputStream = new FileOutputStream(f);
            xssfWorkbook.write(outputStream);
            outputStream.close();
            return Pair.of(true, fileName);
        } catch (Exception e) {
            flag = false;
            message = e.getMessage();
            log.error("写入Excel失败: {}", e.getMessage());
        }
        return Pair.of(flag, message);
    }

    private List<Map<String, String>> getHeadList(Set<String> headSet) {
        List<Map<String, String>> mapList = new ArrayList<>();
        for (int i = 0; i < headSet.size(); i++) {
            mapList.add(null);
        }
        Iterator<String> iterator = headSet.stream().iterator();
        while (iterator.hasNext()) {
            String name = iterator.next();
            Map<String, String> mapRel = instanceUtil.convertExcelColumn(name, "devicetype", false);
            Map<String, String> map = new HashMap<>();
            if (mapRel.isEmpty()) {
                map.put(name, name);
                mapList.add(map);
            } else {
                String vcmsName = mapRel.getOrDefault("ExcelConvertType.vcmsName", "");
                String excelName = mapRel.getOrDefault("ExcelConvertType.excelName", "");
                map.put(vcmsName, excelName);
                mapList.set(Integer.parseInt(mapRel.get("ExcelConvertType.index")), map);
            }
        }
        return mapList;
    }


    private List<Map<String, String>> revertHeadList(Row headRow, String identifier) {
        List<Map<String, String>> list = new ArrayList<>();
        for (int colNum = 0; colNum < headRow.getLastCellNum(); colNum++) {
            Map<String, String> map = instanceUtil.convertExcelColumn(headRow.getCell(colNum).toString(), identifier, true);
            Map<String, String> resMap = new HashMap<>();
            if (map.isEmpty()) {
                String convertName = convertName(headRow.getCell(colNum).toString());
                try {
                    String[] split = convertName.split("\\.");
                    resMap.put(split[0], convertName);
                } catch (Exception e) {
                    resMap.put(identifier, convertName);
                }
                list.add(resMap);
            } else {
                String vcmsName = map.get("ExcelConvertType.vcmsName");
                String relation = map.get("ExcelConvertType.relationType");
                if ("1".equals(relation)) {
                    resMap.put("relation", vcmsName);
                    list.add(resMap);
                } else {
                    resMap.put(identifier, vcmsName);
                    list.add(resMap);
                }
            }
        }
        return list;
    }

    private String convertIdentifier(String excelIdentifier) {
        return instanceUtil.getHeadIdentifier(excelIdentifier);
    }

    private String convertName(String name) {
        switch (name) {
            case "设备名称":
                name = "devicetype.name";
                break;
            case "设备类型":
                name = "devicetype.type";
                break;
            case "设备mac地址":
                name = "devicetype.mac";
                break;
            case "登录账号":
                name = "userlisttype.loginAccount";
                break;
            case "用户名":
                name = "userlisttype.username";
                break;
            case "角色":
                name = "userlisttype.role";
                break;
            case "联系电话":
                name = "userlisttype.phone";
                break;
            // 边
            case "登录方式":
                name = "userlisttype.loginType";
                break;
            case "单位":
                name = "userlisttype.region";
                break;
            case "密码":
                name = "userlisttype.loginPassword";
                break;
            // 边
            case "ldap服务器":
                name = "userlisttype.ldapServer";
                break;
            default:
                break;
        }
        ;
        return name;
    }

    public Pair<Boolean, String> setErrors(String fileName, int startRow, List<Map<String, String>> mapList) {
        try {
            InputStream inputStream = new FileInputStream(fileName);
            XSSFWorkbook xssfWorkbook = new XSSFWorkbook(inputStream);
            // 循环工作表Sheet
            for (int numSheet = 0; numSheet < xssfWorkbook.getNumberOfSheets(); numSheet++) {
                XSSFSheet xssfSheet = xssfWorkbook.getSheetAt(numSheet);
                if (xssfSheet == null) {
                    continue;
                }
                // 读取文件头
                XSSFRow headRow = xssfSheet.getRow(1);
                int length = headRow.getLastCellNum();
                if (startRow > 0) {
                    length = length - 2;
                }
                if (startRow == 0) {
                    CellStyle cellStyle = xssfWorkbook.createCellStyle();
                    Font font = xssfWorkbook.createFont();
                    font.setColor(Font.COLOR_RED);
                    font.setBold(true);
                    font.setFontName("微软雅黑");
                    cellStyle.setFont(font);
                    cellStyle.setBorderBottom(BorderStyle.THIN);
                    cellStyle.setBorderTop(BorderStyle.THIN);
                    cellStyle.setBorderLeft(BorderStyle.THIN);
                    cellStyle.setBorderRight(BorderStyle.THIN);
                    XSSFCell xssfCellOpt = headRow.createCell(length);
                    xssfCellOpt.setCellValue("操作结果");
                    xssfCellOpt.setCellStyle(cellStyle);
                    XSSFCell xssfCellRes = headRow.createCell(length + 1);
                    xssfCellRes.setCellValue("失败原因");
                    xssfCellRes.setCellStyle(cellStyle);
                    xssfSheet.removeMergedRegion(0);
                    CellRangeAddress rangeAddress = new CellRangeAddress(0, 0, 0, length + 1);
                    xssfSheet.addMergedRegion(rangeAddress);
                }
                // 循环行Row
                int beginRow = startRow + 2;
                AtomicInteger count = new AtomicInteger(0);
                for (int rowNum = beginRow; rowNum <= (beginRow + mapList.size()); rowNum++) {
                    if (count.get() < mapList.size()) {
                        Map<String, String> map = mapList.get(count.get());
                        XSSFRow xssfRow = xssfSheet.getRow(rowNum);
                        xssfRow.createCell(length).setCellValue(map.get("result"));
                        xssfRow.createCell(length + 1).setCellValue(map.get("reason"));
                    }
                    count.addAndGet(1);
                }
            }
            FileOutputStream outputStream = new FileOutputStream(fileName);
            xssfWorkbook.write(outputStream);
            outputStream.close();
            return Pair.of(true, fileName);
        } catch (IOException e) {
            log.error("生成Excel失败: {}", e.getMessage());
            return Pair.of(false, e.getMessage());
        }
    }

    /**
     * @param xssfCell -
     * @return -
     * @desc 获取Excel值
     * @author tanxianchen
     * @date 2022/7/29
     */
    private String getValue(CellBase xssfCell) {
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
}
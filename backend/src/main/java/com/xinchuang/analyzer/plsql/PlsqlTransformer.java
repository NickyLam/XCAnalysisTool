package com.xinchuang.analyzer.plsql;

import com.xinchuang.analyzer.plsql.model.PlsqlTransformation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@Slf4j
public class PlsqlTransformer {

    private static final Pattern NVL_PATTERN = Pattern.compile("\\bNVL\\s*\\(([^,]+),\\s*([^)]+)\\)", Pattern.CASE_INSENSITIVE);
    private static final Pattern DECODE_PATTERN = Pattern.compile("\\bDECODE\\s*\\(([^)]+)\\)", Pattern.CASE_INSENSITIVE);

    public PlsqlTransformation transform(String plsqlCode) {
        List<String> warnings = new ArrayList<>();
        String transformed = plsqlCode;

        transformed = transformNvl(transformed);
        transformed = transformDecode(transformed);

        if (plsqlCode.contains("PRAGMA AUTONOMOUS_TRANSACTION")) {
            warnings.add("自治事务需要人工审核");
        }
        if (plsqlCode.contains("PIPELINED")) {
            warnings.add("管道函数需要人工审核");
        }
        if (plsqlCode.contains("REF CURSOR")) {
            warnings.add("REF CURSOR 需要人工审核");
        }

        return PlsqlTransformation.builder()
            .originalCode(plsqlCode)
            .transformedCode(transformed)
            .rule("ORACLE_TO_DAMENG")
            .lineNumber(1)
            .warnings(warnings)
            .build();
    }

    private String transformNvl(String sql) {
        Matcher matcher = NVL_PATTERN.matcher(sql);
        return matcher.replaceAll("COALESCE($1, $2)");
    }

    private String transformDecode(String sql) {
        Matcher matcher = DECODE_PATTERN.matcher(sql);
        if (matcher.find()) {
            return matcher.replaceAll("CASE $1 END");
        }
        return sql;
    }
}

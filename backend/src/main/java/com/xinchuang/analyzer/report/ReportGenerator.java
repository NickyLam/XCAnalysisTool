package com.xinchuang.analyzer.report;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class ReportGenerator {

    public byte[] generatePdf(String projectName, String summary) {
        log.info("Generating PDF report for: {}", projectName);
        
        String content = String.format("""
            信创改造分析报告
            ================
            
            项目：%s
            日期: 2026-03-14
            
            概要:
            %s
            
            详细分析结果请参考各模块输出。
            """, projectName, summary);
        
        return content.getBytes();
    }
}

package com.xinchuang.aspect;

import com.xinchuang.annotation.Auditable;
import com.xinchuang.model.AuditLog;
import com.xinchuang.repository.AuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
public class AuditAspect {

    private final AuditLogRepository auditLogRepository;

    @Around("@annotation(auditable)")
    public Object logAudit(ProceedingJoinPoint pjp, Auditable auditable) throws Throwable {
        ServletRequestAttributes attributes =
            (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = attributes.getRequest();

        String username = SecurityContextHolder.getContext().getAuthentication() != null
            ? SecurityContextHolder.getContext().getAuthentication().getName()
            : "anonymous";

        AuditLog auditLog = AuditLog.builder()
            .action(auditable.action())
            .resourceType(auditable.resourceType())
            .requestIp(request.getRemoteAddr())
            .userAgent(request.getHeader("User-Agent"))
            .status(AuditLog.AuditStatus.SUCCESS)
            .build();

        try {
            Object result = pjp.proceed();
            auditLogRepository.save(auditLog);
            return result;
        } catch (Exception e) {
            AuditLog failedLog = AuditLog.builder()
                .action(auditable.action())
                .resourceType(auditable.resourceType())
                .requestIp(request.getRemoteAddr())
                .userAgent(request.getHeader("User-Agent"))
                .status(AuditLog.AuditStatus.FAILURE)
                .details("{\"error\":\"" + e.getMessage() + "\"}")
                .build();
            auditLogRepository.save(failedLog);
            throw e;
        }
    }
}

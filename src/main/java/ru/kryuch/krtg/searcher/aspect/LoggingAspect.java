package ru.kryuch.krtg.searcher.aspect;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Aspect
@Component
@Slf4j
public class LoggingAspect {

    @Around("execution(* ru.kryuch.krtg.searcher.integration.tg.TelegramPythonClient.*(..))")
    public Object logTelegramClient(ProceedingJoinPoint joinPoint) throws Throwable {
        String className = joinPoint.getTarget().getClass().getSimpleName();
        String methodName = joinPoint.getSignature().getName();

        log.info("{}.{} (request = {})", className, methodName, oneLine(Arrays.toString(joinPoint.getArgs())));

        try {
            Object result = joinPoint.proceed();
            log.info("{}.{} (response = {})", className, methodName, oneLine(String.valueOf(result)));
            return result;
        } catch (Exception e) {
            log.error("{}.{} failed: {}", className, methodName, oneLine(e.getMessage()), e);
            throw e;
        }
    }

    private static String oneLine(String s) {
        return s == null ? "null" : s.replaceAll("\\s*[\\r\\n]+\\s*", " ");
    }
}
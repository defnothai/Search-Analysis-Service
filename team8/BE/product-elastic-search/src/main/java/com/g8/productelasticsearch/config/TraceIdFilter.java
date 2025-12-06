package com.g8.productelasticsearch.config;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.UUID;

@Component  // Filter ở tầng web: đảm bảo mỗi request có một traceId trong MDC
public class TraceIdFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        // Lấy traceId từ header (nếu client gửi xuống) hoặc tự sinh UUID
        String incoming = ((HttpServletRequest) request).getHeader("x-trace-id");
        String traceId = incoming != null ? incoming : UUID.randomUUID().toString();

        // Đưa traceId vào MDC để các lớp dưới (service/logging) truy xuất được
        MDC.put("traceId", traceId);
        try {
            chain.doFilter(request, response); // tiếp tục chuỗi filter/handler
        } finally {
            MDC.remove("traceId"); // dọn MDC để tránh rò rỉ giữa các request
        }
    }
}

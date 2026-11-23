
package com.sarthak.aiattendance.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler) throws Exception {

        String path = request.getRequestURI();

        HttpSession session = request.getSession(false);

        String role = session == null
                ? null
                : (String) session.getAttribute("role");

        boolean teacherRoute =
                path.startsWith("/teacher/")
                        || path.startsWith("/subjects")
                        || path.startsWith("/attendance");

        boolean studentRoute =
                path.equals("/enroll")
                        || path.startsWith("/student/")
                        || path.startsWith("/student-attendance");

        if (teacherRoute && !"TEACHER".equals(role)) {
            response.sendRedirect("/login");
            return false;
        }

        if (studentRoute && !"STUDENT".equals(role)) {
            response.sendRedirect("/login");
            return false;
        }

        return true;
    }
}

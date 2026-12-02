package com.dsc5003.fooddelivery.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * SPA fallback for the packaged (--prod) build. Vite handles history fallback in dev; when the
 * frontend build is served by Spring Boot, deep links must return index.html instead of 404.
 */
@Controller
public class SpaForwardController {

    @GetMapping({
            "/login",
            "/cart",
            "/checkout",
            "/orders",
            "/orders/{id}",
            "/address",
            "/me",
            "/admin",
            "/admin/login",
            "/admin/dashboard",
            "/admin/orders",
            "/admin/sales",
            "/admin/categories",
            "/admin/dishes",
            "/admin/setmeals",
            "/admin/employees",
            "/admin/users"
    })
    public String forwardToIndex() {
        return "forward:/index.html";
    }
}

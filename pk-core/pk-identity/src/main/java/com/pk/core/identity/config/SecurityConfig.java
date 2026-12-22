package com.pk.core.identity.config;

import com.pk.core.model.constant.admin.UrlAdminConstant;
import com.pk.core.model.constant.UrlConstant;
import com.pk.core.model.constant.UrlIdentConstant;
import com.pk.core.identity.security.handler.AccessDeniedHandlerImpl;
import com.pk.core.identity.security.handler.AuthEntryPoint;
import com.pk.core.identity.security.jwt.JwtPrincipalConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfigurationSource;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   CorsConfigurationSource cors,
                                                   JwtPrincipalConverter jwtConverter,
                                                   AuthEntryPoint authEntryPoint,
                                                   AccessDeniedHandlerImpl accessDeniedHandler) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(c -> c.configurationSource(cors))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(v1(UrlIdentConstant.Auth.BASE + "/**")).permitAll()
                        // Luồng SĐT + OTP theo spec FE (resolve-phone, đăng ký 3 bước, quên/đặt lại mật khẩu):
                        // công khai vì lúc gọi chưa có token. Chỉ POST - StorefrontAuthRest không có GET nào.
                        .requestMatchers(HttpMethod.POST, v1(UrlIdentConstant.StorefrontAuth.BASE + "/**")).permitAll()
                        // Yêu thích (/storefront/product/customer/wishlist): bắt buộc đăng nhập. PHẢI đứng TRƯỚC rule GET
                        // công khai của Product.BASE bên dưới (Spring Security khớp rule đầu tiên trùng).
                        .requestMatchers(v1(UrlConstant.Wishlist.BASE + "/**")).authenticated()
                        // Lịch sử tìm kiếm của tài khoản: bắt buộc đăng nhập, cũng PHẢI đứng trước rule GET công khai của Product.BASE.
                        .requestMatchers(v1(UrlConstant.Product.SEARCH + "/history"), v1(UrlConstant.Product.SEARCH + "/history/**")).authenticated()
                        // Đánh giá theo đơn / đơn đã review: bắt buộc đăng nhập (đặt TRƯỚC GET Product.BASE công khai).
                        .requestMatchers(HttpMethod.GET,
                                v1(UrlConstant.Product.REVIEWS + "/my/**"),
                                v1(UrlConstant.Product.REVIEWS + "/order/**")).authenticated()
                        .requestMatchers(HttpMethod.POST, v1(UrlConstant.Product.REVIEWS),
                                v1(UrlConstant.Product.REVIEWS + "/**")).authenticated()
                        .requestMatchers(HttpMethod.PUT, v1(UrlConstant.Product.REVIEWS + "/**")).authenticated()
                        .requestMatchers(HttpMethod.DELETE, v1(UrlConstant.Product.REVIEWS + "/**")).authenticated()
                        // Giỏ hàng: công khai cho khách vãng lai (header X-Guest-Cart-Id); gộp giỏ vào tài khoản thì bắt buộc
                        // đăng nhập - rule merge cụ thể đặt TRƯỚC rule chung.
                        .requestMatchers(HttpMethod.POST, v1(UrlConstant.Cart.BASE + "/merge")).authenticated()
                        .requestMatchers(v1(UrlConstant.Cart.BASE), v1(UrlConstant.Cart.BASE + "/**")).permitAll()
                        // Storefront đọc catalog: công khai, không cần đăng nhập (xem document/09-tong-hop-api-fe.md mục C)
                        .requestMatchers(HttpMethod.GET, v1(UrlConstant.Product.BASE + "/**")).permitAll()
                        // AI: feedback và lịch sử phiên bắt buộc đăng nhập (đặt TRƯỚC permitAll).
                        // Gợi ý stylist công khai. Checkout quote (mục D) spec ghi "Không cần" nhưng
                        // thiết kế ở đây dùng addressId đã lưu (giống OrderRest.create), không hỗ trợ khách
                        // vãng lai gửi địa chỉ rời rạc - CỐ Ý bắt buộc đăng nhập (anyRequest bên dưới).
                        .requestMatchers(HttpMethod.POST, v1(UrlConstant.Ai.STYLIST_FEEDBACK)).authenticated()
                        .requestMatchers(HttpMethod.GET, v1(UrlConstant.Ai.STYLIST_SESSIONS)).authenticated()
                        .requestMatchers(HttpMethod.POST, v1(UrlConstant.Ai.ASSISTANT)).permitAll()
                        .requestMatchers(HttpMethod.POST, v1(UrlConstant.Ai.STYLIST_RECOMMENDATIONS)).permitAll()
                        .requestMatchers(HttpMethod.POST, v1(UrlConstant.Ai.STYLIST_TRY_ON)).permitAll()
                        .requestMatchers(HttpMethod.GET, v1(UrlConstant.Badge.BASE)).permitAll()
                        .requestMatchers(HttpMethod.GET, v1(UrlConstant.PreOrder.CURRENT)).permitAll()
                        // CMS storefront (trang đã PUBLISHED theo slug) và render banner theo vị trí: công khai, chỉ GET.
                        // Khách gửi yêu cầu (báo khi có hàng / hỗ trợ đơn / nhận tin): công khai, chỉ POST.
                        .requestMatchers(HttpMethod.POST, v1(UrlConstant.CustomerRequest.BASE + "/**")).permitAll()
                        .requestMatchers(HttpMethod.GET, v1(UrlConstant.Cms.PAGES + "/**"), v1(UrlConstant.Cms.SITE_LAYOUT), v1(UrlConstant.Cms.NAVIGATION + "/**"), v1(UrlConstant.Cms.NAVIGATION)).permitAll()
                        .requestMatchers(HttpMethod.GET, v1(UrlConstant.Banner.PLACEMENTS_BY_CODE + "/**"), v1(UrlConstant.Banner.PRODUCT_LIST)).permitAll()
                        // Khách vãng lai: đặt hàng, báo giá, tra cứu đơn (mã đơn + SĐT) không cần đăng nhập.
                        .requestMatchers(HttpMethod.POST, v1(UrlConstant.Order.GUEST), v1(UrlConstant.Checkout.QUOTE_GUEST)).permitAll()
                        .requestMatchers(HttpMethod.GET, v1(UrlConstant.Order.GUEST + "/*")).permitAll()
                        // Đổi trả: khách vãng lai được gọi API, service kiểm tra SĐT của đơn vãng lai.
                        .requestMatchers(v1(UrlConstant.OrderReturnClient.BASE),
                                v1(UrlConstant.OrderReturnClient.BASE + "/**")).permitAll()
                        // File ảnh/video đã upload: công khai, chỉ GET.
                        .requestMatchers(HttpMethod.GET, v1(UrlConstant.Storefront.FILES + "/**")).permitAll()
                        // File riêng tư (CSV import/export): chỉ GET, tự xác thực bằng chữ ký + hạn trong query (exp, sig).
                        .requestMatchers(HttpMethod.GET, v1(UrlConstant.Storefront.PRIVATE_FILES + "/**")).permitAll()
                        // MoMo: start và return không có Bearer. IPN xác thực bằng HMAC.
                        .requestMatchers(HttpMethod.POST, v1(UrlConstant.Payment.BASE + "/payos/start")).permitAll()
                        .requestMatchers(HttpMethod.GET, v1(UrlConstant.Payment.BASE + "/payos/return")).permitAll()
                        .requestMatchers(HttpMethod.GET, v1(UrlConstant.Payment.BASE + "/payos/cancel")).permitAll()
                        .requestMatchers(HttpMethod.POST, v1(UrlConstant.Payment.BASE + "/payos/webhook")).permitAll()
                        // Webhook GHN: không JWT; verify GHN_WEBHOOK_TOKEN trong GhnRest nếu cấu hình.
                        .requestMatchers(HttpMethod.POST, v1(UrlConstant.Ghn.WEBHOOK)).permitAll()
                        // Master-data tỉnh/phường GHN v3: công khai (checkout + form địa chỉ).
                        .requestMatchers(HttpMethod.GET, v1(UrlConstant.Location.PROVINCES),
                                v1(UrlConstant.Location.PROVINCES + "/**")).permitAll()
                        // Webhook cổng thanh toán: không có Bearer token, tự xác thực bằng chữ ký (mục F)
                        .requestMatchers(HttpMethod.POST, v1(UrlConstant.Payment.BASE + "/**")).permitAll()
                        .requestMatchers("/actuator/health/**", "/actuator/info").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/actuator/**").hasRole("ADMIN")
                        // Admin (Rest ở pk-api gói api.rest.admin, hằng route UrlAdminConstant đặt ở
                        // pk-model, gói constant.admin - cùng chỗ UrlConstant/UrlIdentConstant - xem
                        // RULE-CODE.md mục "Admin tách riêng: constant đặt ở pk-model", 2026-09-29,
                        // sửa lần 3 trong ngày): route login công khai (chưa có token lúc gọi), MỌI
                        // route admin còn lại bắt buộc role ADMIN. pk-identity vốn đã phụ thuộc pk-model
                        // nên gọi thẳng UrlAdminConstant được, không cần constant trung gian. Đặt SAU
                        // rule /actuator/** cụ thể hơn nhưng TRƯỚC anyRequest() mặc định, đúng thứ tự
                        // matcher cụ thể -> rộng dần của Spring Security.
                        .requestMatchers(HttpMethod.POST, v1(UrlAdminConstant.Auth.LOGIN)).permitAll()
                        // Domain roles: PIM / CMS / Promotion / OMS / WMS / CS (ADMIN/ROOT toàn quyền).
                        // Rule cụ thể đặt TRƯỚC catch-all "/admin/**".
                        .requestMatchers(v1(UrlAdminConstant.Common.BASE + "/auth/**"))
                        .hasAnyRole("ROOT", "ADMIN", "PIM_MANAGER", "CMS_MANAGER", "PROMOTION_MANAGER",
                                "OMS_MANAGER", "WMS_MANAGER", "CS_MANAGER",
                                "CATALOG_MANAGER", "ORDER_MANAGER")
                        // Matrix phân quyền trang: chỉ ROOT.
                        .requestMatchers(v1(UrlAdminConstant.Access.PERMISSION_PAGES),
                                v1(UrlAdminConstant.Access.USERS + "/*/page-permissions"))
                        .hasRole("ROOT")
                        // Upload media dùng chung PIM + CMS + Promotion.
                        .requestMatchers(v1(UrlAdminConstant.Catalog.UPLOAD))
                        .hasAnyRole("ROOT", "ADMIN", "PIM_MANAGER", "CMS_MANAGER", "PROMOTION_MANAGER",
                                "CATALOG_MANAGER")
                        // PIM — catalog / import-export SP / duyệt đánh giá.
                        .requestMatchers(v1(UrlAdminConstant.Common.BASE + "/catalog/**"),
                                v1(UrlAdminConstant.Common.BASE + "/ie/**"),
                                v1(UrlAdminConstant.Common.BASE + "/product-reviews/**"))
                        .hasAnyRole("ROOT", "ADMIN", "PIM_MANAGER", "CATALOG_MANAGER")
                        // CMS — trang, navigation, banner, badge.
                        .requestMatchers(v1(UrlAdminConstant.Common.BASE + "/cms/**"),
                                v1(UrlAdminConstant.Common.BASE + "/banner/**"),
                                v1(UrlAdminConstant.Common.BASE + "/badge-templates/**"),
                                v1(UrlAdminConstant.Common.BASE + "/badge-flow/**"))
                        .hasAnyRole("ROOT", "ADMIN", "CMS_MANAGER", "CATALOG_MANAGER")
                        // Promotion — chiến dịch / voucher.
                        .requestMatchers(v1(UrlAdminConstant.Common.BASE + "/promotions/**"),
                                v1(UrlAdminConstant.Common.BASE + "/vouchers/**"))
                        .hasAnyRole("ROOT", "ADMIN", "PROMOTION_MANAGER", "CATALOG_MANAGER")
                        // OMS — đơn, đổi trả, KH, dashboard, pre-order.
                        .requestMatchers(v1(UrlAdminConstant.Common.BASE + "/orders/**"),
                                v1(UrlAdminConstant.Common.BASE + "/order-returns/**"),
                                v1(UrlAdminConstant.Common.BASE + "/dashboard/**"),
                                v1(UrlAdminConstant.Common.BASE + "/customers/**"),
                                v1(UrlAdminConstant.Common.BASE + "/pre-orders/**"))
                        .hasAnyRole("ROOT", "ADMIN", "OMS_MANAGER", "ORDER_MANAGER")
                        // WMS — tồn kho.
                        .requestMatchers(v1(UrlAdminConstant.Common.BASE + "/inventory/**"))
                        .hasAnyRole("ROOT", "ADMIN", "WMS_MANAGER", "ORDER_MANAGER")
                        // CS — yêu cầu khách hàng.
                        .requestMatchers(v1(UrlAdminConstant.Common.BASE + "/customer-request/**"))
                        .hasAnyRole("ROOT", "ADMIN", "CS_MANAGER", "ORDER_MANAGER")
                        .requestMatchers(v1(UrlAdminConstant.Common.BASE + "/**")).hasAnyRole("ROOT", "ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter))
                        .authenticationEntryPoint(authEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler));
        return http.build();
    }

    /** Gắn tiền tố /api/v1: Rest gắn bằng @RequestMapping(UrlConstant.Common.API + UrlConstant.Common.VERSION), còn các hằng route là đường dẫn tương đối. */
    private static String v1(String relativePath) {
        return UrlConstant.Common.API + UrlConstant.Common.VERSION + relativePath;
    }
}

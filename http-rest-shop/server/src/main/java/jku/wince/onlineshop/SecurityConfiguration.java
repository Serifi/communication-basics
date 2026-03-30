package jku.wince.onlineshop;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;

import static org.springframework.security.config.Customizer.withDefaults;

@Configuration
public class SecurityConfiguration {
    @Bean
    public UserDetailsService userDetailsService(){
        final UserDetails admin = User.builder()
                .username("admin")
                .password("{bcrypt}$2a$10$/B8s9kmacx1NTNFRzc0HbeyQR4EdpAIzQO/Riw6j/9jJ0inTinv3W")
                .roles("A").build();
        final UserDetails employee = User.builder()
                .username("employee")
                .password("{bcrypt}$2a$10$/B8s9kmacx1NTNFRzc0HbeyQR4EdpAIzQO/Riw6j/9jJ0inTinv3W")
                .roles("E").build();
        final UserDetails customer = User.builder()
                .username("customer")
                .password("{bcrypt}$2a$10$/B8s9kmacx1NTNFRzc0HbeyQR4EdpAIzQO/Riw6j/9jJ0inTinv3W")
                .roles("C").build();
        return new InMemoryUserDetailsManager(admin, employee, customer);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    public AuthenticationEntryPoint authenticationEntryPoint() {
        return new CustomAuthenticationEntryPoint();
    }

    @Bean
    public AccessDeniedHandler accessDeniedHandler() {
        return new CustomAccessDeniedHandler();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.exceptionHandling()
                .authenticationEntryPoint(authenticationEntryPoint())
                .accessDeniedHandler(accessDeniedHandler());
        http.authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.GET, "/orders").hasAnyRole("A", "E")
                .requestMatchers(HttpMethod.GET, "/ordersByCustomer").authenticated()
                .requestMatchers(HttpMethod.POST, "/createOrder").authenticated()
                .requestMatchers(HttpMethod.PUT, "/cancelOrder/{id}").authenticated()
                .requestMatchers(HttpMethod.PUT, "/setStatus/{id}").hasAnyRole("A", "E")
                .requestMatchers(HttpMethod.DELETE, "/deleteOrder/{id}").hasAnyRole("A")
                .requestMatchers(HttpMethod.DELETE, "/deleteAllOrders").hasAnyRole("A")
                .anyRequest().authenticated()
        ).httpBasic(withDefaults());
        http.sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS);
        http.csrf().disable();
        return http.build();
    }

    private static class CustomAuthenticationEntryPoint implements AuthenticationEntryPoint {

        @Override
        public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authException) throws IOException {
            if (request.getUserPrincipal() == null) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.getWriter().write("Log in to access!");
            }
        }
    }

    private static class CustomAccessDeniedHandler implements AccessDeniedHandler {

        @Override
        public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException accessDeniedException) throws IOException, ServletException {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.getWriter().write("Unauthorized access!");
        }
    }
}
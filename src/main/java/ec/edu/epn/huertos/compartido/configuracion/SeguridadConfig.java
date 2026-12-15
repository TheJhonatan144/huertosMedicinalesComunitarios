package ec.edu.epn.huertos.compartido.configuracion;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Primera línea de control de acceso (por URL y rol). La autorización por comunidad y recurso
 * se repite en los servicios; ocultar un botón nunca sustituye estas comprobaciones.
 */
@Configuration
public class SeguridadConfig {

    @Bean
    SecurityFilterChain cadenaDeFiltros(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/foro", "/foro/temas/{temaId}").permitAll()
                        .requestMatchers(HttpMethod.POST, "/comunidades/*/solicitar-eliminacion").authenticated()
                        .requestMatchers("/", "/mapa", "/ranking", "/glosario-shuar", "/fases-lunares", "/comunidades/**", "/api/publico/**",
                                "/login", "/registro", "/error", "/css/**", "/js/**", "/img/**", "/vendor/**", "/favicon.ico",
                                "/actuator/health/**").permitAll()
                        .requestMatchers("/admin/comunidades/**").hasRole("ADMIN_COMUNIDADES")
                        .requestMatchers(HttpMethod.GET, "/gestor/plantas/catalogo/nueva",
                                "/gestor/plantas/catalogo/*/editar").hasRole("ADMIN_MINISTERIO_SALUD")
                        .requestMatchers(HttpMethod.POST, "/gestor/plantas/catalogo",
                                "/gestor/plantas/catalogo/*").hasRole("ADMIN_MINISTERIO_SALUD")
                        .requestMatchers(HttpMethod.GET, "/gestor/plantas/catalogo",
                                "/gestor/plantas/catalogo/*", "/gestor/plantas/catalogo/*/foto")
                                .hasAnyRole("GESTOR_HUERTO", "ADMIN_MINISTERIO_SALUD")
                        .requestMatchers(HttpMethod.POST, "/gestor/plantas").denyAll()
                        .requestMatchers("/gestor/**").hasRole("GESTOR_HUERTO")
                        .requestMatchers("/participante/**").hasRole("PARTICIPANTE")
                        .requestMatchers("/revision/**").hasRole("ADMIN_MINISTERIO_SALUD")
                        .requestMatchers("/admin-tecnico/**").hasRole("ADMIN_TECNICO")
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/panel", true)
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/?sesionCerrada"))
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp.policyDirectives(
                                "default-src 'self'; img-src 'self' data: https://tile.openstreetmap.org https://*.tile.openstreetmap.org; "
                                        + "style-src 'self' 'unsafe-inline'; script-src 'self'; "
                                        + "frame-ancestors 'none'; form-action 'self'"))
                        .referrerPolicy(ref -> ref.policy(
                                org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter
                                        .ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN)));
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}

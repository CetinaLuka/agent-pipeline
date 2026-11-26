package si.podjetje.potninalogi.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import si.podjetje.potninalogi.dto.NapakaDto;
import si.podjetje.potninalogi.repo.UporabnikRepository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public UserDetailsService userDetailsService(UporabnikRepository uporabniki) {
        return email -> uporabniki.findByEmailIgnoreCase(email)
                .map(u -> User.withUsername(u.getEmail())
                        .password(u.getGesloHash())
                        .roles(u.getVloga().name())
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Uporabnik ne obstaja."));
    }

    @Bean
    public AuthenticationManager authenticationManager(UserDetailsService uds, PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(uds);
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, ObjectMapper mapper,
                                           SecurityContextRepository contextRepository) throws Exception {
        http
                // API uporablja sejni piškotek s SameSite=Strict in JSON telesa.
                .csrf(csrf -> csrf.disable())
                .securityContext(sc -> sc.securityContextRepository(contextRepository))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .formLogin(f -> f.disable())
                .httpBasic(b -> b.disable())
                .logout(l -> l.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/logout").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/nalogi").hasRole("ZAPOSLENI")
                        .requestMatchers(HttpMethod.POST, "/api/nalogi/*/porocilo").hasRole("ZAPOSLENI")
                        .requestMatchers(HttpMethod.POST,
                                "/api/nalogi/*/potrditev", "/api/nalogi/*/zavrnitev", "/api/nalogi/*/povracilo",
                                "/api/nalogi/*/povracilo/zavrnitev")
                        .hasRole("POTRJEVALEC")
                        .requestMatchers("/api/**").authenticated()
                        // zgrajeni frontend, ki ga streže ista aplikacija (en artefakt za testno okolje in produkcijo)
                        .requestMatchers(HttpMethod.GET, "/", "/index.html", "/assets/**").permitAll()
                        .anyRequest().denyAll())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> pisi(res, mapper, HttpStatus.UNAUTHORIZED,
                                "Za dostop se morate prijaviti."))
                        .accessDeniedHandler((req, res, ex) -> pisi(res, mapper, HttpStatus.FORBIDDEN,
                                "Za to dejanje nimate pravic.")));
        return http.build();
    }

    private static void pisi(HttpServletResponse res, ObjectMapper mapper, HttpStatus status, String sporocilo)
            throws IOException {
        res.setStatus(status.value());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding(StandardCharsets.UTF_8.name());
        mapper.writeValue(res.getOutputStream(), new NapakaDto(sporocilo, null));
    }
}

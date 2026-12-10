package testflow.TestFlow.infrastructure.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, RestUsernamePasswordAuthenticationFilter filter) throws Exception{
        http
                .csrf(AbstractHttpConfigurer::disable)
                .securityContext(context -> context.requireExplicitSave(false))
                .authorizeHttpRequests( auth -> auth
                        .requestMatchers("/api/auth/login").permitAll()
                        .anyRequest().authenticated())//Todos os request precisa ser autenticado

                .addFilterAt(filter, UsernamePasswordAuthenticationFilter.class);
//                .formLogin(Customizer.withDefaults());//Autenticação sera feita pelo form login
        return http.build();
    }

    //por hora em memorio dps em banco
    @Bean
    UserDetailsService userDetailService(PasswordEncoder passwordEncoder){
        UserDetails qaTester = User.withUsername("tester")
                .password(passwordEncoder.encode("1234"))
                .roles("QA_TESTER")
                .build();

        UserDetails supervisor = User.withUsername("supervisor")
                .password(passwordEncoder.encode("12345"))
                .roles("SUPERVISOR")
                .build();

        return new InMemoryUserDetailsManager(qaTester, supervisor);
    }

    @Bean
    PasswordEncoder passwordEncoder(){
        return new BCryptPasswordEncoder();
    }
}

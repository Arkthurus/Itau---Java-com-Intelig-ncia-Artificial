package testflow.TestFlow.infrastructure.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception{
        http
                .authorizeHttpRequests( auth -> auth
                        .anyRequest().authenticated())//Todos os request precisa ser autenticado
                .formLogin(Customizer.withDefaults());//Autenticação sera feita pelo form login
        return http.build();
    }

    //por hora em memorio dps em banco
//    @Bean
//    UserDetailsService userDetailService(){
////        UserDetails user = User.withDefaultPasswordEncoder()
//    }
}

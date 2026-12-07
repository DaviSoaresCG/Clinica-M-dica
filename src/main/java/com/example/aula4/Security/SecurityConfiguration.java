package com.example.aula4.Security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import static org.springframework.security.config.Customizer.withDefaults;

@Configuration // classe de configuração
@EnableWebSecurity // indica que serão definidas configurações personalizadas de segurança
public class SecurityConfiguration {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/css/**", "/js/**", "/images/**").permitAll()
                        .requestMatchers("/pacientes/form", "/pacientes/save").hasRole("SECRETARIA")
                        .requestMatchers("/pacientes/remove/**").hasRole("ADMIN")
                        .requestMatchers(
                                "/pacientes/list",
                                "/pacientes/edit/**",
                                "/pacientes/update"
                        ).hasAnyRole("ADMIN", "SECRETARIA")
                        .requestMatchers("/pacientes/historico/**", "/pacientes/meu-historico").authenticated()
                        .requestMatchers("/valores/**").hasAnyRole("ADMIN", "SECRETARIA")
                        .requestMatchers("/medicos/form", "/medicos/save").hasRole("SECRETARIA")
                        .requestMatchers("/medicos/remove/**").hasRole("ADMIN")
                        .requestMatchers(
                                "/medicos/list",
                                "/medicos/edit/**",
                                "/medicos/update"
                        ).hasAnyRole("ADMIN", "SECRETARIA")
                        .requestMatchers("/medicos/historico/**", "/medicos/meu-historico")
                        .hasAnyRole("ADMIN", "SECRETARIA", "MEDICO")
                        .requestMatchers(
                                "/secretarias/edit/**",
                                "/secretarias/update",
                                "/secretarias/remove/**"
                        ).hasRole("ADMIN")
                        .requestMatchers(
                                "/secretarias/list",
                                "/secretarias/form",
                                "/secretarias/save"
                        ).hasAnyRole("ADMIN", "SECRETARIA")
                        .requestMatchers(
                                "/consultas/form",
                                "/consultas/save",
                                "/consultas/edit/**",
                                "/consultas/update",
                                "/consultas/remove/**"
                        ).hasAnyRole("ADMIN", "SECRETARIA")
                        .requestMatchers(
                                "/agendas/form",
                                "/agendas/save",
                                "/agendas/list"
                        ).hasAnyRole("ADMIN", "SECRETARIA", "MEDICO")
                        .requestMatchers("/agendas/disponiveis").authenticated()
                        .requestMatchers("/agendamentos/confirmar/**")
                        .hasAnyRole("ADMIN", "SECRETARIA")
                        .requestMatchers(
                                "/agendamentos/novo/**",
                                "/agendamentos/agendar",
                                "/agendamentos/cancelar/**"
                        ).hasAnyRole("ADMIN", "SECRETARIA", "PACIENTE")
                        .requestMatchers("/agendamentos/list").authenticated()
                        .requestMatchers(HttpMethod.POST, "/usuario/dados")
                        .hasAnyRole("PACIENTE", "MEDICO", "SECRETARIA")
                        .anyRequest().authenticated() // demais requisições (/consultas/list, /medicos/list, /usuario/dados, etc.)
                )
                .formLogin(form -> form
                        .loginPage("/login") // URL da página de login que criaremos
                        .defaultSuccessUrl("/consultas/list", true)
                        .permitAll() // a página de login é acessível sem autenticação
                )
                .httpBasic(withDefaults()) // autenticação básica (usuário e senha no cabeçalho HTTP)
                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout")
                        .permitAll()
                )
                .rememberMe(withDefaults()); // mantém o usuário autenticado após fechar o navegador

        return http.build();
    }

    /**
     * Instancia o codificador BCrypt e deixa seu controle sob responsabilidade do Spring.
     * Sempre que o Spring Security precisar codificar ou comparar uma senha, utilizará este bean.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}

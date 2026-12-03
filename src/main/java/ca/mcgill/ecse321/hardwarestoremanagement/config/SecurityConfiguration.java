package ca.mcgill.ecse321.hardwarestoremanagement.config;

import ca.mcgill.ecse321.hardwarestoremanagement.repository.AccountRepository;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

// Decides which HTTP requests may reach the controllers.

@Configuration // Defines security configuration at startup.
public class SecurityConfiguration {
  @Bean // Makes the filter chain available to Spring.
  public SecurityFilterChain securityFilterChain(HttpSecurity http, AccountRepository accounts) throws Exception {
    http.authorizeHttpRequests(authorize -> authorize // Checks requests against these rules.
        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll() // Allows error handling without login.
        .requestMatchers(HttpMethod.GET, "/auth/csrf").permitAll() // Allows clients to get a token before login.
        .requestMatchers(HttpMethod.POST, "/auth/login").permitAll() // Allows anyone to attempt login.
        .requestMatchers(HttpMethod.POST, "/accounts").permitAll()
        .requestMatchers(HttpMethod.GET, "/workshops", "/workshops/*").permitAll()
        .requestMatchers(HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**").permitAll()
        .requestMatchers(HttpMethod.GET, "/tool-types", "/tool-types/*", "/tool-types/*/image", "/tool-types/*/availability", "/tool-types/*/reviews").permitAll()
        .anyRequest().authenticated()) // Requires login for all other requests.
      .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint((request, response, exception) -> response.sendError(HttpServletResponse.SC_UNAUTHORIZED))) // Returns 401 for protected requests without login.
      .logout(logout -> logout.logoutUrl("/auth/logout").logoutSuccessHandler((request, response, authentication) -> response.setStatus(HttpServletResponse.SC_NO_CONTENT)));

    http.addFilterBefore(new AccountSessionFilter(accounts), AuthorizationFilter.class);
    return http.build(); // Builds the filter chain.
  }
}

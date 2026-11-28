package ca.mcgill.ecse321.hardwarestoremanagement.controller;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.LoginRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.AccountDtos;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Account;
import ca.mcgill.ecse321.hardwarestoremanagement.config.AccountSessionIdentity;
import ca.mcgill.ecse321.hardwarestoremanagement.service.LoginService;

@RestController // Handles HTTP requests.
@RequestMapping("/auth") // Gives every endpoint in this class this prefix.
public class LoginController {
  @Autowired
  private LoginService loginService;

  private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository(); // save login info in the http session
  private final CsrfTokenRepository csrfTokenRepository = new HttpSessionCsrfTokenRepository(); // stored csrf token

  @PostMapping("/login") // handles post request
  public AccountDtos.Response login(@Valid @RequestBody LoginRequestDto loginRequest, HttpServletRequest request, HttpServletResponse response) {
    Account account = loginService.authenticate(loginRequest.getUsername(), loginRequest.getPassword());
    UsernamePasswordAuthenticationToken authentication = UsernamePasswordAuthenticationToken.authenticated(account.getUsername(), null, List.of()); // called after login service confirms the password

    authentication.setDetails(new AccountSessionIdentity(account.getId(), account.getAuthenticationVersion()));

    new ChangeSessionIdAuthenticationStrategy().onAuthentication(authentication, request, response); // new session id
    new CsrfAuthenticationStrategy(csrfTokenRepository).onAuthentication(authentication, request, response); // Clears the pre-login CSRF token.
    SecurityContext context = SecurityContextHolder.createEmptyContext();
    context.setAuthentication(authentication);
    SecurityContextHolder.setContext(context);
    securityContextRepository.saveContext(context, request, response);
    request.getSession().setAttribute("accountId", account.getId());

    return new AccountDtos.Response(account);
  }

  @GetMapping("/csrf")
  public CsrfToken csrf(CsrfToken token) {
    return token;
  }
}

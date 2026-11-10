package ca.mcgill.ecse321.hardwarestoremanagement.config;

import ca.mcgill.ecse321.hardwarestoremanagement.repository.AccountRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Rejects stale sessions before authorization, including after a username has been reused. */
public class AccountSessionFilter extends OncePerRequestFilter {
  private final AccountRepository accounts;

  public AccountSessionFilter(AccountRepository accounts) {
    this.accounts = accounts;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    var authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication != null
        && authentication.isAuthenticated()
        && !(authentication instanceof AnonymousAuthenticationToken)) {
      boolean valid = false;
      if (authentication.getDetails() instanceof AccountSessionIdentity identity) {
        var account = accounts.findAccountById(identity.accountId());
        valid =
            account != null
                && account.getAuthenticationVersion() == identity.authenticationVersion()
                && account.getUsername().equals(authentication.getName());
      }
      if (!valid) {
        SecurityContextHolder.clearContext();
        var session = request.getSession(false);
        if (session != null) session.invalidate();
      }
    }
    chain.doFilter(request, response);
  }
}

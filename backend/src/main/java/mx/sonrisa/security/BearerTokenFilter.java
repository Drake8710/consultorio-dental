package mx.sonrisa.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

public class BearerTokenFilter extends OncePerRequestFilter {
    private final TokenService tokens;
    public BearerTokenFilter(TokenService tokens) { this.tokens=tokens; }
    @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException {
        String auth=req.getHeader("Authorization");
        if(auth!=null&&auth.startsWith("Bearer ")) {
            TokenService.Identity identity=tokens.resolve(auth.substring(7));
            if(identity!=null) SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(identity, null, identity.authorities()));
        }
        chain.doFilter(req,res);
    }
}

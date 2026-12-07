package dev.pw2.ws;

import java.time.Duration;
import java.util.Set;
import java.util.logging.Logger;

import org.eclipse.microprofile.jwt.Claims;

import dev.pw2.dto.Dtos;
import dev.pw2.model.Usuario;
import io.micrometer.core.annotation.Counted;
import io.quarkus.elytron.security.common.BcryptUtil;
import io.smallrye.jwt.build.Jwt;
import jakarta.annotation.security.PermitAll;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.NotAuthorizedException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/auth")
@Transactional
public class AuthWS {
    private static final Logger LOGGER = Logger.getLogger(AuthWS.class.getName());

    @POST
    @Path("/login")
    @PermitAll
    @Counted(value = "questhub.logins", description = "Quantidade de tentativas de login")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Dtos.TokenResponse login(@Valid Dtos.LoginRequest req) {
        Usuario usuario = Usuario.find("email", req.email()).firstResult();
        if (usuario == null || !BcryptUtil.matches(req.senha(), usuario.getSenha())) {
            LOGGER.warning("Login inválido para " + req.email());
            throw new NotAuthorizedException("Credenciais inválidas", "Bearer");
        }

        String token = Jwt.issuer("https://localhost:8081")
                .subject(String.valueOf(usuario.id))
                .upn(usuario.getEmail())
                .groups(Set.of("User"))
                .claim(Claims.full_name, usuario.getNome())
                .claim(Claims.email, usuario.getEmail())
                .expiresIn(Duration.ofHours(2))
                .sign();

        LOGGER.info("Login realizado: usuário " + usuario.id);
        return new Dtos.TokenResponse(token);
    }
}

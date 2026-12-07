package dev.pw2.ws;

import java.util.logging.Logger;

import org.eclipse.microprofile.jwt.JsonWebToken;

import dev.pw2.dto.Dtos;
import dev.pw2.model.Pontuacao;
import dev.pw2.model.Usuario;
import io.micrometer.core.annotation.Counted;
import io.quarkus.elytron.security.common.BcryptUtil;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/usuarios")
@Transactional
@Counted(value = "questhub.acessos", description = "Quantidade de acessos ao serviço de usuários")
public class UsuarioWS {
    private static final Logger LOGGER = Logger.getLogger(UsuarioWS.class.getName());

    @Inject
    JsonWebToken jwt;

    @POST
    @PermitAll
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response cadastrar(@Valid Dtos.CadastroRequest req) {
        if (Usuario.count("email", req.email()) > 0) {
            throw new WebApplicationException("E-mail já cadastrado", Response.Status.CONFLICT);
        }
        Usuario usuario = new Usuario();
        usuario.setNome(req.nome());
        usuario.setEmail(req.email());
        usuario.setSenha(BcryptUtil.bcryptHash(req.senha()));
        usuario.persist();

        new Pontuacao(usuario.id, 0).persist();

        LOGGER.info("Usuário cadastrado: " + usuario.id);
        return Response.status(Response.Status.CREATED)
                .entity(new Dtos.PerfilResponse(usuario.id, usuario.getNome(), usuario.getEmail(), 0))
                .build();
    }

    @GET
    @Path("/me")
    @RolesAllowed({ "User" })
    @Produces(MediaType.APPLICATION_JSON)
    public Dtos.PerfilResponse perfil() {
        Long id = Long.valueOf(jwt.getSubject());
        Usuario usuario = Usuario.findById(id);
        if (usuario == null) {
            throw new NotFoundException();
        }
        Pontuacao pontuacao = Pontuacao.findById(id);
        return new Dtos.PerfilResponse(usuario.id, usuario.getNome(), usuario.getEmail(),
                pontuacao == null ? 0 : pontuacao.getPontos());
    }
}

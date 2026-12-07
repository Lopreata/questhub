package dev.pw2.ws;

import java.util.List;
import java.util.logging.Logger;
import java.util.stream.IntStream;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import dev.pw2.dto.Dtos;
import dev.pw2.model.Pontuacao;
import dev.pw2.model.Usuario;
import io.micrometer.core.annotation.Counted;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

@Path("/")
@Transactional
@Counted(value = "questhub.acessos", description = "Quantidade de acessos ao serviço de usuários")
public class PontuacaoWS {
    private static final Logger LOGGER = Logger.getLogger(PontuacaoWS.class.getName());

    @ConfigProperty(name = "questhub.internal-key")
    String internalKey;

    @POST
    @Path("/pontuacao/{usuarioId}/adicionar")
    @PermitAll
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Dtos.PerfilResponse adicionar(@PathParam("usuarioId") Long usuarioId,
            @HeaderParam("X-Internal-Key") String key, @Valid Dtos.PontosRequest req) {
        if (!internalKey.equals(key)) {
            throw new ForbiddenException();
        }
        Usuario usuario = Usuario.findById(usuarioId);
        if (usuario == null) {
            throw new NotFoundException("Usuário inexistente");
        }
        Pontuacao pontuacao = Pontuacao.findById(usuarioId);
        if (pontuacao == null) {
            pontuacao = new Pontuacao(usuarioId, 0);
            pontuacao.persist();
        }
        pontuacao.setPontos(pontuacao.getPontos() + req.pontos());
        LOGGER.info("+" + req.pontos() + " pontos para o usuário " + usuarioId);
        return new Dtos.PerfilResponse(usuario.id, usuario.getNome(), usuario.getEmail(),
                pontuacao.getPontos());
    }

    @GET
    @Path("/ranking")
    @RolesAllowed({ "User" })
    @Produces(MediaType.APPLICATION_JSON)
    public List<Dtos.RankingItem> ranking(@QueryParam("limite") @DefaultValue("10") int limite) {
        List<Pontuacao> top = Pontuacao.<Pontuacao>find("order by pontos desc")
                .page(0, Math.max(1, Math.min(limite, 100))).list();
        return IntStream.range(0, top.size()).mapToObj(i -> {
            Pontuacao p = top.get(i);
            Usuario u = Usuario.findById(p.getUsuarioId());
            return new Dtos.RankingItem(i + 1, p.getUsuarioId(), u == null ? "?" : u.getNome(),
                    p.getPontos());
        }).toList();
    }
}

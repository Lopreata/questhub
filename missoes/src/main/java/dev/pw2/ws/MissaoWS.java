package dev.pw2.ws;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;
import java.util.logging.Logger;

import org.eclipse.microprofile.jwt.JsonWebToken;

import dev.pw2.client.UsuariosGateway;
import dev.pw2.dto.MissaoRequest;
import dev.pw2.model.Conclusao;
import dev.pw2.model.Missao;
import io.micrometer.core.annotation.Counted;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/missoes")
@RolesAllowed({ "User" })
@Produces(MediaType.APPLICATION_JSON)
@Counted(value = "questhub.acessos", description = "Quantidade de acessos ao serviço de missões")
public class MissaoWS {
    private static final Logger LOGGER = Logger.getLogger(MissaoWS.class.getName());

    @Inject
    JsonWebToken jwt;

    @Inject
    UsuariosGateway usuarios;

    @Inject
    MeterRegistry registry;

    @GET
    public List<Missao> listar() {
        return Missao.listAll();
    }

    @GET
    @Path("/{id}")
    public Missao buscar(@PathParam("id") Long id) {
        Missao missao = Missao.findById(id);
        if (missao == null) {
            throw new NotFoundException();
        }
        return missao;
    }

    @POST
    @Transactional
    @Consumes(MediaType.APPLICATION_JSON)
    public Response criar(@Valid MissaoRequest req) {
        Missao missao = new Missao();
        missao.setTitulo(req.titulo());
        missao.setDescricao(req.descricao());
        missao.setRecompensa(req.recompensa());
        missao.persist();
        return Response.created(URI.create("/missoes/" + missao.id)).entity(missao).build();
    }

    @PUT
    @Path("/{id}")
    @Transactional
    @Consumes(MediaType.APPLICATION_JSON)
    public Missao editar(@PathParam("id") Long id, @Valid MissaoRequest req) {
        Missao missao = Missao.findById(id);
        if (missao == null) {
            throw new NotFoundException();
        }
        missao.setTitulo(req.titulo());
        missao.setDescricao(req.descricao());
        missao.setRecompensa(req.recompensa());
        return missao;
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public Response excluir(@PathParam("id") Long id) {
        if (!Missao.deleteById(id)) {
            throw new NotFoundException();
        }
        return Response.noContent().build();
    }

    @GET
    @Path("/historico")
    public List<Conclusao> historico() {
        return Conclusao.list("usuarioId = ?1 order by data desc", usuarioId());
    }

    @POST
    @Path("/{id}/concluir")
    public Response concluir(@PathParam("id") Long id) {
        Missao missao = Missao.findById(id);
        if (missao == null) {
            throw new NotFoundException("Missão inexistente");
        }
        Long uid = usuarioId();

        Conclusao conclusao = QuarkusTransaction.requiringNew().call(() -> {
            if (Conclusao.count("usuarioId = ?1 and missaoId = ?2", uid, id) > 0) {
                throw new WebApplicationException("Missão já concluída", Response.Status.CONFLICT);
            }
            Conclusao nova = new Conclusao();
            nova.setUsuarioId(uid);
            nova.setMissaoId(id);
            nova.setData(LocalDateTime.now());
            nova.setStatus("PENDENTE");
            nova.persist();
            return nova;
        });

        try {
            usuarios.adicionarPontos(uid, missao.getRecompensa());
        } catch (RuntimeException e) {
            QuarkusTransaction.requiringNew().run(() -> Conclusao.deleteById(conclusao.id));
            throw e;
        }

        QuarkusTransaction.requiringNew().run(
                () -> Conclusao.update("status = 'CONCLUIDA' where id = ?1", conclusao.id));
        conclusao.setStatus("CONCLUIDA");

        registry.counter("questhub.missoes.concluidas").increment();
        LOGGER.info("Usuário " + uid + " concluiu a missão " + id);
        return Response.status(Response.Status.CREATED).entity(conclusao).build();
    }

    private Long usuarioId() {
        return Long.valueOf(jwt.getSubject());
    }
}

package dev.pw2.client;

import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.MediaType;

@RegisterRestClient(configKey = "usuarios")
@Path("/pontuacao")
public interface UsuariosService {
    record PontosRequest(int pontos) {}

    @POST
    @Path("/{usuarioId}/adicionar")
    @Consumes(MediaType.APPLICATION_JSON)
    void adicionar(@PathParam("usuarioId") Long usuarioId,
            @HeaderParam("X-Internal-Key") String internalKey, PontosRequest body);
}

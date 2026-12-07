package dev.pw2.client;

import java.util.logging.Logger;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.faulttolerance.Fallback;
import org.eclipse.microprofile.faulttolerance.Retry;
import org.eclipse.microprofile.faulttolerance.Timeout;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;

@ApplicationScoped
public class UsuariosGateway {
    private static final Logger LOGGER = Logger.getLogger(UsuariosGateway.class.getName());

    @Inject
    @RestClient
    UsuariosService usuarios;

    @ConfigProperty(name = "questhub.internal-key")
    String internalKey;

    @Retry(maxRetries = 3, delay = 200)
    @Timeout(3000)
    @Fallback(fallbackMethod = "indisponivel")
    public void adicionarPontos(Long usuarioId, int pontos) {
        usuarios.adicionar(usuarioId, internalKey, new UsuariosService.PontosRequest(pontos));
    }

    public void indisponivel(Long usuarioId, int pontos) {
        LOGGER.severe("MS Usuários indisponível ao pontuar o usuário " + usuarioId);
        throw new WebApplicationException("Serviço de usuários indisponível, tente novamente",
                Response.Status.SERVICE_UNAVAILABLE);
    }
}

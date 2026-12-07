package dev.pw2;

import java.util.logging.Logger;

import org.jboss.resteasy.reactive.server.ServerRequestFilter;

import jakarta.ws.rs.container.ContainerRequestContext;

public class LogFilter {
    private static final Logger LOGGER = Logger.getLogger(LogFilter.class.getName());

    @ServerRequestFilter
    public void log(ContainerRequestContext ctx) {
        LOGGER.info(ctx.getMethod() + " /" + ctx.getUriInfo().getPath());
    }
}

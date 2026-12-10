package com.fmuiapps.axon.release; // Adegua per ogni servizio

import io.quarkus.arc.profile.IfBuildProfile;
import io.quarkus.security.Authenticated;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/dev/oidc-check")
@ApplicationScoped
@IfBuildProfile("dev")
@Authenticated
public class DevOidcCheckResource {

  @GET
  @Produces(MediaType.TEXT_PLAIN)
  public String check() {
    return "authenticated";
  }
}

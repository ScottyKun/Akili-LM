package com.akili.api.services.session.generation;

import com.akili.api.exception.ApiException;
import org.springframework.http.HttpStatus;

public class UnavailableSessionGenerator implements SessionGenerator {

    @Override
    public String name() {
        return "none";
    }

    @Override
    public boolean available() {
        return false;
    }

    @Override
    public GeneratedSession generate(SessionGenerationRequest request) {
        throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "generation_unavailable",
                "La génération de séances n'est pas encore configurée sur ce serveur");
    }
}

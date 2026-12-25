package com.smartrecruit.client;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartrecruit.exception.BusinessException;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.SocketTimeoutException;
import java.util.List;
import java.util.Map;

// Appel HTTP au micro-service IA : POST /predict (multipart)
@Component
public class AiClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public AiClient(RestClient aiRestClient, ObjectMapper objectMapper) {
        this.restClient = aiRestClient;
        this.objectMapper = objectMapper;
    }

    public Map<String, Object> predict(byte[] cv, String nomFichier, List<String> requises,
                                       List<String> souhaitees, int experienceMin, String candidatureId) {
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("cv", new ByteArrayResource(cv) {
            @Override
            public String getFilename() { return nomFichier; }
        });
        form.add("criteres", criteresJson(requises, souhaitees, experienceMin));
        form.add("candidature_id", candidatureId);

        try {
            Map<String, Object> resultat = restClient.post()
                    .uri("/predict")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(form)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() { });
            if (resultat == null || !(resultat.get("score_global") instanceof Number)) {
                throw new AiException(HttpStatus.BAD_GATEWAY, "AI_REPONSE_INVALIDE", "Réponse inattendue du service IA");
            }
            return resultat;
        } catch (RestClientResponseException ex) {
            // 422 CV_NON_LISIBLE, 400 ENTREE_INVALIDE… renvoyés par l'IA
            String code = codeErreur(ex.getResponseBodyAsString());
            int code422ou400 = ex.getStatusCode().value();
            HttpStatus status = code422ou400 == 422 ? HttpStatus.UNPROCESSABLE_ENTITY
                    : code422ou400 == 400 ? HttpStatus.BAD_REQUEST
                    : HttpStatus.BAD_GATEWAY;
            throw new AiException(status, code, "Le service IA a refusé le CV (" + code + ")");
        } catch (ResourceAccessException ex) {
            if (ex.getCause() instanceof SocketTimeoutException) {
                throw new AiException(HttpStatus.GATEWAY_TIMEOUT, "AI_TIMEOUT", "Le service IA n'a pas répondu à temps");
            }
            throw new AiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_INDISPONIBLE", "Le service IA est injoignable");
        } catch (RestClientException ex) {
            // Réponse illisible (JSON invalide, type inattendu)
            throw new AiException(HttpStatus.BAD_GATEWAY, "AI_REPONSE_INVALIDE", "Réponse inattendue du service IA");
        }
    }

    private String criteresJson(List<String> requises, List<String> souhaitees, int experienceMin) {
        try {
            return objectMapper.writeValueAsString(Map.of(
                    "competences_requises", requises,
                    "competences_souhaitees", souhaitees,
                    "experience_min", experienceMin));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private String codeErreur(String corps) {
        try {
            Map<String, Object> json = objectMapper.readValue(corps, new TypeReference<>() { });
            Object code = json.get("error_code");
            return code != null ? code.toString() : "AI_ERREUR";
        } catch (Exception e) {
            return "AI_ERREUR";
        }
    }

    // Erreur de l'IA : le code est enregistré dans ai_analyses.error_code
    public static class AiException extends BusinessException {
        public AiException(HttpStatus status, String errorCode, String message) {
            super(status, errorCode, message);
        }
    }
}

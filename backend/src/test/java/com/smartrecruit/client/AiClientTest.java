package com.smartrecruit.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartrecruit.client.AiClient.AiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseCreator;
import org.springframework.web.client.RestClient;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

// Le serveur IA est simulé : aucune requête ne sort sur le réseau
class AiClientTest {

    private MockRestServiceServer serveurIa;
    private AiClient client;

    @BeforeEach
    void preparer() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://ia-simulee");
        serveurIa = MockRestServiceServer.bindTo(builder).build();
        client = new AiClient(builder.build(), new ObjectMapper());
    }

    private Map<String, Object> predict() {
        return client.predict("%PDF-".getBytes(), "cv.pdf", List.of("Java"), List.of("Docker"), 2, "id-1");
    }

    private AiException erreurSi(ResponseCreator reponse) {
        serveurIa.expect(requestTo("http://ia-simulee/predict")).andRespond(reponse);
        return catchThrowableOfType(this::predict, AiException.class);
    }

    @Test
    void envoieLeCvEtLesCriteres() {
        serveurIa.expect(requestTo("http://ia-simulee/predict")).andExpect(method(HttpMethod.POST))
                .andExpect(content().string(containsString("\"competences_requises\":[\"Java\"]")))
                .andExpect(content().string(containsString("filename=\"cv.pdf\"")))
                .andRespond(withSuccess("{\"score_global\": 90.0}", MediaType.APPLICATION_JSON));

        assertThat(predict()).containsEntry("score_global", 90.0);
        serveurIa.verify();
    }

    @Test
    void cvNonLisible422() {
        AiException ex = erreurSi(withStatus(HttpStatus.UNPROCESSABLE_ENTITY)
                .contentType(MediaType.APPLICATION_JSON).body("{\"error_code\": \"CV_NON_LISIBLE\"}"));
        assertThat(ex.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(ex.getErrorCode()).isEqualTo("CV_NON_LISIBLE");
    }

    @Test
    void erreurInterneDeLIaDevient502() {
        AiException ex = erreurSi(withStatus(HttpStatus.INTERNAL_SERVER_ERROR).body("pas du json"));
        assertThat(ex.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY);
        assertThat(ex.getErrorCode()).isEqualTo("AI_ERREUR");
    }

    @Test
    void reponseSansScoreRefusee() {
        assertThat(erreurSi(withSuccess("{}", MediaType.APPLICATION_JSON)).getErrorCode()).isEqualTo("AI_REPONSE_INVALIDE");
    }

    @Test
    void iaTropLente504() {
        assertThat(erreurSi(withException(new SocketTimeoutException())).getStatus()).isEqualTo(HttpStatus.GATEWAY_TIMEOUT);
    }

    @Test
    void iaInjoignable503() {
        assertThat(erreurSi(withException(new ConnectException())).getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }
}

package net.misbah.ebankbot.credit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;

/** Echange le code a usage unique saisi sur Telegram contre l'association chatId -> client E-Bank. */
@Component
public class CreditLinkClient {
    private static final Logger log = LoggerFactory.getLogger(CreditLinkClient.class);

    public record LinkResult(boolean linked, String message) {
    }

    private final RestClient restClient;
    private final String botKey;

    public CreditLinkClient(@Value("${ebank.credit.base-url}") String baseUrl,
                            @Value("${ebank.credit.bot-key}") String botKey) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.botKey = botKey;
    }

    @SuppressWarnings("rawtypes")
    public LinkResult link(long chatId, String code) {
        try {
            Map body = restClient.post()
                    .uri("/api/internal/telegram/link")
                    .header("X-Bot-Key", botKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("code", code, "chatId", chatId))
                    .retrieve()
                    .body(Map.class);
            String name = body == null ? "" : String.valueOf(body.get("customerName"));
            return new LinkResult(true, "Compte associé avec succès" + (name.isBlank() ? "" : " : " + name)
                    + ". Vous pouvez maintenant déposer une demande de crédit en écrivant par exemple "
                    + "« Je veux demander un crédit ».");
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 400) {
                return new LinkResult(false, "Code invalide ou expiré. Générez un nouveau code dans l'application web.");
            }
            log.error("Association Telegram refusée ({})", e.getStatusCode(), e);
            return new LinkResult(false, "L'association a échoué. Réessayez plus tard.");
        } catch (ResourceAccessException e) {
            log.error("Service de crédit injoignable", e);
            return new LinkResult(false, "Le service de crédit est momentanément indisponible. Réessayez dans quelques instants.");
        }
    }
}

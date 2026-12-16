package net.misbah.creditservice.mcp;

import net.misbah.creditservice.dto.CreditRequestView;
import net.misbah.creditservice.dto.ToolListResult;
import net.misbah.creditservice.dto.ToolResult;
import net.misbah.creditservice.entities.CreditRequest;
import net.misbah.creditservice.entities.TelegramLink;
import net.misbah.creditservice.enums.DepositChannel;
import net.misbah.creditservice.exceptions.ForbiddenOperationException;
import net.misbah.creditservice.exceptions.InvalidCreditRequestException;
import net.misbah.creditservice.security.BotKeyValidator;
import net.misbah.creditservice.service.CreditRequestService;
import net.misbah.creditservice.service.TelegramLinkService;
import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Outils MCP appeles par le chatbot Telegram. Ils passent par le meme CreditRequestService que
 * l'API REST Angular : memes regles de validation, meme rattachement a l'identite verifiee.
 * Les parametres chatId et botKey sont injectes par le bot (le modele de langage ne les choisit pas).
 */
@Component
public class CreditMcpTools {
    private static final String NOT_LINKED = "Ce compte Telegram n'est pas associe a un compte E-Bank. "
            + "Connectez-vous dans l'application web, ouvrez la page Telegram, generez un code "
            + "puis envoyez ici : /link CODE";

    private final CreditRequestService creditService;
    private final TelegramLinkService linkService;
    private final BotKeyValidator botKeyValidator;

    public CreditMcpTools(CreditRequestService creditService, TelegramLinkService linkService,
                          BotKeyValidator botKeyValidator) {
        this.creditService = creditService;
        this.linkService = linkService;
        this.botKeyValidator = botKeyValidator;
    }

    @McpTool(name = "prepare_credit_request",
            description = "Verifie qu'une demande de credit peut etre deposee (compte Telegram associe, montant et duree valides). "
                    + "Ne cree AUCUNE demande. A appeler avant de recapituler la demande et de demander la confirmation du client.")
    public ToolResult prepareCreditRequest(
            @McpToolParam(description = "Identifiant du chat Telegram (rempli automatiquement)") Long chatId,
            @McpToolParam(description = "Montant demande en dirhams (MAD)") BigDecimal amount,
            @McpToolParam(description = "Duree du credit en mois") Integer durationMonths,
            @McpToolParam(description = "Cle technique (remplie automatiquement)") String botKey) {
        try {
            botKeyValidator.check(botKey);
            Optional<TelegramLink> link = linkService.findByChatId(chatId);
            if (link.isEmpty()) {
                return new ToolResult(false, null, NOT_LINKED);
            }
            creditService.validate(amount, durationMonths);
            return new ToolResult(true, null, "Demande valide pour " + link.get().getCustomerName()
                    + " : " + amount.toPlainString() + " MAD sur " + durationMonths
                    + " mois. Recapitulez puis demandez une confirmation explicite (oui/non) avant de deposer.");
        } catch (InvalidCreditRequestException e) {
            return new ToolResult(false, null, e.getMessage());
        } catch (ForbiddenOperationException e) {
            return new ToolResult(false, null, "Acces refuse.");
        }
    }

    @McpTool(name = "submit_credit_request",
            description = "Depose la demande de credit et renvoie sa reference. "
                    + "A appeler UNIQUEMENT apres que le client a confirme explicitement le recapitulatif (confirmed=true).")
    public ToolResult submitCreditRequest(
            @McpToolParam(description = "Identifiant du chat Telegram (rempli automatiquement)") Long chatId,
            @McpToolParam(description = "Montant demande en dirhams (MAD)") BigDecimal amount,
            @McpToolParam(description = "Duree du credit en mois") Integer durationMonths,
            @McpToolParam(description = "true uniquement si le client a repondu explicitement oui au recapitulatif") Boolean confirmed,
            @McpToolParam(description = "Cle technique (remplie automatiquement)") String botKey) {
        try {
            botKeyValidator.check(botKey);
            if (!Boolean.TRUE.equals(confirmed)) {
                return new ToolResult(false, null,
                        "Confirmation explicite du client requise : aucune demande n'a ete creee.");
            }
            Optional<TelegramLink> link = linkService.findByChatId(chatId);
            if (link.isEmpty()) {
                return new ToolResult(false, null, NOT_LINKED);
            }
            CreditRequest created = creditService.create(link.get().getCustomerId(), link.get().getCustomerName(),
                    amount, durationMonths, DepositChannel.TELEGRAM);
            return new ToolResult(true, created.getReference(),
                    "Demande enregistree (statut En attente). Reference : " + created.getReference());
        } catch (InvalidCreditRequestException e) {
            return new ToolResult(false, null, e.getMessage());
        } catch (ForbiddenOperationException e) {
            return new ToolResult(false, null, "Acces refuse.");
        }
    }

    @McpTool(name = "list_my_credit_requests",
            description = "Liste les demandes de credit du client (reference, montant, duree, statut, motif de decision), "
                    + "quel que soit le canal de depot.")
    public ToolListResult listMyCreditRequests(
            @McpToolParam(description = "Identifiant du chat Telegram (rempli automatiquement)") Long chatId,
            @McpToolParam(description = "Cle technique (remplie automatiquement)") String botKey) {
        try {
            botKeyValidator.check(botKey);
            Optional<TelegramLink> link = linkService.findByChatId(chatId);
            if (link.isEmpty()) {
                return new ToolListResult(false, NOT_LINKED, List.of());
            }
            List<CreditRequestView> requests = creditService.findByCustomer(link.get().getCustomerId())
                    .stream().map(CreditRequestView::from).toList();
            return new ToolListResult(true, requests.size() + " demande(s) trouvee(s).", requests);
        } catch (ForbiddenOperationException e) {
            return new ToolListResult(false, "Acces refuse.", List.of());
        }
    }
}

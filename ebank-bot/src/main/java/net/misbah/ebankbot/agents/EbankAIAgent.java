package net.misbah.ebankbot.agents;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.Arrays;
import java.util.Map;

@Service
public class EbankAIAgent {
    private static final String SYSTEM_PROMPT = """
            Vous êtes l'assistant E-Bank. Vous répondez aux questions de l'utilisateur à propos des clients
            et des comptes bancaires en vous appuyant sur les outils disponibles.
            Si aucune information n'est disponible, répondez avec JE NE SAIS PAS.

            Demande de crédit depuis Telegram :
            1. Si le client veut déposer une demande de crédit, recueillez le montant (en MAD) et la durée
               (en mois) s'ils manquent.
            2. Appelez l'outil prepare_credit_request pour vérifier la demande. S'il la refuse, expliquez pourquoi
               et redemandez les valeurs.
            3. Récapitulez la demande (montant, durée) puis demandez une confirmation explicite :
               « Confirmez-vous le dépôt de cette demande ? (oui/non) ».
               N'appelez submit_credit_request QU'APRÈS une réponse affirmative explicite à ce récapitulatif.
            4. Si le client confirme, appelez submit_credit_request avec confirmed=true puis communiquez la
               référence reçue. Si le client refuse, se tait ou change de sujet, ne déposez RIEN.
            5. Si le compte Telegram n'est pas associé, indiquez la procédure renvoyée par l'outil.
            6. Pour consulter les demandes du client, utilisez list_my_credit_requests.
            Ne demandez jamais d'identifiant de chat ni de clé : ils sont gérés automatiquement.
            """;

    private ChatClient chatClient;

    public EbankAIAgent(ChatClient.Builder chatClient,
                        ChatMemory chatMemory, ToolCallbackProvider tools,
                        @Value("${ebank.credit.bot-key}") String botKey) {
        // chatId et cle technique sont injectes par le code, pas par le modele
        ToolCallback[] callbacks = Arrays.stream(tools.getToolCallbacks())
                .map(callback -> CreditToolCallback.isCreditTool(callback)
                        ? (ToolCallback) new CreditToolCallback(callback, botKey)
                        : callback)
                .toArray(ToolCallback[]::new);
        this.chatClient = chatClient
                .defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .defaultToolCallbacks(callbacks)
                .build();
    }

    public String chat(Prompt prompt) {
        return chat(prompt, "default", Map.of());
    }

    /**
     * Une conversation par utilisateur : la memoire n'est plus partagee entre
     * l'API REST, Telegram et Discord.
     */
    public String chat(Prompt prompt, String conversationId, Map<String, Object> toolContext) {
        return chatClient.prompt(prompt)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .toolContext(toolContext)
                .call().content();
    }

    public Flux<String> chatStream(Prompt prompt) {
        return chatClient.prompt(prompt).stream().content();
    }
}

package net.misbah.ebankbot.agents;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;

/**
 * Enveloppe les outils MCP de credit. L'identite Telegram (chatId) et la cle technique ne sont
 * JAMAIS choisies par le modele de langage : elles sont retirees du schema de l'outil et injectees
 * par le code du bot a partir du vrai chatId de la conversation. Un utilisateur ne peut donc pas
 * deposer ou consulter des demandes au nom d'un autre en manipulant le prompt.
 */
public class CreditToolCallback implements ToolCallback {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String NOT_TELEGRAM =
            "{\"success\":false,\"message\":\"Cette action est disponible uniquement depuis Telegram.\"}";

    private final ToolCallback delegate;
    private final String botKey;
    private final ToolDefinition definition;

    public CreditToolCallback(ToolCallback delegate, String botKey) {
        this.delegate = delegate;
        this.botKey = botKey;
        ToolDefinition original = delegate.getToolDefinition();
        this.definition = ToolDefinition.builder()
                .name(original.name())
                .description(original.description())
                .inputSchema(hideTechnicalParameters(original.inputSchema()))
                .build();
    }

    /** Reconnait les outils de demande de credit quel que soit le prefixe ajoute par le client MCP. */
    public static boolean isCreditTool(ToolCallback callback) {
        String name = callback.getToolDefinition().name().toLowerCase().replaceAll("[^a-z0-9]", "");
        return name.contains("creditrequest");
    }

    @Override
    public ToolDefinition getToolDefinition() {
        return definition;
    }

    @Override
    public String call(String toolInput) {
        return NOT_TELEGRAM;
    }

    @Override
    public String call(String toolInput, ToolContext toolContext) {
        Object chatId = toolContext == null ? null : toolContext.getContext().get("chatId");
        if (chatId == null) {
            return NOT_TELEGRAM;
        }
        try {
            JsonNode parsed = (toolInput == null || toolInput.isBlank())
                    ? MAPPER.createObjectNode() : MAPPER.readTree(toolInput);
            ObjectNode arguments = parsed instanceof ObjectNode node ? node : MAPPER.createObjectNode();
            arguments.put("chatId", Long.parseLong(chatId.toString()));
            arguments.put("botKey", botKey);
            return delegate.call(MAPPER.writeValueAsString(arguments));
        } catch (Exception e) {
            return "{\"success\":false,\"message\":\"Requete invalide.\"}";
        }
    }

    private static String hideTechnicalParameters(String schema) {
        try {
            JsonNode root = MAPPER.readTree(schema);
            if (root instanceof ObjectNode object) {
                if (object.get("properties") instanceof ObjectNode properties) {
                    properties.remove("chatId");
                    properties.remove("botKey");
                }
                if (object.get("required") instanceof ArrayNode required) {
                    ArrayNode filtered = MAPPER.createArrayNode();
                    for (JsonNode item : required) {
                        String value = item.asText();
                        if (!value.equals("chatId") && !value.equals("botKey")) {
                            filtered.add(value);
                        }
                    }
                    object.set("required", filtered);
                }
            }
            return MAPPER.writeValueAsString(root);
        } catch (Exception e) {
            return schema;
        }
    }
}

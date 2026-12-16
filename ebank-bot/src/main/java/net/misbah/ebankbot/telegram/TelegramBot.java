package net.misbah.ebankbot.telegram;

import jakarta.annotation.PostConstruct;
import net.misbah.ebankbot.agents.EbankAIAgent;
import net.misbah.ebankbot.credit.CreditLinkClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.content.Media;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeTypeUtils;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.File;
import org.telegram.telegrambots.meta.api.objects.PhotoSize;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class TelegramBot extends TelegramLongPollingBot {
    @Value("${telegram.token}")
    private String telegramBotToken;
    @Value("${telegram.username:ENSETAIBot}")
    private String telegramBotUsername;
    private static final Logger log = LoggerFactory.getLogger(TelegramBot.class);
    private static final String WELCOME = """
            Bienvenue sur l'assistant E-Bank.
            Pour déposer une demande de crédit depuis Telegram, associez d'abord votre compte :
            1. Connectez-vous à l'application web E-Bank, page « Telegram ».
            2. Générez un code, puis envoyez ici : /link CODE
            """;

    private EbankAIAgent aiAgent;
    private CreditLinkClient creditLinkClient;

    public TelegramBot(EbankAIAgent aiAgent, CreditLinkClient creditLinkClient) {
        this.aiAgent = aiAgent;
        this.creditLinkClient = creditLinkClient;
    }
    @PostConstruct
    public void registerTelegramBot(){
        try {
            TelegramBotsApi api = new TelegramBotsApi(DefaultBotSession.class);
            api.registerBot(this);
        } catch (TelegramApiException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void onUpdateReceived(Update telegraRequest) {
        try {
            if(!telegraRequest.hasMessage()) return;
            String messageText = telegraRequest.getMessage().getText();
            Long chatId = telegraRequest.getMessage().getChatId();
            if (messageText != null) {
                String command = messageText.trim();
                if (command.equals("/start")) {
                    sendTextMessage(chatId, WELCOME);
                    return;
                }
                if (command.startsWith("/link")) {
                    handleLink(chatId, command);
                    return;
                }
            }
            List<PhotoSize> photos = telegraRequest.getMessage().getPhoto();
            List<Media> mediaList = new ArrayList<>();
            String caption =null;
            if (photos!=null){
                caption = telegraRequest.getMessage().getCaption();
                if (caption==null) caption="What do see in this image";

                for (PhotoSize ps : photos){
                    String fileId = ps.getFileId();
                    GetFile getFile = new GetFile();
                    getFile.setFileId(fileId);
                    File file = execute(getFile);
                    String filePath = file.getFilePath();
                    String textUrl = "https://api.telegram.org/file/bot"
                            +getBotToken()+"/"+filePath;
                    URL fileUrl = new URL(textUrl);
                    mediaList.add(Media.builder()
                            .id(fileId)
                            .mimeType(MimeTypeUtils.IMAGE_PNG)
                            .data(new UrlResource(fileUrl))
                            .build());
                }
            }
            String query = messageText!=null?messageText:caption;
            if (query == null) return;
            UserMessage userMessage = UserMessage.builder()
                    .text(query)
                    .media(mediaList)
                    .build();
            sendTypingQuestion(chatId);
            String answer;
            try {
                // une conversation par chat ; le chatId est transmis aux outils par le code (pas par le LLM)
                answer = aiAgent.chat(new Prompt(userMessage), "telegram-" + chatId, Map.of("chatId", chatId));
            } catch (Exception e) {
                log.error("Echec du traitement du message Telegram (chatId={})", chatId, e);
                answer = "Le service est momentanément indisponible. Aucune demande n'a été créée, "
                        + "veuillez réessayer dans quelques instants.";
            }
            sendTextMessage(chatId, answer);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public String getBotUsername() {
        return telegramBotUsername;
    }

    @Override
    public String getBotToken() {
        return telegramBotToken;
    }

    private void handleLink(long chatId, String command) throws TelegramApiException {
        String[] parts = command.split("\\s+");
        if (parts.length < 2) {
            sendTextMessage(chatId, "Utilisation : /link CODE (le code est généré dans l'application web, page Telegram).");
            return;
        }
        sendTextMessage(chatId, creditLinkClient.link(chatId, parts[1]).message());
    }

    private void sendTextMessage(long chatId, String text) throws TelegramApiException {
        SendMessage sendMessage = new SendMessage(String.valueOf(chatId), text);
        execute(sendMessage);
    }
    private void sendTypingQuestion(long chatId) throws TelegramApiException {
        SendChatAction sendChatAction = new SendChatAction();
        sendChatAction.setChatId(String.valueOf(chatId));
        sendChatAction.setAction(ActionType.TYPING);
        execute(sendChatAction);
    }
}

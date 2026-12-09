package picus.identity.infrastructure;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import picus.identity.domain.DemoMailbox;

/**
 * Server SMTP locale in memoria per la demo (#159): riceve realmente le email di reset password
 * inviate da {@code JavaMailSender} su {@code 127.0.0.1:3025} senza scrivere link o indirizzi nei log.
 *
 * <p>Il buffer mantiene al massimo {@value #MAX_MESSAGES} messaggi recenti consultabili dalla pagina
 * {@code /demo/mail} riservata all'Amministratore Account.
 */
@Slf4j
@Component
@Profile("demo")
@ConditionalOnProperty(name = "picus.demo.smtp", havingValue = "true")
public class DemoSmtpServer implements DemoMailbox {

    static final int MAX_MESSAGES = 10;

    private static final Pattern RESET_LINK_PATTERN = Pattern.compile("https?://\\S+/password-reset\\?token=\\S+");
    private static final Object LOCK = new Object();
    private static final Deque<ReceivedEmail> MESSAGES = new ArrayDeque<>();
    private static ServerSocket sharedSocket;
    private static int activeContexts;

    private final int smtpPort;
    private boolean registered;

    public DemoSmtpServer(@Value("${spring.mail.port:3025}") int smtpPort) {
        this.smtpPort = smtpPort;
    }

    @PostConstruct
    public void start() {
        synchronized (LOCK) {
            if (registered) {
                return;
            }
            if (sharedSocket == null || sharedSocket.isClosed()) {
                try {
                    ServerSocket socket = new ServerSocket();
                    socket.setReuseAddress(true);
                    socket.bind(new InetSocketAddress(InetAddress.getLoopbackAddress(), smtpPort));
                    sharedSocket = socket;
                    Thread thread = new Thread(() -> acceptLoop(socket), "picus-demo-smtp");
                    thread.setDaemon(true);
                    thread.start();
                    log.info("Server SMTP di test attivo su 127.0.0.1:{}", socket.getLocalPort());
                } catch (IOException ex) {
                    throw new IllegalStateException("Impossibile avviare il server SMTP di test", ex);
                }
            }
            activeContexts++;
            registered = true;
        }
    }

    @PreDestroy
    public void stop() {
        synchronized (LOCK) {
            if (!registered) {
                return;
            }
            registered = false;
            activeContexts--;
            if (activeContexts <= 0) {
                activeContexts = 0;
                MESSAGES.clear();
                if (sharedSocket != null) {
                    try {
                        sharedSocket.close();
                    } catch (IOException ignored) {
                        // Chiusura in fase di arresto dell'ultimo contesto.
                    }
                    sharedSocket = null;
                }
            }
        }
    }

    @Override
    public List<ReceivedEmail> recentMessages() {
        synchronized (LOCK) {
            List<ReceivedEmail> newestFirst = new ArrayList<>(MESSAGES.size());
            MESSAGES.descendingIterator().forEachRemaining(newestFirst::add);
            return List.copyOf(newestFirst);
        }
    }

    @Override
    public List<ReceivedEmail> drainMessages() {
        synchronized (LOCK) {
            List<ReceivedEmail> snapshot = List.copyOf(MESSAGES);
            MESSAGES.clear();
            return snapshot;
        }
    }

    @Override
    public void clear() {
        synchronized (LOCK) {
            MESSAGES.clear();
        }
    }

    private static void storeMessage(ReceivedEmail email) {
        synchronized (LOCK) {
            while (MESSAGES.size() >= MAX_MESSAGES) {
                MESSAGES.removeFirst();
            }
            MESSAGES.addLast(email);
        }
    }

    private static String extractResetLink(String rawContent) {
        Matcher matcher = RESET_LINK_PATTERN.matcher(rawContent);
        return matcher.find() ? matcher.group() : null;
    }

    private static void acceptLoop(ServerSocket socket) {
        while (!socket.isClosed()) {
            try {
                Socket client = socket.accept();
                Thread handler = new Thread(() -> handleClient(client), "picus-demo-smtp-client");
                handler.setDaemon(true);
                handler.start();
            } catch (IOException ex) {
                if (!socket.isClosed()) {
                    log.debug("Errore accept SMTP di test: {}", ex.getMessage());
                }
            }
        }
    }

    private static void handleClient(Socket socket) {
        try (socket;
             BufferedReader reader = new BufferedReader(
                     new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter writer = new PrintWriter(
                     new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), false)) {

            sendLine(writer, "220 localhost ESMTP PICUS Demo");
            String from = null;
            List<String> recipients = new ArrayList<>();
            String line;

            while ((line = reader.readLine()) != null) {
                String upper = line.toUpperCase(Locale.ROOT);
                if (upper.startsWith("EHLO") || upper.startsWith("HELO")) {
                    sendLine(writer, "250 localhost");
                } else if (upper.startsWith("MAIL FROM:")) {
                    from = stripAngleBrackets(line.substring("MAIL FROM:".length()));
                    sendLine(writer, "250 OK");
                } else if (upper.startsWith("RCPT TO:")) {
                    recipients.add(stripAngleBrackets(line.substring("RCPT TO:".length())));
                    sendLine(writer, "250 OK");
                } else if (upper.equals("DATA")) {
                    sendLine(writer, "354 Start mail input; end with <CRLF>.<CRLF>");
                    String content = readDataBlock(reader);
                    storeMessage(new ReceivedEmail(
                            Instant.now(),
                            from,
                            List.copyOf(recipients),
                            content,
                            extractResetLink(content)));
                    sendLine(writer, "250 OK");
                } else if (upper.equals("RSET")) {
                    from = null;
                    recipients.clear();
                    sendLine(writer, "250 OK");
                } else if (upper.equals("NOOP")) {
                    sendLine(writer, "250 OK");
                } else if (upper.equals("QUIT")) {
                    sendLine(writer, "221 Bye");
                    break;
                } else {
                    sendLine(writer, "502 Command not implemented");
                }
            }
        } catch (IOException ignored) {
            // Connessione chiusa dal client.
        }
    }

    private static String readDataBlock(BufferedReader reader) throws IOException {
        StringBuilder body = new StringBuilder();
        String dataLine;
        while ((dataLine = reader.readLine()) != null && !".".equals(dataLine)) {
            if (dataLine.startsWith("..")) {
                dataLine = dataLine.substring(1);
            }
            body.append(dataLine).append('\n');
        }
        return body.toString();
    }

    private static String stripAngleBrackets(String address) {
        String trimmed = address.trim();
        if (trimmed.startsWith("<")) {
            int closing = trimmed.indexOf('>');
            if (closing > 0) {
                return trimmed.substring(1, closing).trim();
            }
        }
        return trimmed;
    }

    private static void sendLine(PrintWriter writer, String response) {
        writer.print(response + "\r\n");
        writer.flush();
    }
}
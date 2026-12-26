package sms.com.sms.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import sms.com.sms.dto.SensorReadingRequest;
import sms.com.sms.model.CropDeceaseDetector;
import sms.com.sms.model.DetectorReading;
import sms.com.sms.repository.DetectorReadingRepository;
import sms.com.sms.repository.GasDetectorRepository;

import java.time.Instant;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SensorDataWebSocketHandler extends TextWebSocketHandler {

    private static final Logger logger = LoggerFactory.getLogger(SensorDataWebSocketHandler.class);
    private static final double MIN_TEMPERATURE = -50.0;
    private static final double MAX_TEMPERATURE = 100.0;

    private final ObjectMapper objectMapper;
    private final DetectorReadingRepository readingRepository;
    private final GasDetectorRepository gasDetectorRepository;
    private final Set<WebSocketSession> sessions = ConcurrentHashMap.newKeySet();

    public SensorDataWebSocketHandler(ObjectMapper objectMapper,
                                      DetectorReadingRepository readingRepository,
                                      GasDetectorRepository gasDetectorRepository) {
        this.objectMapper = objectMapper;
        this.readingRepository = readingRepository;
        this.gasDetectorRepository = gasDetectorRepository;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        sessions.add(session);
        send(session, Map.of("type", "connected", "message", "Sensor stream ready"));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.remove(session);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        JsonNode payload;
        SensorReadingRequest request;
        try {
            payload = objectMapper.readTree(message.getPayload());
            if (payload == null || !payload.isObject()) {
                sendError(session, "Expected a JSON object containing sensor readings.");
                return;
            }

            if ("subscribe".equals(text(payload, "type"))) {
                return;
            }

            request = objectMapper.readerFor(SensorReadingRequest.class)
                    .without(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                    .readValue(payload);
        } catch (JsonProcessingException exception) {
            sendError(session, "Invalid sensor JSON; send numeric temperature, humidity, and soilMoisture values.");
            return;
        }
        String validationError = validate(request);
        if (validationError != null) {
            sendError(session, validationError);
            return;
        }

        String deviceId = firstText(payload, "macAddress", "deviceId", "device_id", "mac");
        CropDeceaseDetector detector = null;
        if (deviceId != null) {
            detector = gasDetectorRepository.findByMacAddress(deviceId);
            if (detector == null) {
                sendError(session, "No registered sensor matches deviceId " + deviceId + ".");
                return;
            }
        }

        DetectorReading reading = DetectorReading.builder()
                .detector(detector)
                .temperature(request.getTemperature())
                .humidity(request.getHumidity())
                .soilMoisture(request.getSoilMoisture())
                .receivedAt(Instant.now())
                .build();
        DetectorReading saved = readingRepository.save(reading);

        Map<String, Object> readingMessage = new LinkedHashMap<>();
        readingMessage.put("type", "sensor_reading");
        readingMessage.put("id", saved.getId());
        readingMessage.put("deviceId", deviceId);
        readingMessage.put("macAddress", deviceId);
        readingMessage.put("temperature", saved.getTemperature());
        readingMessage.put("humidity", saved.getHumidity());
        readingMessage.put("soilMoisture", saved.getSoilMoisture());
        readingMessage.put("receivedAt", saved.getReceivedAt().toString());
        broadcast(readingMessage);
    }

    private String validate(SensorReadingRequest request) {
        if (request.getTemperature() == null || !Double.isFinite(request.getTemperature())
                || request.getTemperature() < MIN_TEMPERATURE
                || request.getTemperature() > MAX_TEMPERATURE) {
            return "temperature must be between -50 and 100°C.";
        }
        if (!isPercentage(request.getHumidity())) {
            return "humidity must be between 0 and 100%.";
        }
        if (!isPercentage(request.getSoilMoisture())) {
            return "soilMoisture must be between 0 and 100%.";
        }
        return null;
    }

    private boolean isPercentage(Double value) {
        return value != null && Double.isFinite(value) && value >= 0.0 && value <= 100.0;
    }

    private String text(JsonNode node, String key) {
        JsonNode value = node.get(key);
        return value != null && value.isTextual() ? value.asText() : null;
    }

    private String firstText(JsonNode node, String... keys) {
        for (String key : keys) {
            String value = text(node, key);
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }

    private void sendError(WebSocketSession session, String message) throws Exception {
        send(session, Map.of("type", "error", "message", message));
    }

    private void broadcast(Map<String, Object> payload) throws IOException {
        String serialized = objectMapper.writeValueAsString(payload);
        for (WebSocketSession session : sessions) {
            if (session.isOpen()) {
                synchronized (session) {
                    if (session.isOpen()) {
                        try {
                            session.sendMessage(new TextMessage(serialized));
                        } catch (IOException exception) {
                            sessions.remove(session);
                            logger.warn("Unable to deliver a sensor reading to WebSocket session {}",
                                    session.getId(), exception);
                        }
                    }
                }
            } else {
                sessions.remove(session);
            }
        }
    }

    private void send(WebSocketSession session, Map<String, Object> payload) throws IOException {
        if (session.isOpen()) {
            synchronized (session) {
                if (session.isOpen()) {
                    session.sendMessage(new TextMessage(objectMapper.writeValueAsString(payload)));
                }
            }
        }
    }
}

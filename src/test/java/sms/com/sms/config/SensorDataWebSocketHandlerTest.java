package sms.com.sms.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import sms.com.sms.model.DetectorReading;
import sms.com.sms.model.CropDeceaseDetector;
import sms.com.sms.repository.DetectorReadingRepository;
import sms.com.sms.repository.GasDetectorRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.ArgumentCaptor;

class SensorDataWebSocketHandlerTest {

    @Test
    void persistsAndBroadcastsValidSensorReadings() throws Exception {
        DetectorReadingRepository readings = mock(DetectorReadingRepository.class);
        GasDetectorRepository detectors = mock(GasDetectorRepository.class);
        when(detectors.findByMacAddress("esp32-1"))
                .thenReturn(CropDeceaseDetector.builder().macAddress("esp32-1").build());
        when(readings.save(any(DetectorReading.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        SensorDataWebSocketHandler handler = new SensorDataWebSocketHandler(
                new ObjectMapper(), readings, detectors);
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.isOpen()).thenReturn(true);
        when(session.getId()).thenReturn("test-session");
        handler.afterConnectionEstablished(session);

        handler.handleMessage(session, new TextMessage("""
                {"deviceId":"esp32-1","temperature":24.5,"humidity":65,"soilMoisture":42}
                """));

        var captor = ArgumentCaptor.forClass(DetectorReading.class);
        verify(readings).save(captor.capture());
        assertEquals(24.5, captor.getValue().getTemperature());
        assertEquals(65.0, captor.getValue().getHumidity());
        assertEquals(42.0, captor.getValue().getSoilMoisture());
        var messageCaptor = ArgumentCaptor.forClass(TextMessage.class);
        verify(session, times(2)).sendMessage(messageCaptor.capture());
        assertEquals("sensor_reading", new ObjectMapper().readTree(
                messageCaptor.getAllValues().get(1).getPayload())
                .get("type").asText());
    }

    @Test
    void rejectsOutOfRangeReadingsWithoutSaving() throws Exception {
        DetectorReadingRepository readings = mock(DetectorReadingRepository.class);
        SensorDataWebSocketHandler handler = new SensorDataWebSocketHandler(
                new ObjectMapper(), readings, mock(GasDetectorRepository.class));
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.isOpen()).thenReturn(true);
        handler.afterConnectionEstablished(session);

        handler.handleMessage(session, new TextMessage("""
                {"temperature":24.5,"humidity":101,"soilMoisture":42}
                """));

        verify(readings, never()).save(any(DetectorReading.class));
        var messageCaptor = ArgumentCaptor.forClass(TextMessage.class);
        verify(session, times(2)).sendMessage(messageCaptor.capture());
        assertEquals("error", new ObjectMapper().readTree(messageCaptor.getAllValues().get(1).getPayload())
                .get("type").asText());
    }
}

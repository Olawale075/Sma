package sms.com.sms.controller;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import sms.com.sms.model.DetectorReading;
import sms.com.sms.repository.DetectorReadingRepository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@CrossOrigin(origins = "*")
@RequestMapping("/api/sensor-readings")
public class SensorReadingController {

    private final DetectorReadingRepository readingRepository;

    public SensorReadingController(DetectorReadingRepository readingRepository) {
        this.readingRepository = readingRepository;
    }

    @GetMapping
    public ResponseEntity<?> getRecentReadings(@RequestParam(defaultValue = "20") int limit) {
        if (limit < 1 || limit > 100) {
            return ResponseEntity.badRequest().body(Map.of(
                    "message", "limit must be between 1 and 100."));
        }

        List<Map<String, Object>> readings = readingRepository
                .findAllByOrderByReceivedAtDesc(PageRequest.of(0, limit))
                .stream()
                .map(this::toPayload)
                .toList();
        return ResponseEntity.ok(readings);
    }

    private Map<String, Object> toPayload(DetectorReading reading) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", reading.getId());
        payload.put("deviceId", reading.getDetector() == null
                ? null
                : reading.getDetector().getMacAddress());
        payload.put("macAddress", reading.getDetector() == null
                ? null
                : reading.getDetector().getMacAddress());
        payload.put("temperature", reading.getTemperature());
        payload.put("humidity", reading.getHumidity());
        payload.put("soilMoisture", reading.getSoilMoisture());
        payload.put("receivedAt", reading.getReceivedAt());
        return payload;
    }
}

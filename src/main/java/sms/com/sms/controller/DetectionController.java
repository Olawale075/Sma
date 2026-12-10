package sms.com.sms.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import sms.com.sms.ObjectDetectionService;
import sms.com.sms.enums.Language;
import sms.com.sms.model.CropDeceaseDetector;
import sms.com.sms.model.Users;
import sms.com.sms.repository.GasDetectorRepository;
import sms.com.sms.repository.UsersRepository;
import sms.com.sms.service.DetectionHistoryService;
import sms.com.sms.service.EmailService;
import sms.com.sms.service.SmsService;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/detect")
// No @CrossOrigin — handled globally in SecurityConfig
public class DetectionController {

    private static final Logger log = LoggerFactory.getLogger(DetectionController.class);

    private static final int FRONTEND_MAX_GEMINI_ATTEMPTS = 2;
    private static final long MAX_IMAGE_BYTES = 10L * 1024 * 1024; // 10 MB
    private static final String DEFAULT_FOCUS = "General";
    private static final BigDecimal SMS_TOKENS_PER_ALERT = BigDecimal.ONE;

    private final ObjectDetectionService detectionService;
    private final EmailService emailService;
    private final UsersRepository usersRepository;
    private final GasDetectorRepository gasDetectorRepository;
    private final DetectionHistoryService detectionHistoryService;
    private final SmsService smsService;

    public DetectionController(ObjectDetectionService detectionService, EmailService emailService,
                              UsersRepository usersRepository, GasDetectorRepository gasDetectorRepository,
                              DetectionHistoryService detectionHistoryService, SmsService smsService) {
        this.detectionService = detectionService;
        this.emailService = emailService;
        this.usersRepository = usersRepository;
        this.gasDetectorRepository = gasDetectorRepository;
        this.detectionHistoryService = detectionHistoryService;
        this.smsService = smsService;
    }

    @PostMapping("/image")
    public ResponseEntity<?> detectImage(

            @RequestParam("image") MultipartFile image,

            @RequestParam(value = "focus", required = false) String focus,
            @RequestParam(value = "cropType", required = false) String legacyCropType,
            @RequestParam(value = "email", required = false) String email,
            @RequestParam(value = "deviceId", required = false) String deviceId,
            @RequestParam(value = "location", required = false) String location,
            @RequestParam(value = "language", required = false) String languageCode,
            @RequestParam(value = "temperature", required = false) Double temperature,
            @RequestParam(value = "humidity", required = false) Double humidity) {

        // ---- validation ----
        if (image == null || image.isEmpty()) {
            return badRequest("image is required");
        }
        if (image.getSize() > MAX_IMAGE_BYTES) {
            return badRequest("image must be <= 10 MB");
        }
        String contentType = image.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return badRequest("unsupported content type: " + contentType);
        }
        if (temperature != null && (!Double.isFinite(temperature) || temperature < -50 || temperature > 80)) {
            return badRequest("temperature must be between -50 and 80 degrees Celsius");
        }
        if (humidity != null && (!Double.isFinite(humidity) || humidity < 0 || humidity > 100)) {
            return badRequest("humidity must be between 0 and 100 percent");
        }

        // ---- resolve focus (new field first, legacy fallback) ----
        String effectiveFocus =
                isNotBlank(focus) ? focus.trim()
                        : isNotBlank(legacyCropType) ? legacyCropType.trim()
                          : DEFAULT_FOCUS;

        Language requestedLanguage;
        try {
            requestedLanguage = isNotBlank(languageCode)
                    ? Language.fromCode(languageCode)
                    : null;
        } catch (IllegalArgumentException e) {
            return badRequest("Unsupported language: " + languageCode + ". Use en, yo, or fr.");
        }
        try {
            Users user = getAuthenticatedUser();
            if (user == null) {
                return ResponseEntity.status(401).body(Map.of(
                        "success", false,
                        "error", "Please sign in to analyze an image."));
            }
            Language language = user.getPreferredLanguage();
            if (language == null) {
                language = getDetectorLanguage(deviceId);
            }
            if (language == null) {
                language = requestedLanguage == null ? Language.YO : requestedLanguage;
            }
            if (user.getAITokenBalance().compareTo(BigDecimal.TEN) < 0) {
                return insufficientTokens(user.getAITokenBalance());
            }

            List<ObjectDetectionService.DetectionResult> results =
                    detectionService.detectEverything(
                            image.getBytes(),
                            effectiveFocus,
                            language,
                            FRONTEND_MAX_GEMINI_ATTEMPTS,
                            temperature,
                            humidity);

            if (results.isEmpty()) {
                return serverError("The analysis did not return any results");
            }
            if (!detectionHistoryService.chargeAndSave(
                    user.getPhonenumber(), deviceId, location, effectiveFocus, language.getCode(),
                    temperature, humidity, results)) {
                BigDecimal currentBalance = usersRepository.findByPhonenumber(user.getPhonenumber())
                        .map(Users::getAITokenBalance)
                        .orElse(BigDecimal.ZERO);
                return insufficientTokens(currentBalance);
            }

            Map<String, Object> response = new HashMap<>();
            List<String> warnings = new ArrayList<>();
            response.put("success", true);
            response.put("aiTokensAvailable", true);
            response.put("aiTokensUsed", BigDecimal.TEN);
            response.put("warnings", warnings);
            response.put("count", results.size());
            response.put("focus", effectiveFocus);
            response.put("language", language.getCode());
            response.put("temperature", temperature);
            response.put("humidity", humidity);
            response.put("summary", results.get(0).summary);
            response.put("cropType", effectiveFocus); // legacy alias
            response.put("aiMode", detectionService.getLastAiModeUsed());
            response.put("aiStack", detectionService.getAiStackInfo());
            response.put("availableAiModes", detectionService.getInstalledAiModes());
            response.put("djlEngines", detectionService.getDjlEngines());
            response.put("results", results);
            response.put("aiTokenBalance", usersRepository.findByPhonenumber(user.getPhonenumber())
                    .orElseThrow(() -> new IllegalStateException("User disappeared after token deduction"))
                    .getAITokenBalance());

            if (!results.isEmpty()) {
                ObjectDetectionService.DetectionResult top = results.get(0);

                response.put("topResult", top);
                response.put("topClassName", top.className);
                response.put("topDomain", top.domain);
                response.put("confidence", top.probability);
                response.put("confidencePercent", Math.round(top.probability * 100));
                response.put("healthStatus", top.healthStatus);
                response.put("healthStatusLabel", top.healthStatusLabel);
                response.put("severity", top.severity);
                response.put("severityDescription", top.severityDescription);
                response.put("requiresAction",
                        top.severity == ObjectDetectionService.Severity.CRITICAL ||
                                top.severity == ObjectDetectionService.Severity.HIGH);
                response.put("topDomainLabel", top.domainLabel);
                response.put("conditionName", top.conditionName);
                response.put("treatment", top.treatment != null ? top.treatment : null);
                response.put("whenToAct", top.whenToAct);

                if (shouldSendCropAlert(results)) {
                    try {
                        String recipientEmail = isNotBlank(user.getEmail()) ? user.getEmail() : email;
                        sendCropAlertEmail(image, results, recipientEmail,
                                deviceId, effectiveFocus, location, language);
                    } catch (Exception ex) {
                        log.warn("Crop alert email could not be sent for image: {}", ex.getMessage());
                    }

                    if (usersRepository.deductSmsTokens(user.getPhonenumber(), SMS_TOKENS_PER_ALERT) == 0) {
                        BigDecimal smsBalance = usersRepository.findByPhonenumber(user.getPhonenumber())
                                .map(Users::getsMSTokenBalance)
                                .orElse(BigDecimal.ZERO);
                        response.put("smsTokensAvailable", false);
                        response.put("smsTokenBalance", smsBalance);
                        response.put("requiredSmsTokens", SMS_TOKENS_PER_ALERT);
                        warnings.add("Warning: insufficient SMS token balance. "
                                + "SMS alert was not sent; please top up your SMS tokens.");
                        log.warn("Crop alert SMS skipped for user {} because SMS token balance is insufficient",
                                user.getPhonenumber());
                    } else {
                        response.put("smsTokensAvailable", true);
                        response.put("smsTokensUsed", SMS_TOKENS_PER_ALERT);
                        BigDecimal smsBalance = usersRepository.findByPhonenumber(user.getPhonenumber())
                                .map(Users::getsMSTokenBalance)
                                .orElse(BigDecimal.ZERO);
                        response.put("smsTokenBalance", smsBalance);
                        try {
                            sendCropAlertSms(results, user.getPhonenumber(), location, language);
                        } catch (Exception ex) {
                            log.warn("Crop alert SMS could not be sent for user {}: {}",
                                    user.getPhonenumber(), ex.getMessage());
                        }
                    }
                }
            }

            return ResponseEntity.ok(response);

        } catch (ObjectDetectionService.GeminiServiceUnavailableException e) {
            log.warn("AI provider unavailable: {}", e.getMessage());
            return serviceUnavailable(e.getMessage());
        } catch (IllegalStateException e) {
            log.error("AI provider not configured", e);
            return serviceUnavailable(e.getMessage());
        } catch (IOException e) {
            log.error("Detection I/O error", e);
            return serverError(e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected detection error", e);
            return serverError("Unexpected error during detection");
        }
    }

    private Language getDetectorLanguage(String deviceId) {
        if (!isNotBlank(deviceId)) {
            return null;
        }
        List<Language> preferences = usersRepository
                .findByCropDeceaseDetectors_MacAddress(deviceId.trim()).stream()
                .map(Users::getPreferredLanguage)
                .filter(language -> language != null)
                .distinct()
                .toList();
        return preferences.size() == 1 ? preferences.get(0) : null;
    }

    private Users getAuthenticatedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }

        String phoneNumber = authentication.getName();
        if (!isNotBlank(phoneNumber) || "anonymousUser".equals(phoneNumber)) {
            return null;
        }

        return usersRepository.findByPhonenumber(phoneNumber).orElse(null);
    }

    private void sendCropAlertEmail(MultipartFile image,
                                   List<ObjectDetectionService.DetectionResult> results,
                                   String email,
                                   String deviceId,
                                   String focus,
                                   String location,
                                   Language language) throws IOException {
        if (image == null || image.isEmpty()) {
            return;
        }

        String recipient = resolveRecipientEmail(email, deviceId);
        if (recipient == null || recipient.isBlank()) {
            log.warn("Crop alert email skipped because no recipient email is available");
            return;
        }

        ObjectDetectionService.DetectionResult alertResult = results.stream()
                .filter(this::isCropAlertResult)
                .findFirst()
                .orElse(null);
        if (alertResult == null) {
            return;
        }

        String subject = localized(language,
                "Crop Alert: " + alertResult.className + " detected",
                "Ìkìlọ̀ nípa ohun ọ̀gbìn: a rí " + alertResult.className,
                "Alerte culture : " + alertResult.className + " détecté");
        String imageMimeType = image.getContentType() != null && image.getContentType().startsWith("image/")
                ? image.getContentType() : "image/jpeg";
        byte[] imageBytes = image.getBytes();
        String imageDataUri = "data:" + imageMimeType + ";base64," + Base64.getEncoder().encodeToString(imageBytes);

        String html = "<h2>" + localized(language, "Crop health alert",
                "Ìkìlọ̀ nípa ìlera ohun ọ̀gbìn", "Alerte sur la santé des cultures") + "</h2>"
                + "<p><strong>" + localized(language, "Detected issue:", "Ìṣòro tí a rí:", "Problème détecté :")
                + "</strong> " + escapeHtml(alertResult.className) + "</p>"
                + "<p><strong>" + localized(language, "Severity:", "Bí ìṣòro náà ṣe le:", "Gravité :")
                + "</strong> " + escapeHtml(alertResult.severityDescription) + "</p>"
                + "<p><strong>" + localized(language, "Health status:", "Ipò ìlera:", "État de santé :")
                + "</strong> " + escapeHtml(alertResult.healthStatusLabel) + "</p>"
                + "<p><strong>" + localized(language, "Focus:", "Ohun tí a dojú kọ:", "Sujet :")
                + "</strong> " + escapeHtml(focus) + "</p>"
                + "<p><strong>" + localized(language, "Location:", "Ibi:", "Emplacement :")
                + "</strong> " + escapeHtml(location != null ? location
                        : localized(language, "Not provided", "A kò pèsè", "Non indiqué")) + "</p>"
                + "<p><strong>" + localized(language, "Confidence:", "Ìgbẹ́kẹ̀lé:", "Niveau de confiance :")
                + "</strong> " + Math.round(alertResult.probability * 100) + "%</p>"
                + "<p><strong>" + localized(language, "Recommendation:", "Ìmọ̀ràn:", "Recommandation :")
                + "</strong> " + escapeHtml(alertResult.treatment != null ? alertResult.treatment
                        : localized(language, "Please inspect the crop immediately.",
                                "Jọ̀wọ́ ṣàyẹ̀wò ohun ọ̀gbìn náà lẹ́sẹ̀kẹsẹ̀.",
                                "Veuillez inspecter la culture immédiatement.")) + "</p>"
                + "<p><strong>" + localized(language, "Action window:", "Ìgbà ìgbésẹ̀:", "Délai d’action :")
                + "</strong> " + escapeHtml(alertResult.whenToAct != null ? alertResult.whenToAct
                        : localized(language, "Inspect as soon as possible.",
                                "Ṣàyẹ̀wò rẹ̀ ní kíákíá.",
                                "Inspectez dès que possible.")) + "</p>"
                + "<div style='margin-top:16px;'><img src='" + imageDataUri + "' alt='Crop alert image' style='max-width:100%; border-radius:8px; border:1px solid #ddd;' /></div>";

        if (emailService.sendEmail(recipient, subject, html)) {
            log.info("Sent crop alert email to {} for device {} with issue {}",
                    recipient, deviceId, alertResult.className);
        } else {
            log.warn("Crop alert email delivery failed for {}", recipient);
        }
    }

    private void sendCropAlertSms(List<ObjectDetectionService.DetectionResult> results,
                                  String phoneNumber,
                                  String location,
                                  Language language) {
        ObjectDetectionService.DetectionResult alertResult = results.stream()
                .filter(this::isCropAlertResult)
                .findFirst()
                .orElse(null);
        if (alertResult == null || !isNotBlank(phoneNumber)) {
            return;
        }

        String message = localized(language,
                "Crop alert: ", "Ìkìlọ̀ nípa ohun ọ̀gbìn: ", "Alerte culture : ")
                + alertResult.className + ". "
                + localized(language, "Health: ", "Ipò ìlera: ", "État de santé : ")
                + alertResult.healthStatusLabel + ". "
                + localized(language, "Severity: ", "Bí ìṣòro náà ṣe le: ", "Gravité : ")
                + alertResult.severityDescription + ". "
                + localized(language, "Location: ", "Ibi: ", "Emplacement : ")
                + (isNotBlank(location) ? location : localized(language, "Not provided", "A kò pèsè", "Non indiqué"));

        String result = smsService.sendSms(phoneNumber, message);
        if (result != null && result.startsWith("SMS sending failed:")) {
            log.warn("Crop alert SMS failed for user {}: {}", phoneNumber, result);
            return;
        }
        log.info("Sent crop alert SMS to {} for issue {}", phoneNumber, alertResult.className);
    }

    private String localized(Language language, String english, String yoruba, String french) {
        return switch (language == null ? Language.YO : language) {
            case EN -> english;
            case YO -> yoruba;
            case FR -> french;
        };
    }

    private String resolveRecipientEmail(String email, String deviceId) {
        if (isNotBlank(email)) {
            return email.trim();
        }
        if (isNotBlank(deviceId)) {
            Users user = usersRepository.findByPhonenumber(deviceId).orElse(null);
            if (user != null && isNotBlank(user.getEmail())) {
                return user.getEmail();
            }

            CropDeceaseDetector detector = gasDetectorRepository.findByMacAddress(deviceId);
            if (detector != null && detector.getUsers() != null) {
                return detector.getUsers().stream()
                        .filter(u -> u != null && isNotBlank(u.getEmail()))
                        .map(Users::getEmail)
                        .findFirst()
                        .orElse(null);
            }
        }
        return null;
    }

    private boolean shouldSendCropAlert(List<ObjectDetectionService.DetectionResult> results) {
        return results != null && results.stream().anyMatch(this::isCropAlertResult);
    }

    private boolean isCropAlertResult(ObjectDetectionService.DetectionResult result) {
        if (result == null) {
            return false;
        }

        String className = result.className == null ? "" : result.className.toLowerCase(Locale.ROOT);
        String healthStatus = result.healthStatus == null ? "" : result.healthStatus.toLowerCase(Locale.ROOT);
        if ("disease".equals(healthStatus) || "diseased".equals(healthStatus) || "injured".equals(healthStatus)) {
            return true;
        }
        if (result.severity == ObjectDetectionService.Severity.HIGH
                || result.severity == ObjectDetectionService.Severity.CRITICAL) {
            return true;
        }
        if (className.contains("disease") || className.contains("damage") || className.contains("broken")
                || className.contains("leaf") && (className.contains("spot") || className.contains("blight")
                || className.contains("rot") || className.contains("damage"))
                || className.contains("pest") || className.contains("fungus") || className.contains("rot")) {
            return true;
        }
        return className.contains("person") || className.contains("human") || className.contains("animal")
                || className.contains("vehicle") || className.contains("intruder") || className.contains("thief");
    }

    private static String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    // ---- helpers ----

    private static boolean isNotBlank(String s) {
        return s != null && !s.isBlank();
    }

    private static ResponseEntity<Map<String, Object>> badRequest(String msg) {
        Map<String, Object> body = new HashMap<>();
        body.put("success", false);
        body.put("error", msg);
        return ResponseEntity.badRequest().body(body);
    }

    private static ResponseEntity<Map<String, Object>> insufficientTokens(BigDecimal balance) {
        Map<String, Object> body = new HashMap<>();
        body.put("success", false);
        body.put("aiTokensAvailable", false);
        body.put("aiTokenBalance", balance);
        body.put("requiredAiTokens", BigDecimal.TEN);
        body.put("warning", "Warning: insufficient AI token balance. Please top up your AI tokens.");
        body.put("warningCode", "AI_TOKENS_INSUFFICIENT");
        body.put("error", "Insufficient AI token balance. Please top up your AI tokens.");
        return ResponseEntity.status(402).body(body);
    }

    private static ResponseEntity<Map<String, Object>> serviceUnavailable(String msg) {
        Map<String, Object> body = new HashMap<>();
        body.put("success", false);
        body.put("error", msg);
        return ResponseEntity.status(503).body(body);
    }

    private static ResponseEntity<Map<String, Object>> serverError(String msg) {
        Map<String, Object> body = new HashMap<>();
        body.put("success", false);
        body.put("error", msg);
        return ResponseEntity.internalServerError().body(body);
    }
}
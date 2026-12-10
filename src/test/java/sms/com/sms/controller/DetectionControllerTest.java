package sms.com.sms.controller;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import sms.com.sms.ObjectDetectionService;
import sms.com.sms.enums.Language;
import sms.com.sms.model.Users;
import sms.com.sms.repository.GasDetectorRepository;
import sms.com.sms.repository.UsersRepository;
import sms.com.sms.service.DetectionHistoryService;
import sms.com.sms.service.EmailService;
import sms.com.sms.service.SmsService;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DetectionControllerTest {

    private static final String PHONE_NUMBER = "2348012345678";

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void rejectsDetectionWhenUserDoesNotHaveEnoughAiTokens() throws Exception {
        ObjectDetectionService detectionService = mock(ObjectDetectionService.class);
        UsersRepository usersRepository = mock(UsersRepository.class);
        Users user = authenticatedUser(BigDecimal.valueOf(9));
        when(usersRepository.findByPhonenumber(PHONE_NUMBER)).thenReturn(Optional.of(user));
        DetectionController controller = controller(
                detectionService, usersRepository, mock(DetectionHistoryService.class),
                mock(EmailService.class), mock(SmsService.class));

        var response = controller.detectImage(image(), null, null, null, null, null, null, null, null);

        assertEquals(402, response.getStatusCode().value());
        Map<?, ?> body = (Map<?, ?>) response.getBody();
        assertFalse((Boolean) body.get("aiTokensAvailable"));
        assertEquals(BigDecimal.valueOf(9), body.get("aiTokenBalance"));
        assertTrue(((String) body.get("warning")).contains("insufficient AI token balance"));
        assertEquals("AI_TOKENS_INSUFFICIENT", body.get("warningCode"));
        verify(detectionService, never()).detectEverything(
                any(byte[].class), anyString(), any(Language.class), anyInt(),
                isNull(), isNull());
    }

    @Test
    void sendsEmailAndSmsWhenHealthStatusIsDiseasedAndConfirmsTokenAvailability() throws Exception {
        ObjectDetectionService detectionService = mock(ObjectDetectionService.class);
        UsersRepository usersRepository = mock(UsersRepository.class);
        DetectionHistoryService historyService = mock(DetectionHistoryService.class);
        EmailService emailService = mock(EmailService.class);
        SmsService smsService = mock(SmsService.class);
        Users user = authenticatedUser(BigDecimal.valueOf(20));
        when(usersRepository.findByPhonenumber(PHONE_NUMBER)).thenReturn(Optional.of(user));
        when(detectionService.detectEverything(
                any(byte[].class), anyString(), any(Language.class), anyInt(), isNull(), isNull()))
                .thenReturn(List.of(detectionResult("diseased", ObjectDetectionService.Severity.LOW)));
        when(detectionService.getInstalledAiModes()).thenReturn(List.of());
        when(detectionService.getDjlEngines()).thenReturn(List.of());
        when(detectionService.getAiStackInfo()).thenReturn(Map.of());
        when(historyService.chargeAndSave(
                anyString(), any(), any(), anyString(), anyString(), any(), any(), any()))
                .thenReturn(true);
        when(usersRepository.deductSmsTokens(PHONE_NUMBER, BigDecimal.ONE)).thenReturn(1);
        when(emailService.sendEmail(anyString(), anyString(), anyString())).thenReturn(true);
        when(smsService.sendSms(anyString(), anyString())).thenReturn("sent");
        DetectionController controller = controller(
                detectionService, usersRepository, historyService, emailService, smsService);

        var response = controller.detectImage(
                image(), null, null, "farmer@example.com", null, null, null, null, null);

        assertEquals(200, response.getStatusCode().value());
        Map<?, ?> body = (Map<?, ?>) response.getBody();
        assertTrue((Boolean) body.get("aiTokensAvailable"));
        assertEquals(BigDecimal.TEN, body.get("aiTokensUsed"));
        verify(emailService).sendEmail(anyString(), anyString(), anyString());
        verify(smsService).sendSms(org.mockito.ArgumentMatchers.eq(PHONE_NUMBER), anyString());
    }

    @Test
    void sendsEmailAndSmsWhenSeverityIsHighEvenIfHealthStatusIsHealthy() throws Exception {
        ObjectDetectionService detectionService = mock(ObjectDetectionService.class);
        UsersRepository usersRepository = mock(UsersRepository.class);
        DetectionHistoryService historyService = mock(DetectionHistoryService.class);
        EmailService emailService = mock(EmailService.class);
        SmsService smsService = mock(SmsService.class);
        when(usersRepository.findByPhonenumber(PHONE_NUMBER))
                .thenReturn(Optional.of(authenticatedUser(BigDecimal.valueOf(20))));
        when(detectionService.detectEverything(
                any(byte[].class), anyString(), any(Language.class), anyInt(), isNull(), isNull()))
                .thenReturn(List.of(detectionResult("healthy", ObjectDetectionService.Severity.HIGH)));
        when(detectionService.getInstalledAiModes()).thenReturn(List.of());
        when(detectionService.getDjlEngines()).thenReturn(List.of());
        when(detectionService.getAiStackInfo()).thenReturn(Map.of());
        when(historyService.chargeAndSave(
                anyString(), any(), any(), anyString(), anyString(), any(), any(), any()))
                .thenReturn(true);
        when(usersRepository.deductSmsTokens(PHONE_NUMBER, BigDecimal.ONE)).thenReturn(1);
        when(emailService.sendEmail(anyString(), anyString(), anyString())).thenReturn(true);
        when(smsService.sendSms(anyString(), anyString())).thenReturn("sent");
        DetectionController controller = controller(
                detectionService, usersRepository, historyService, emailService, smsService);

        var response = controller.detectImage(
                image(), null, null, null, null, null, null, null, null);

        assertEquals(200, response.getStatusCode().value());
        verify(emailService).sendEmail(anyString(), anyString(), anyString());
        verify(smsService).sendSms(org.mockito.ArgumentMatchers.eq(PHONE_NUMBER), anyString());
    }

    @Test
    void warnsAndSkipsSmsWhenUserHasNoSmsTokens() throws Exception {
        ObjectDetectionService detectionService = mock(ObjectDetectionService.class);
        UsersRepository usersRepository = mock(UsersRepository.class);
        DetectionHistoryService historyService = mock(DetectionHistoryService.class);
        EmailService emailService = mock(EmailService.class);
        SmsService smsService = mock(SmsService.class);
        Users user = authenticatedUser(BigDecimal.valueOf(20));
        when(usersRepository.findByPhonenumber(PHONE_NUMBER)).thenReturn(Optional.of(user));
        when(detectionService.detectEverything(
                any(byte[].class), anyString(), any(Language.class), anyInt(), isNull(), isNull()))
                .thenReturn(List.of(detectionResult("diseased", ObjectDetectionService.Severity.LOW)));
        when(detectionService.getInstalledAiModes()).thenReturn(List.of());
        when(detectionService.getDjlEngines()).thenReturn(List.of());
        when(detectionService.getAiStackInfo()).thenReturn(Map.of());
        when(historyService.chargeAndSave(
                anyString(), any(), any(), anyString(), anyString(), any(), any(), any()))
                .thenReturn(true);
        when(usersRepository.deductSmsTokens(PHONE_NUMBER, BigDecimal.ONE)).thenReturn(0);
        when(emailService.sendEmail(anyString(), anyString(), anyString())).thenReturn(true);
        DetectionController controller = controller(
                detectionService, usersRepository, historyService, emailService, smsService);

        var response = controller.detectImage(
                image(), null, null, null, null, null, null, null, null);

        assertEquals(200, response.getStatusCode().value());
        Map<?, ?> body = (Map<?, ?>) response.getBody();
        assertFalse((Boolean) body.get("smsTokensAvailable"));
        assertEquals(BigDecimal.ZERO, body.get("smsTokenBalance"));
        assertEquals(BigDecimal.ONE, body.get("requiredSmsTokens"));
        assertTrue(((List<?>) body.get("warnings")).stream()
                .anyMatch(warning -> warning.toString().contains("insufficient SMS token balance")));
        verify(emailService).sendEmail(anyString(), anyString(), anyString());
        verify(smsService, never()).sendSms(anyString(), anyString());
    }

    private DetectionController controller(ObjectDetectionService detectionService,
                                           UsersRepository usersRepository,
                                           DetectionHistoryService historyService,
                                           EmailService emailService,
                                           SmsService smsService) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(PHONE_NUMBER, null, List.of()));
        return new DetectionController(detectionService, emailService, usersRepository,
                mock(GasDetectorRepository.class), historyService, smsService);
    }

    private Users authenticatedUser(BigDecimal tokenBalance) {
        Users user = new Users();
        user.setPhonenumber(PHONE_NUMBER);
        user.setEmail("farmer@example.com");
        user.setPreferredLanguage(Language.EN);
        user.setAITokenBalance(tokenBalance);
        return user;
    }

    private MockMultipartFile image() {
        return new MockMultipartFile("image", "plant.jpg", "image/jpeg", new byte[]{1, 2, 3});
    }

    private ObjectDetectionService.DetectionResult detectionResult(
            String healthStatus, ObjectDetectionService.Severity severity) {
        ObjectDetectionService.DetectionResult result =
                new ObjectDetectionService.DetectionResult("leaf", 0.9, 0, 0, 1, 1);
        result.healthStatus = healthStatus;
        result.healthStatusLabel = "Diseased";
        result.severity = severity;
        result.severityDescription = severity.description;
        result.summary = "Leaf disease detected";
        return result;
    }
}

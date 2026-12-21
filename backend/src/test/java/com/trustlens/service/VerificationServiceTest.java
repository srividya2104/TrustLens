package com.trustlens.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trustlens.dto.AnalyzeRequest;
import com.trustlens.dto.VerificationResponse;
import com.trustlens.entity.User;
import com.trustlens.entity.Verdict;
import com.trustlens.entity.VerificationHistory;
import com.trustlens.exception.BadRequestException;
import com.trustlens.integration.*;
import com.trustlens.repository.VerificationHistoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VerificationServiceTest {

    @Mock
    private TavilyClient tavilyClient;
    @Mock
    private GoogleFactCheckClient factCheckClient;
    @Mock
    private NewsApiClient newsApiClient;
    @Mock
    private GeminiClient geminiClient;
    @Mock
    private VerificationHistoryRepository historyRepository;

    private VerificationService service;
    private User testUser;

    @BeforeEach
    void setUp() {
        service = new VerificationService(
                new UrlValidator(),
                tavilyClient,
                factCheckClient,
                newsApiClient,
                geminiClient,
                new CredibilityScoreService(),
                historyRepository,
                new ObjectMapper(),
                50000,
                3
        );
        testUser = new User("Test User", "test@example.com", "hashed");
        testUser.setId(1L);
    }

    @Test
    void analyze_blankInputThrowsBadRequest() {
        assertThrows(BadRequestException.class,
                () -> service.analyze(testUser, new AnalyzeRequest("", "   ", "")));
    }

    @Test
    void analyze_localhostUrlBlockedBySsrfGuard() {
        assertThrows(BadRequestException.class,
                () -> service.analyze(testUser, new AnalyzeRequest("http://localhost:8080/internal", null, null)));
    }

    @Test
    void analyze_whenAllApisUnavailableReturnsUnverifiedAndDisclosesLimitations() {
        when(geminiClient.isConfigured()).thenReturn(false);
        when(tavilyClient.isConfigured()).thenReturn(false);
        when(factCheckClient.isConfigured()).thenReturn(false);
        when(newsApiClient.isConfigured()).thenReturn(false);
        when(historyRepository.save(any(VerificationHistory.class))).thenAnswer(inv -> {
            VerificationHistory vh = inv.getArgument(0);
            vh.setId(10L);
            return vh;
        });

        AnalyzeRequest req = new AnalyzeRequest(
                null,
                "Scientists reported a breakthrough battery technology capable of charging electric vehicles in five minutes.",
                "EV Battery Claim"
        );

        VerificationResponse res = service.analyze(testUser, req);

        assertEquals(Verdict.UNVERIFIED, res.getVerdict());
        assertNotNull(res.getLimitations());
        assertTrue(res.getLimitations().contains("GEMINI_API_KEY"));
        assertTrue(res.getEvidence().isEmpty());
    }

    @Test
    void analyze_urlExtractionFailureThrowsClearError() {
        when(tavilyClient.extractArticle("https://example.com/news-story"))
                .thenReturn(ExtractedArticle.failure("https://example.com/news-story", "Could not extract article."));

        AnalyzeRequest req = new AnalyzeRequest("https://example.com/news-story", null, null);
        assertThrows(BadRequestException.class, () -> service.analyze(testUser, req));
    }
}

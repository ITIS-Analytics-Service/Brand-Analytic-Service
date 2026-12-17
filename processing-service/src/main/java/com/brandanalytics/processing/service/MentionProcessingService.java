package com.brandanalytics.processing.service;

import com.brandanalytics.processing.dto.RawMention;
import com.brandanalytics.processing.dto.SentimentResult;
import com.brandanalytics.processing.entity.Mention;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.brandanalytics.processing.repository.MentionRepository;

@Service
public class MentionProcessingService {

    private static final Logger log = LoggerFactory.getLogger(MentionProcessingService.class);

    private final MentionRepository mentionRepository;
    private final NormalizationService normalizationService;
    private final TextCleaner textCleaner;
    private final SentimentAnalyzer sentimentAnalyzer;

    public MentionProcessingService(MentionRepository mentionRepository,
                                    NormalizationService normalizationService,
                                    TextCleaner textCleaner,
                                    SentimentAnalyzer sentimentAnalyzer) {
        this.mentionRepository = mentionRepository;
        this.normalizationService = normalizationService;
        this.textCleaner = textCleaner;
        this.sentimentAnalyzer = sentimentAnalyzer;
    }

    /**
     * Основной процесс обработки одной публикации.
     *
     * @return true, если публикация была сохранена (новая),
     *         false, если обнаружен дубликат.
     */
    @Transactional
    public boolean process(RawMention raw) {
        log.debug("Processing raw mention: brandId={}, sourceId={}, url={}",
                raw.getBrandId(), raw.getSourceId(), raw.getUrl());

        String normalizedUrl = normalizationService.normalizeUrl(raw.getUrl());

        String externalId = raw.getExternalId();
        if (externalId == null || externalId.isBlank()) {
            externalId = null; // Будем использовать URL для дедупликации
        }

        if (mentionRepository.existsByEventId(raw.getEventId())
                || isDuplicate(raw.getBrandId(), raw.getSourceId(), externalId, normalizedUrl)) {
            log.info("Duplicate mention detected for brandId={}, sourceId={}, externalId={}, url={}",
                    raw.getBrandId(), raw.getSourceId(), externalId, normalizedUrl);
            return false;
        }

        String cleanedText = textCleaner.clean(raw.getText());
        String cleanedTitle = textCleaner.clean(raw.getTitle());

        // Анализ тональности
        String input = cleanedText == null || cleanedText.isBlank() ? cleanedTitle : cleanedText;
        if (input == null || input.isBlank()) {
            throw new IllegalArgumentException("Expected a title or text");
        }
        SentimentResult sentimentResult = sentimentAnalyzer.analyze(input);

        Mention mention = new Mention();
        mention.setEventId(raw.getEventId());
        mention.setJobId(raw.getJobId());
        mention.setBrandId(raw.getBrandId());
        mention.setSourceId(raw.getSourceId());
        mention.setExternalId(externalId);
        mention.setUrl(normalizedUrl);
        mention.setTitle(cleanedTitle);
        mention.setText(cleanedText);
        mention.setAuthor(raw.getAuthor());
        mention.setPublishedAt(raw.getPublishedAt());
        mention.setCollectedAt(raw.getCollectedAt());
        mention.setSentiment(sentimentResult.getLabel());
        mention.setSentimentScore(sentimentResult.getScore());
        mention.setModelVersion(sentimentResult.getModelVersion());

        mentionRepository.save(mention);
        log.info("Saved new mention: id={}, brandId={}, sentiment={}",
                mention.getId(), mention.getBrandId(), mention.getSentiment());
        return true;
    }

    private boolean isDuplicate(java.util.UUID brandId, String sourceId,
                                String externalId, String normalizedUrl) {
        if (externalId != null && !externalId.isBlank()) {
            return mentionRepository.existsByBrandIdAndSourceIdAndExternalId(
                    brandId, sourceId, externalId);
        }
        return mentionRepository.existsByBrandIdAndSourceIdAndUrl(
                brandId, sourceId, normalizedUrl);
    }
}

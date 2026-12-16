package com.brandanalytics.processing.service;

import org.springframework.stereotype.Service;

@Service
public class TextCleaner {

    /**
     * Очищает текст от HTML-разметки и технических элементов,
     * сохраняя значимые части текста.
     */
    public String clean(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return rawText;
        }
        String cleaned = rawText
                // Удаляем HTML-теги
                .replaceAll("<[^>]*>", " ")
                // Удаляем HTML-сущности (базовые)
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                // Удаляем множественные пробелы/переносы
                .replaceAll("\\s+", " ")
                .trim();
        return cleaned;
    }
}
package com.brandanalytics.collectionservice.collectors.websearch;

import com.brandanalytics.collectionservice.dto.websearch.WebSearchResult;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
public class YandexSearchParser {
    private static final String RESULT_SELECTOR = ".Organic";

    private static final String LINK_SELECTOR =
            "a.OrganicTitle-Link[href]";

    private static final String TITLE_SELECTOR =
            ".OrganicTitleContentSpan";

    private static final String SNIPPET_SELECTOR =
            ".OrganicTextContent";

    public List<WebSearchResult> parse(String html) {
        if (html == null || html.isBlank()) {
            throw new IllegalArgumentException(
                    "Yandex Search HTML must not be empty"
            );
        }

        Document document = Jsoup.parse(html);

        Elements resultBlocks = document.select(RESULT_SELECTOR);

        if (resultBlocks.isEmpty()) {
            log.warn("No organic search results found");
            return List.of();
        }

        List<WebSearchResult> results = new ArrayList<>();

        for (Element block : resultBlocks) {
            Element link = block.selectFirst(LINK_SELECTOR);
            Element title = block.selectFirst(TITLE_SELECTOR);
            Element snippet = block.selectFirst(SNIPPET_SELECTOR);

            if (link == null || title == null) {
                continue;
            }

            String url = link.absUrl("href");
            String titleText = title.text();

            if (url.isBlank() || titleText.isBlank()) {
                continue;
            }

            String snippetText = snippet == null
                    ? null
                    : snippet.text();

            results.add(new WebSearchResult(
                    url,
                    titleText,
                    snippetText
            ));
        }

        log.debug(
                "Parsed {} results from {} organic blocks",
                results.size(),
                resultBlocks.size()
        );

        return List.copyOf(results);
    }

}

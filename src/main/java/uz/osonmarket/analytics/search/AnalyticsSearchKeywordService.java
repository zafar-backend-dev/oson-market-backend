package uz.osonmarket.analytics.search;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.analytics.repository.AnalyticsSearchKeywordRepository;

@Service
public class AnalyticsSearchKeywordService {

    private final AnalyticsSearchKeywordNormalizer normalizer;
    private final AnalyticsSearchKeywordRepository keywords;

    public AnalyticsSearchKeywordService(
            AnalyticsSearchKeywordNormalizer normalizer,
            AnalyticsSearchKeywordRepository keywords) {

        this.normalizer = normalizer;
        this.keywords = keywords;
    }

    @Transactional(readOnly = true)
    public Optional<String> resolve(String input) {

        return normalizer.normalize(input)
                .flatMap(keywords::findCatalogKeyword);
    }
}
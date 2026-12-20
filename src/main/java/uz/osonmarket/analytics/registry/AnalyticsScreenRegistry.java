package uz.osonmarket.analytics.registry;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import uz.osonmarket.analytics.enums.AnalyticsScreen;

@Component
public class AnalyticsScreenRegistry {

    private final Set<String> codes =
            Arrays.stream(AnalyticsScreen.values())
                .map(Enum::name)
                .collect(Collectors.toUnmodifiableSet());

    public boolean contains(String code) {
        return code != null && codes.contains(code);
    }

    public Set<String> codes() {
        return codes;
    }
}
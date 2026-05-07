package com.beriii.studyvault.ai;

public class CustomProvider extends OpenAIProvider {

    public CustomProvider() {
        super(
                "custom",
                "Other (Custom Endpoint)",
                "",                       // No default base URL — user supplies it
                new String[0],            // No predefined model list — user types their own
                new String[0],
                "",
                false,                    // Conservatively assume no vision support
                true                      // isCustom
        );
    }
}

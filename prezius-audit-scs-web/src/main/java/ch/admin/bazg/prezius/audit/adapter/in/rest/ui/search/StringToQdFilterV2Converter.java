package ch.admin.bazg.prezius.audit.adapter.in.rest.ui.search;

import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
class StringToQdFilterV2Converter implements Converter<String, QdFilterV2> {

    private final ObjectMapper objectMapper;

    StringToQdFilterV2Converter(final ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public QdFilterV2 convert(final String source) {
        if (source == null) {
            return null;
        }
        try {
            return objectMapper.readValue(source, QdFilterV2.class);
        } catch (final Exception exception) {
            throw new IllegalArgumentException("Failed to convert filter parameter", exception);
        }
    }
}

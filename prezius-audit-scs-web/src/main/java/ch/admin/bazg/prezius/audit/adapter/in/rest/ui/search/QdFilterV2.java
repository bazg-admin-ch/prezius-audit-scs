package ch.admin.bazg.prezius.audit.adapter.in.rest.ui.search;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.ToString;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Getter
@ToString
@JsonIgnoreProperties(ignoreUnknown = true)
class QdFilterV2 {

    private final List<FilterCategory> categories;
    private final String uid;

    @JsonCreator
    QdFilterV2(
            @JsonProperty("categories") final List<FilterCategory> categories,
            @JsonProperty("uid") final String uid) {
        this.categories = categories == null ? Collections.emptyList() : categories;
        this.uid = uid;
    }

    Optional<FilterCategory> getCategory(final String categoryName) {
        return categories.stream()
                .filter(category -> categoryName.equals(category.getCategory()))
                .findFirst();
    }

    @Getter
    @ToString
    static class FilterCategory {

        private final String category;
        private final List<String> items;

        @JsonCreator
        FilterCategory(
                @JsonProperty("category") final String category,
                @JsonProperty("items") final List<String> items) {
            this.category = category;
            this.items = items == null ? Collections.emptyList() : items;
        }

        Optional<String> getFirstItem() {
            return items.isEmpty() ? Optional.empty() : Optional.of(items.getFirst());
        }
    }
}

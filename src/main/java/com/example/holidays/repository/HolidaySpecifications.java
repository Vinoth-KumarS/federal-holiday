package com.example.holidays.repository;

import com.example.holidays.domain.Holiday;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.Locale;

public final class HolidaySpecifications {

    private HolidaySpecifications() {
    }

    public static Specification<Holiday> hasCountryCode(String countryCode) {
        return (root, query, builder) ->
                builder.equal(root.get("country").get("code"), countryCode.toUpperCase(Locale.ROOT));
    }

    public static Specification<Holiday> dateOnOrAfter(LocalDate from) {
        return from == null ? null : (root, query, builder) ->
                builder.greaterThanOrEqualTo(root.get("date"), from);
    }

    public static Specification<Holiday> dateOnOrBefore(LocalDate to) {
        return to == null ? null : (root, query, builder) ->
                builder.lessThanOrEqualTo(root.get("date"), to);
    }

    public static Specification<Holiday> nameContains(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        String pattern = "%" + name.trim().toLowerCase(Locale.ROOT) + "%";
        return (root, query, builder) -> builder.like(builder.lower(root.get("name")), pattern);
    }
}

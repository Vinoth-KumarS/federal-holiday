package com.example.holidays.domain;

import org.junit.jupiter.api.Test;

import static com.example.holidays.DomainFixtures.canada;
import static com.example.holidays.DomainFixtures.country;
import static org.assertj.core.api.Assertions.assertThat;

class CountryTest {

    @Test
    void exposesItsMutableState() {
        Country subject = canada();

        subject.setCode("MX");
        subject.setName("Mexico");

        assertThat(subject.getId()).isEqualTo(1L);
        assertThat(subject.getCode()).isEqualTo("MX");
        assertThat(subject.getName()).isEqualTo("Mexico");
    }

    @Test
    void identifiesCountriesByPersistedIdentity() {
        Country persisted = country(1L, "CA", "Canada");
        Country sameId = country(1L, "US", "United States");
        Country otherId = country(2L, "CA", "Canada");
        Country unsaved = new Country("CA", "Canada");

        assertThat(persisted).isEqualTo(persisted)
                .isEqualTo(sameId)
                .isNotEqualTo(otherId)
                .isNotEqualTo(unsaved)
                .isNotEqualTo("not a country");
        assertThat(persisted).hasSameHashCodeAs(otherId);
    }

    @Test
    void describesItselfForLogging() {
        assertThat(canada()).hasToString("Country{code='CA', name='Canada'}");
    }
}

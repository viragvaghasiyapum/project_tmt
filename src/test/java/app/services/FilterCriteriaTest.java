package app.services;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class FilterCriteriaTest {

    @Test
    void hasFilters_falseWhenEmpty() {
        FilterCriteria criteria = new FilterCriteria();

        assertThat(criteria.hasFilters()).isFalse();
    }

    @Test
    void hasFilters_trueWhenStudentIdSet() {
        FilterCriteria criteria = new FilterCriteria();
        criteria.setStudentId("STU001");

        assertThat(criteria.hasFilters()).isTrue();
    }

    @Test
    void hasFilters_trueWhenThesisStatusSet() {
        FilterCriteria criteria = new FilterCriteria();
        criteria.setThesisStatus("in_progress");

        assertThat(criteria.hasFilters()).isTrue();
    }
}

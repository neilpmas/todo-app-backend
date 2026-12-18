package com.template.todos;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TodoTitleTest {

    /** What JavaScript's String.prototype.trim() removes (ECMAScript WhiteSpace and LineTerminator). */
    private static Set<Character> jsTrimSet() {
        Set<Character> set = new HashSet<>();
        for (char c = 0x0009; c <= 0x000D; c++) {
            set.add(c);
        }
        for (char c = 0x2000; c <= 0x200A; c++) {
            set.add(c);
        }
        for (char c : new char[] {0x0020, 0x00A0, 0x1680, 0x2028, 0x2029, 0x202F, 0x205F, 0x3000, 0xFEFF}) {
            set.add(c);
        }
        return set;
    }

    @Test
    void trimsExactlyWhatJavaScriptTrims() {
        Set<Character> expected = jsTrimSet();
        for (int i = 0; i <= Character.MAX_VALUE; i++) {
            char c = (char) i;
            assertThat(TodoTitle.isJsWhitespace(c))
                .as("U+%04X", i)
                .isEqualTo(expected.contains(c));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"\u00A0", "\uFEFF", "\u2007", "\u202F", " \u00A0\t "})
    void rejectsTitlesThatJavaScriptTrimsToNothing(String title) {
        assertThatThrownBy(() -> TodoTitle.normalize(title))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Title is required");
    }

    @Test
    void keepsTheSeparatorControlsThatJavaScriptKeeps() {
        // String.strip() would remove U+001C, so the BFF and the backend disagreed.
        assertThat(TodoTitle.normalize("\u001Ca\u001F")).isEqualTo("\u001Ca\u001F");
    }

    @Test
    void checksTheLimitAfterTrimming() {
        String title = "\u00A0" + "x".repeat(TodoTitle.MAX_LENGTH) + "\uFEFF";
        assertThat(TodoTitle.normalize(title)).hasSize(TodoTitle.MAX_LENGTH);
    }

    @Test
    void treatsNullAsBlank() {
        assertThatThrownBy(() -> TodoTitle.normalize(null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Title is required");
    }
}

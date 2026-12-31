package org.nguyendevs.advancedZombie.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigMergerTest {

    @Test
    void addsMissingKeysAndCommentsWithoutOverwritingUserValues() throws Exception {
        YamlConfiguration defaults = yaml("""
                # Default header
                section:
                  # Existing key comment
                  existing: 1
                  # New key comment
                  added: 2
                # New section comment
                new-section:
                  # Nested comment
                  value: 3
                """);
        YamlConfiguration user = yaml("""
                # User header
                section:
                  # My own comment
                  existing: 99
                """);

        boolean changed = ConfigMerger.mergeMissing(defaults, user);
        assertTrue(changed);

        assertEquals(99, user.getInt("section.existing"));
        assertEquals(2, user.getInt("section.added"));
        assertEquals(3, user.getInt("new-section.value"));
        assertEquals(List.of("My own comment"), user.getComments("section.existing"));
        assertEquals(List.of("New key comment"), user.getComments("section.added"));
        assertEquals(List.of("Nested comment"), user.getComments("new-section.value"));

        String saved = user.saveToString();
        assertTrue(saved.contains("User header"));
        assertTrue(saved.contains("New key comment"));
        assertTrue(saved.contains("existing: 99"));
        assertTrue(saved.contains("added: 2"));
        assertTrue(saved.contains("value: 3"));
    }

    @Test
    void doesNotReportChangesWhenEverythingAlreadyExists() throws Exception {
        YamlConfiguration defaults = yaml("""
                # Comment
                key: 1
                """);
        YamlConfiguration user = yaml("""
                # Comment
                key: 5
                """);

        assertFalse(ConfigMerger.mergeMissing(defaults, user));
        assertEquals(5, user.getInt("key"));
    }

    private static YamlConfiguration yaml(String text) throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().parseComments(true);
        yaml.loadFromString(text);
        return yaml;
    }
}

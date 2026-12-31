package org.nguyendevs.advancedZombie.gui.schema;

@FunctionalInterface
public interface ValueValidator {
    String validate(Object value);
}

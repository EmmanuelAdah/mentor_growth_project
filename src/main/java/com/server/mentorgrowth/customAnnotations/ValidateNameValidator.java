package com.server.mentorgrowth.customAnnotations;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ValidateNameValidator implements ConstraintValidator<ValidateName, String> {
//    regex pattern for validation varieties of names including german names
    private static final String NAME_PATTERN =
            "^[\\p{L}\\p{M}][\\p{L}\\p{M}' .-]*$\n";

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return false;
        }
        return value.matches(NAME_PATTERN);
    }
}

package com.snapandpack.dto;

/** The rule for a person's name, shared by every form that asks for one. */
public final class Names {

    /**
     * At least two names (first and last), each starting with a letter. Letters from any language,
     * apostrophes, dots and hyphens are allowed, as in O'Neil, Wa-Njeri or St. John.
     */
    public static final String FULL_NAME = "^\\s*\\p{L}[\\p{L}'.-]*(\\s+\\p{L}[\\p{L}'.-]*)+\\s*$";

    public static final String FULL_NAME_MESSAGE = "Enter at least two names, for example your first and last name";

    private Names() {
    }
}

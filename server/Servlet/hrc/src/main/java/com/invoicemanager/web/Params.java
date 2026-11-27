package com.invoicemanager.web;

import jakarta.servlet.http.HttpServletRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

/** Typed, validated access to form/query parameters. Blank values count as missing. */
public final class Params {

    private final HttpServletRequest request;

    public Params(HttpServletRequest request) {
        this.request = request;
    }

    public String optional(String name) {
        return optional(name, 255);
    }

    public String optional(String name, int maxLength) {
        String value = request.getParameter(name);
        if (value == null || value.isBlank()) {
            return null;
        }
        value = value.trim();
        if (value.length() > maxLength) {
            throw new BadRequestException("`" + name + "` must be at most " + maxLength + " characters");
        }
        return value;
    }

    /** First non-blank value among several accepted spellings of the same parameter. */
    public String optionalAny(int maxLength, String... names) {
        for (String name : names) {
            String value = optional(name, maxLength);
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    public String required(String name, int maxLength) {
        String value = optional(name, maxLength);
        if (value == null) {
            throw new BadRequestException("`" + name + "` is required");
        }
        return value;
    }

    public Integer optionalInt(String name) {
        return toInt(name, optional(name, 20));
    }

    public int requiredInt(String name) {
        return toInt(name, required(name, 20));
    }

    public int intOrDefault(String name, int defaultValue, int min, int max) {
        Integer value = optionalInt(name);
        if (value == null) {
            return defaultValue;
        }
        if (value < min || value > max) {
            throw new BadRequestException("`" + name + "` must be between " + min + " and " + max);
        }
        return value;
    }

    public Long optionalLong(String name) {
        String value = optional(name, 25);
        if (value == null) {
            return null;
        }
        try {
            return new BigDecimal(value).stripTrailingZeros().longValueExact();
        } catch (NumberFormatException | ArithmeticException e) {
            throw new BadRequestException("`" + name + "` must be a whole number");
        }
    }

    public BigDecimal requiredDecimal(String name) {
        String value = required(name, 25);
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException e) {
            throw new BadRequestException("`" + name + "` must be a number");
        }
    }

    public LocalDate optionalDate(String name) {
        String value = optional(name, 30);
        if (value == null) {
            return null;
        }
        try {
            // Accept "2020-04-10" and "2020-04-10 00:00:00"
            return LocalDate.parse(value.length() > 10 ? value.substring(0, 10) : value);
        } catch (DateTimeParseException e) {
            throw new BadRequestException("`" + name + "` must be a date in yyyy-MM-dd format");
        }
    }

    public LocalDate requiredDate(String name) {
        LocalDate value = optionalDate(name);
        if (value == null) {
            throw new BadRequestException("`" + name + "` is required");
        }
        return value;
    }

    public boolean flag(String name) {
        String value = optional(name, 10);
        return value != null && (value.equals("1") || value.equalsIgnoreCase("true"));
    }

    /**
     * Collects integers sent as {@code name=1&name=2} or in qs's array formats
     * ({@code name[0]=1&name[1]=2} or {@code name[]=1}).
     */
    public List<Integer> intList(String name, int maxItems) {
        Pattern arrayKey = Pattern.compile(Pattern.quote(name) + "\\[\\d*]");
        List<Integer> values = new ArrayList<>();
        for (String key : Collections.list(request.getParameterNames())) {
            if (key.equals(name) || arrayKey.matcher(key).matches()) {
                for (String raw : request.getParameterValues(key)) {
                    if (raw != null && !raw.isBlank()) {
                        values.add(toInt(name, raw.trim()));
                    }
                }
            }
        }
        if (values.size() > maxItems) {
            throw new BadRequestException("At most " + maxItems + " `" + name + "` values per request");
        }
        return values;
    }

    private static Integer toInt(String name, String value) {
        if (value == null) {
            return null;
        }
        try {
            // The dashboard sometimes sends ids as "12.0"
            return new BigDecimal(value).stripTrailingZeros().intValueExact();
        } catch (NumberFormatException | ArithmeticException e) {
            throw new BadRequestException("`" + name + "` must be a whole number");
        }
    }
}

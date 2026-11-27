package com.invoicemanager.web;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;
import java.time.LocalDate;

public final class Json {

    /**
     * Dates are written as {"year":2020,"month":4,"day":10}, the shape the
     * dashboard and the prediction API already read. Gson can't serialise
     * java.time types by reflection on Java 17+, so this adapter is required.
     */
    static final class LocalDateAdapter extends TypeAdapter<LocalDate> {
        @Override
        public void write(JsonWriter out, LocalDate date) throws IOException {
            if (date == null) {
                out.nullValue();
                return;
            }
            out.beginObject()
                    .name("year").value(date.getYear())
                    .name("month").value(date.getMonthValue())
                    .name("day").value(date.getDayOfMonth())
                    .endObject();
        }

        @Override
        public LocalDate read(JsonReader in) throws IOException {
            if (in.peek() == JsonToken.NULL) {
                in.nextNull();
                return null;
            }
            if (in.peek() == JsonToken.STRING) {
                return LocalDate.parse(in.nextString());
            }
            int year = 0, month = 0, day = 0;
            in.beginObject();
            while (in.hasNext()) {
                switch (in.nextName()) {
                    case "year" -> year = in.nextInt();
                    case "month" -> month = in.nextInt();
                    case "day" -> day = in.nextInt();
                    default -> in.skipValue();
                }
            }
            in.endObject();
            return LocalDate.of(year, month, day);
        }
    }

    public static final Gson GSON = new GsonBuilder()
            .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
            .registerTypeAdapter(LocalDate.class, new LocalDateAdapter().nullSafe())
            .serializeNulls()
            .create();

    private Json() {
    }
}

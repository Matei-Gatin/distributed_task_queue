package com.github.matei.model.helpers;

import com.google.gson.*;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;
import java.time.Instant;

public class InstantAdapter extends TypeAdapter<Instant>
{
    @Override
    public void write(JsonWriter jsonWriter, Instant instant) throws IOException
    {
        jsonWriter.value(instant != null ? instant.toString() : null);
    }

    @Override
    public Instant read(JsonReader jsonReader) throws IOException {
        String str = jsonReader.nextString();
        return str != null && !str.isEmpty() ? Instant.parse(str) : null;
    }
}

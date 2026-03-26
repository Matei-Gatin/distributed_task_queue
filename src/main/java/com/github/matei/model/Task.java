package com.github.matei.model;

import com.github.matei.model.helpers.SerializableRunnable;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.time.Instant;
import java.util.UUID;

@Getter
@ToString
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Task implements SerializableRunnable
{
    @EqualsAndHashCode.Include
    private final String uuid;
    private final String name;
    @Setter
    private String description;
    @Setter
    private Instant startTime = null;
    @Setter
    private Instant endTime = null;
    private final Priority priority;
    private final Type type;
    @Setter
    private Status status;
    private final SerializableRunnable data;

    @Serial
    private static final long serialVersionUID = 1L;

    public final static class Builder
    {
        private String name;
        private String description;
        private Priority priority;
        private Type type;
        private transient SerializableRunnable data;

        public Builder() {}

        public Builder name(String name)
        {
            this.name = name;
            return this;
        }

        public Builder description(String description)
        {
            this.description = description;
            return this;
        }

        public Builder priority(Priority priority)
        {
            this.priority = priority;
            return this;
        }

        public Builder type(Type type)
        {
            this.type = type;
            return this;
        }

        public Builder data(SerializableRunnable data)
        {
            this.data = data;
            return this;
        }

        public Task build()
        {
            return new Task(this);
        }

    }

    public Task(Builder builder)
    {
        this.uuid = UUID.randomUUID().toString();
        this.name = builder.name;
        this.description = builder.description;
        this.priority = builder.priority;
        this.type = builder.type;
        this.status = Status.PENDING;
        this.data = builder.data;
    }

    @Override
    public void run()
    {
        this.data.run();
    }
}

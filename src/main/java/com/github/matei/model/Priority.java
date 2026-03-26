package com.github.matei.model;

import lombok.Getter;



public enum Priority
{
    CRITICAL(1),
    HIGH(2),
    MEDIUM(3),
    LOW(4),
    LOWEST(5);

    @Getter
    private final int priorityNrRepresentation;

    Priority(int priorityNrRepresentation)
    {
        this.priorityNrRepresentation = priorityNrRepresentation;
    }
}

package com.github.matei.model;

import lombok.Data;

@Data
public class TaskRequest
{
    private String name;
    private String description;
    private String priority;
    private String type;
    private String data;
}

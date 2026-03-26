package com.github.matei.model;

import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

@NoArgsConstructor
public final class TaskStatistics
{
    @Getter
    private static final Map<Task, Long> TASK_STATS = Collections.synchronizedMap(new WeakHashMap<>());
}

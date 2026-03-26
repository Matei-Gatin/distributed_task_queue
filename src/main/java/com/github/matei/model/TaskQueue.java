package com.github.matei.model;


import java.util.Collection;
import java.util.Comparator;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.function.Predicate;

public final class TaskQueue
{
    private final BlockingQueue<Task> tasks;

    public TaskQueue()
    {
        this.tasks =
                new PriorityBlockingQueue<>(100,
                        Comparator.comparing(t -> t.getPriority().getPriorityNrRepresentation()));
    }

    public void add(Collection<Task> newTasks)
    {
        tasks.addAll(newTasks);
    }

    public void add(Task task)
    {
        tasks.add(task);
    }

    public boolean removeTask(Task task)
    {
        return tasks.remove(task);
    }

    public boolean removeTaskByFilter(Predicate<Task> filter)
    {
        if (filter == null)
        {
            throw new IllegalArgumentException("Filter cannot be null");
        }

        return tasks.removeIf(filter);
    }

    public BlockingQueue<Task> getTasks()
    {
        return tasks;
    }

    public void clear()
    {
        tasks.clear();
    }
}

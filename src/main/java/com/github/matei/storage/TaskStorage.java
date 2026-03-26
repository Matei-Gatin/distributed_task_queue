package com.github.matei.storage;

import com.github.matei.model.Task;
import com.github.matei.util.Util;

import java.util.List;

public class TaskStorage
{
    private final String storageFilePath;

    public TaskStorage(String storageFilePath)
    {
        this.storageFilePath = storageFilePath;
    }

    public synchronized List<Task> loadStorage()
    {
        return Util.readFile(storageFilePath);
    }

    public synchronized void writeToStorage(Task task)
    {
        Util.writeTaskToFile(storageFilePath, task);
    }

    public synchronized void clearStorage()
    {
        Util.clearFile(storageFilePath);
    }
}

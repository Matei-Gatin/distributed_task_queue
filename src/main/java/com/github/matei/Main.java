package com.github.matei;

import com.github.matei.server.TaskHttpServer;
import com.github.matei.model.TaskQueue;
import com.github.matei.storage.TaskStorage;

public class Main
{
    public static void main(String[] args) throws Exception {
        TaskQueue taskQueue = new TaskQueue();
        TaskStorage taskStorage = new TaskStorage("storage/tasks.dat");

        try (TaskExecutor executor = new TaskExecutor(taskQueue, taskStorage, 4);
            TaskHttpServer httpServer = new TaskHttpServer(taskQueue, taskStorage,8080))
        {
            executor.run();
            httpServer.start();

            // Keep running
            Thread.sleep(Long.MAX_VALUE);
        }
    }
}
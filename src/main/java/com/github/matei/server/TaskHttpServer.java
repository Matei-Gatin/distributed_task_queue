package com.github.matei.server;

import com.github.matei.api.TaskHandler;
import com.github.matei.model.TaskQueue;
import com.github.matei.storage.TaskStorage;
import com.sun.net.httpserver.HttpServer;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

@Slf4j
public class TaskHttpServer implements AutoCloseable
{
    private final HttpServer server;
    private final int port;

    public TaskHttpServer(TaskQueue taskQueue, TaskStorage storage, int port) throws IOException
    {
        this.port = port;
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/tasks", new TaskHandler(taskQueue, storage));
        server.setExecutor(Executors.newFixedThreadPool(4));
    }

    public void start()
    {
        server.start();
        log.info("HTTP server start on port {}", port);
    }

    @Override
    public void close()
    {
        server.stop(0);
        log.info("HTTP server stopped");
    }
}

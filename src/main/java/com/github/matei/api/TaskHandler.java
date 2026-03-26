package com.github.matei.api;

import com.github.matei.model.*;
import com.github.matei.model.helpers.InstantAdapter;
import com.github.matei.model.helpers.SerializableRunnable;
import com.github.matei.storage.TaskStorage;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

@Slf4j
public class TaskHandler implements HttpHandler
{
    private final TaskQueue taskQueue;
    private final TaskStorage taskStorage;
    private final Gson gson;

    public TaskHandler(TaskQueue taskQueue, TaskStorage storage)
    {
        this.taskQueue = taskQueue;
        this.taskStorage = storage;
        this.gson = new GsonBuilder()
                .registerTypeAdapter(Instant.class, new InstantAdapter())
                .setPrettyPrinting()
                .create();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException
    {
        String method = exchange.getRequestMethod();
        String response;
        int statusCode;

        try
        {
            switch (method)
            {
                case "GET" ->
                {
                    String path = exchange.getRequestURI().getPath();
                    if (path.equals("/tasks/stats"))
                    {
                        response = handleGetStats();
                    } else
                    {
                        response = handleGetTasks();
                    }

                    statusCode = 200;
                }
                case "POST" ->
                {
                    response = handleAddTask(exchange);
                    statusCode = 200;
                }
                case "DELETE" ->
                {
                    response = handleDeleteTask(exchange);
                    statusCode = 200;
                }
                default ->
                {
                    response = "Method not allowed";
                    statusCode = 405;
                }
            }
        } catch (Exception e)
        {
            log.error("Error handling request", e);
            response = "Internal server error: " + e.getMessage();
            statusCode = 500;
        }

        exchange.getResponseHeaders().set("Content-Type", "application/json");
        byte[] responseBytes = response.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(statusCode, responseBytes.length);

        try (OutputStream os = exchange.getResponseBody())
        {
            os.write(response.getBytes(StandardCharsets.UTF_8));
        }
    }

    // === Helper Methods ===
    private @NotNull String handleGetTasks() // stats
    {
        List<Task> tasks = taskStorage.loadStorage();
        return gson.toJson(tasks.stream().toList());
    }

    private @NotNull String handleGetStats() // stats
    {
        Map<String, Object> stats = new HashMap<>();

        int statsSize = TaskStatistics.getTASK_STATS().size();
        stats.put("totalTasks", statsSize);

        IntStream
                .range(0, statsSize)
                .forEach(i -> {
                    Map<Task, String> newStats = new HashMap<>();

                    TaskStatistics.getTASK_STATS()
                            .forEach((key, value) -> newStats.put(key, String.format("%s millis", value)));

                    stats.put("taskDetails", newStats);
                });

        return gson.toJson(stats);
    }

    private String handleAddTask(HttpExchange exchange) throws IOException
    {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        // parse JSON
        /*
            {
                "name": "emailTask",
                "description": "Send email",
                "priority": "HIGH",
                "type": "SEND_EMAIL",
                "data": "thedackchair@gmail.com"
            }
         */
        try
        {
            TaskRequest request = gson.fromJson(body, TaskRequest.class);

            // validate and convert
            Priority priority = Priority.valueOf(request.getPriority().toUpperCase());
            Type type = Type.valueOf(request.getType().toUpperCase());

            // Create runnable based on type and data
            SerializableRunnable taskLogic = createTaskLogic(type, request.getData());

            Task task = new Task.Builder()
                    .name(request.getName())
                    .description(request.getDescription())
                    .priority(priority)
                    .type(type)
                    .data(taskLogic)
                    .build();

            taskQueue.add(task);

            return gson.toJson(Map.of(
                    "message", "Task added successfully",
                    "uuid", task.getUuid()
            ));
        } catch (IllegalArgumentException e)
        {
            log.error("Invalid task data: {}", e.getMessage());
            return gson.toJson(Map.of("error", "Invalid priority or type: " + e.getMessage()));
        }
    }

    private SerializableRunnable createTaskLogic(Type type, String data)
    {
        return switch (type)
        {
            case SEND_EMAIL -> () ->
            {
                log.info("Sending email to: {}", data);
                // simulate email sending

                try { Thread.sleep(2000); } catch (InterruptedException ignored) {}
            };

            case PROCESS_IMAGE -> () ->
            {
                log.info("Processing image: {}", data);
                // simulate processing image

                try {Thread.sleep(5000);} catch (InterruptedException ignored) {}
            };

            case PROCESS_VIDEO -> () ->
            {
                log.info("Processing video: {}", data);
                // simulate processing video

                try {Thread.sleep(5000);} catch (InterruptedException ignored) {}
            };

            case AGGREGATE_LOGS -> () ->
            {
                log.info("Aggregating logs from: {}", data);
                // simulate aggregating logs
                try {Thread.sleep(1500);} catch (InterruptedException ignored) {}
            };
        };
    }

    private String handleDeleteTask(HttpExchange exchange)
    {
        String query = exchange.getRequestURI().getQuery();

        if (query == null || !query.startsWith("uuid="))
        {
            return gson.toJson(Map.of(
                    "error", "Missing uuid parameter"
            ));
        }

        String uuid = query.substring(5); // remove "uuid="

        boolean removed = taskQueue.removeTaskByFilter(task -> task.getUuid().equals(uuid));

        if (removed)
        {
            return gson.toJson(Map.of("message", "Task deleted successfully"));
        } else
        {
            return gson.toJson(Map.of("error", "Task not found"));
        }
    }
}

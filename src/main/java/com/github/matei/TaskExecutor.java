package com.github.matei;

import com.github.matei.model.Status;
import com.github.matei.model.Task;
import com.github.matei.model.TaskQueue;
import com.github.matei.model.TaskStatistics;
import com.github.matei.storage.TaskStorage;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;

@Slf4j
public class TaskExecutor implements AutoCloseable
{
    private final TaskQueue taskQueue;
    private final ExecutorService executor;
    private final ExecutorService failedTaskExecutor;
    private final int nrOfThreads;
    private final TaskStorage taskStorage;
    private volatile boolean isRunning = false;
    //
    private final Set<Task> inMemoryTaskList;

    //
    private final static int MAX_RETRIES = 3;
    private final Map<Task, Integer> retryCounts = new ConcurrentHashMap<>();
    private final Queue<Task> failedTasks = new ConcurrentLinkedQueue<>();

    public TaskExecutor(TaskQueue taskQueue, TaskStorage taskStorage, int nrOfThreads)
    {
        this.taskQueue = taskQueue;
        this.nrOfThreads = nrOfThreads;
        this.taskStorage = taskStorage;
        this.inMemoryTaskList = ConcurrentHashMap.newKeySet();

        this.executor = Executors.newFixedThreadPool(nrOfThreads);
        this.failedTaskExecutor = Executors.newSingleThreadExecutor();
    }

    public void run()
    {
        if (isRunning)
        {
            log.debug("Task executor already running.");
            return;
        }

        isRunning = true;

        inMemoryTaskList.addAll(taskStorage.loadStorage());

        startFailedTaskRetryPolicy();

        for (int i = 0; i < nrOfThreads; i++)
        {
            executor.execute(() -> {
                while (isRunning) {
                    try {
                        Task taskToExecute = taskQueue.getTasks().take(); // blocking take() method

                        executeTask(taskToExecute, Thread.currentThread().threadId());

                        if (!inMemoryTaskList.contains(taskToExecute) && taskToExecute.getStatus() == Status.COMPLETED)
                        {
                            inMemoryTaskList.add(taskToExecute);
                            taskStorage.writeToStorage(taskToExecute);
                        }

                    } catch (InterruptedException e) {
                        log.error("Exception while executing task");
                        Thread.currentThread().interrupt();
                        return;
                    }
                }

                log.error("Executor thread with #id {} stopped", Thread.currentThread().threadId());
            });
        }

    }

    public void executeTask(Task task, long threadId)
    {
        if (task == null)
        {
            throw new RuntimeException("No tasks to execute.");
        }

        log.info("Thread {} is starting execution on Task {}", threadId, task.getUuid());
        //
        Instant startTime = Instant.now();
        task.setStartTime(startTime);
        //
        task.setStatus(Status.RUNNING);

        try {
            executeTaskObjective(task);

            task.setStatus(Status.COMPLETED);
            // remove task from queue when completed
            taskQueue.removeTask(task);
            Duration endTime = Duration.between(startTime, Instant.now()); // task stats
            TaskStatistics.getTASK_STATS().put(task, endTime.toMillis());
            task.setEndTime(Instant.now());
        } catch (Exception e)
        {
            log.error("Error while executing Task {}", task.getUuid());

            task.setStatus(Status.FAILED);
            // remove task from queue when failed --> add to failedQueueTask
            taskQueue.removeTask(task);
            failedTasks.add(task);

            Duration endTime = Duration.between(startTime, Instant.now());
            TaskStatistics.getTASK_STATS().put(task, endTime.toMillis()); // task stats
            task.setEndTime(Instant.now());
        }
    }

    public void executeTaskObjective(Task task) throws Exception
    {
        // simulating work
        task.run();
    }

    public void startFailedTaskRetryPolicy()
    {
        failedTaskExecutor.execute(() ->
        {
            while (isRunning)
            {
                if (!failedTasks.isEmpty())
                {
                    Task failedTask = failedTasks.poll();
//                    int retries = retryCounts.getOrDefault(failedTask, 0);
                    int newRetryCount = retryCounts.merge(failedTask, 1, Integer::sum);
                    if (newRetryCount < MAX_RETRIES)
                    {
                        taskQueue.add(failedTask);
                    } else
                    {
                        log.error("Task {} failed after {} retries", failedTask.getUuid(), MAX_RETRIES);
                    }
                }

                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e)
                {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });
    }

    @Override
    public void close() throws Exception
    {
        if (!isRunning)
        {
            log.error("TaskExecutor is already closed");
            throw new IllegalStateException("TaskExecutor is already closed.");
        }

        isRunning = false;
        this.executor.shutdown();
        this.failedTaskExecutor.shutdown();

        if (!executor.awaitTermination(6, TimeUnit.SECONDS)
            && !failedTaskExecutor.awaitTermination(3, TimeUnit.SECONDS))
        {
            if (!executor.awaitTermination(6, TimeUnit.SECONDS) &&
                !failedTaskExecutor.awaitTermination(3, TimeUnit.SECONDS))
            {
                // forcing shutdown
                executor.shutdownNow();
                failedTaskExecutor.shutdownNow();
            }
        }

        if (isRunning)
        {
            log.info("Task Executor is still running");
        } else
        {
            log.info("Task Executor closed successfully");
        }
    }
}

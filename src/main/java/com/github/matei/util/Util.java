package com.github.matei.util;

import com.github.matei.model.helpers.AppendableObjectOutputStream;
import com.github.matei.model.Task;
import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

@Slf4j
public final class Util
{
    private Util()
    {
        throw new AssertionError("Utility class shouldn't be instantiated via reflection");
    }

    public static void writeTaskToFile(String path, Task task)
    {
        try {
            createDirectories(path);
        } catch (IOException e)
        {
            log.error("Error occurred while trying to create path {}", path);
            throw new RuntimeException(e.getMessage(), e);
        }

        File file = new File(path);

        boolean fileExists = file.exists() && file.length() > 0;

        try (FileOutputStream fos = new FileOutputStream(path, true);
             ObjectOutputStream oos = fileExists
                     ? new AppendableObjectOutputStream(fos)
                     : new ObjectOutputStream(fos))
        {
            oos.writeObject(task);
            oos.flush();
        } catch (IOException e)
        {
            log.error("Failed to write task to storage", e);
        }
    }

    public static void clearFile(String path)
    {
        Path filePath = Paths.get(path);

        if (!fileExists(path))
        {
            return;
        }

        try {
            Files.newBufferedWriter(filePath, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e)
        {
            log.error("Error while trying to clean the file {}", path);
            e.printStackTrace();
        }
    }

    public static List<Task> readFile(String path)
    {
        if (!fileExists(path))
        {
            return new ArrayList<>();
        }

        List<Task> tasks = new ArrayList<>();

        try (ObjectInputStream fileReader =
                     new ObjectInputStream(new FileInputStream(path)))
        {
            while (true)
            {
                try
                {
                    Task task = (Task) fileReader.readObject();
                    tasks.add(task);
                } catch (EOFException e)
                {
                    log.debug("Finished reading file {}", path);
                    break;
                }
            }

        } catch (Exception e)
        {
            log.error("Error while reading file {}", path);
            throw new RuntimeException(e.getMessage(), e);
        }

        return tasks;
    }

    // === Helper Methods ===
    private static void createFile(String fileName) throws IOException
    {
        Path filePath = Paths.get(fileName);
        if (!fileExists(fileName))
        {
            createDirectories(fileName);
            Files.createFile(filePath);
        }
    }

    public static void createDirectories(String fileName) throws IOException
    {
        Path dirsPath = Paths.get(fileName).getParent();
        if (dirsPath == null)
        {
            return;
        }

        Files.createDirectories(dirsPath);
    }

    public static boolean fileExists(String fileName)
    {
        Path path = Paths.get(fileName);

        return Files.exists(path);
    }
}

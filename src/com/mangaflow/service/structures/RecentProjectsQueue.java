package com.mangaflow.service.structures;

import com.mangaflow.model.Project;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

/**
 * Bounded FIFO queue that keeps the most recently enqueued projects up to a
 * fixed capacity, evicting the oldest entries.
 */
public class RecentProjectsQueue {
    private final int capacity;
    private final Queue<Project> queue = new LinkedList<>();

    public RecentProjectsQueue(int capacity) {
        this.capacity = Math.max(1, capacity);
    }

    public void enqueue(Project project) {
        queue.offer(project);
        // Drop the oldest project whenever the bounded window is exceeded.
        while (queue.size() > capacity) {
            queue.poll();
        }
    }

    public int size() {
        return queue.size();
    }

    public List<Project> newestFirst() {
        // Queue order is oldest-to-newest, so reverse it for presentation.
        List<Project> projects = new ArrayList<>(queue);
        Collections.reverse(projects);
        return projects;
    }

    public List<Project> fifoSnapshot() {
        return new ArrayList<>(queue);
    }
}

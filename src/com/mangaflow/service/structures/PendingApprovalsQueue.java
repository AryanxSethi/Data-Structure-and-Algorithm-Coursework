package com.mangaflow.service.structures;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

/**
 * FIFO queue of approval items, preserving the submission order in which
 * stages begin waiting for the administrator.
 */
public class PendingApprovalsQueue {
    private final Queue<ApprovalItem> queue = new ArrayDeque<>();

    public void enqueue(ApprovalItem item) {
        queue.offer(item);
    }

    public int size() {
        return queue.size();
    }

    public boolean isEmpty() {
        return queue.isEmpty();
    }

    /**
     * Returns a defensive copy in FIFO order, oldest submission first.
     */
    public List<ApprovalItem> snapshot() {
        return new ArrayList<>(queue);
    }
}

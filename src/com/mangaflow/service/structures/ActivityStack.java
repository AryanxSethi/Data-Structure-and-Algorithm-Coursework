package com.mangaflow.service.structures;

import com.mangaflow.model.Activity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Stack;

/**
 * LIFO stack of activities rebuilt from chronological entries so the top of
 * the stack is always the newest event.
 */
public class ActivityStack {
    private final Stack<Activity> stack = new Stack<>();

    public void rebuild(Collection<Activity> chronologicalActivities) {
        stack.clear();
        // Push in chronological order so pop() returns the most recent event first.
        for (Activity activity : chronologicalActivities) {
            stack.push(activity);
        }
    }

    public int size() {
        return stack.size();
    }

    public List<Activity> newestFirst(int limit) {
        // Peek from a copy so the caller cannot mutate the stored stack.
        Stack<Activity> copy = new Stack<>();
        copy.addAll(stack);
        List<Activity> result = new ArrayList<>();
        while (!copy.isEmpty() && result.size() < limit) {
            result.add(copy.pop());
        }
        return result;
    }
}

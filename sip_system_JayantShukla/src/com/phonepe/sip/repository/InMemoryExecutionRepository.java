package com.phonepe.sip.repository;

import com.phonepe.sip.model.ExecutionRecord;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class InMemoryExecutionRepository implements ExecutionRepository {
    private final ConcurrentHashMap<String, CopyOnWriteArrayList<ExecutionRecord>> recordsBySip =
            new ConcurrentHashMap<>();

    @Override
    public void save(ExecutionRecord record) {
        Objects.requireNonNull(record, "record");
        recordsBySip.computeIfAbsent(record.getSipId(), key -> new CopyOnWriteArrayList<>())
                .add(record);
    }

    @Override
    public List<ExecutionRecord> findBySipId(String sipId) {
        if (sipId == null) {
            return List.of();
        }
        return List.copyOf(recordsBySip.getOrDefault(sipId, new CopyOnWriteArrayList<>()));
    }

    @Override
    public List<ExecutionRecord> findAll() {
        return recordsBySip.values().stream()
                .flatMap(List::stream)
                .toList();
    }
}

package com.phonepe.sip.repository;

import com.phonepe.sip.model.SipPlan;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemorySipRepository implements SipRepository {
    private final ConcurrentHashMap<String, SipPlan> store = new ConcurrentHashMap<>();

    @Override
    public void save(SipPlan plan) {
        Objects.requireNonNull(plan, "plan");
        store.put(plan.getSipId(), plan);
    }

    @Override
    public Optional<SipPlan> findById(String sipId) {
        if (sipId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(store.get(sipId));
    }

    @Override
    public List<SipPlan> findAll() {
        return List.copyOf(store.values());
    }

    @Override
    public List<SipPlan> findByUserId(String userId) {
        if (userId == null) {
            return List.of();
        }
        return store.values().stream()
                .filter(plan -> plan.getUserId().equals(userId))
                .toList();
    }
}

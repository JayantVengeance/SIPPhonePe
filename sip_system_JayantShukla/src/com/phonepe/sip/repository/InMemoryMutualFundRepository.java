package com.phonepe.sip.repository;

import com.phonepe.sip.model.MutualFund;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryMutualFundRepository implements MutualFundRepository {
    private final ConcurrentHashMap<String, MutualFund> store = new ConcurrentHashMap<>();

    @Override
    public void save(MutualFund fund) {
        Objects.requireNonNull(fund, "fund");
        store.put(fund.getCode(), fund);
    }

    @Override
    public Optional<MutualFund> findByCode(String code) {
        if (code == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(store.get(code));
    }

    @Override
    public List<MutualFund> findAll() {
        return List.copyOf(store.values());
    }
}

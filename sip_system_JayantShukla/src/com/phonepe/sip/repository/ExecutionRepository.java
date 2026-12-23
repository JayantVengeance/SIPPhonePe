package com.phonepe.sip.repository;

import com.phonepe.sip.model.ExecutionRecord;

import java.util.List;

public interface ExecutionRepository {
    void save(ExecutionRecord record);
    List<ExecutionRecord> findBySipId(String sipId);
    List<ExecutionRecord> findAll();
}

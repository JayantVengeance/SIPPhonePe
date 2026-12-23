package com.phonepe.sip.repository;

import com.phonepe.sip.model.SipPlan;

import java.util.List;
import java.util.Optional;

public interface SipRepository {
    void save(SipPlan plan);
    Optional<SipPlan> findById(String sipId);
    List<SipPlan> findAll();
    List<SipPlan> findByUserId(String userId);
}

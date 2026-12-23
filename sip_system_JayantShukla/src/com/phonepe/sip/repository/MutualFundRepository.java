package com.phonepe.sip.repository;

import com.phonepe.sip.model.MutualFund;

import java.util.List;
import java.util.Optional;

public interface MutualFundRepository {
    void save(MutualFund fund);
    Optional<MutualFund> findByCode(String code);
    List<MutualFund> findAll();
}

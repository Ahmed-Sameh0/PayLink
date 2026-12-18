package com.paylink.fees.application.ports;

import java.util.List;

import com.paylink.fees.domain.Promotion;

public interface PromotionRepository {

    List<Promotion> findByBillerCode(String billerCode);
}

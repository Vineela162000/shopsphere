package com.shopsphere.backend.controller;

import com.shopsphere.backend.service.DailySalesEtlService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/etl")
public class EtlController {

    private final DailySalesEtlService etlService;

    public EtlController(DailySalesEtlService etlService) {
        this.etlService = etlService;
    }

    @PostMapping("/daily-sales")
    public Map<String, Object> runDailySales() {
        return etlService.run();
    }
}
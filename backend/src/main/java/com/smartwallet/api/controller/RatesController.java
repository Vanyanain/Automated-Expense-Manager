package com.smartwallet.api.controller;

import com.smartwallet.api.service.ExchangeRateService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/rates")
public class RatesController {

    private final ExchangeRateService rateService;

    public RatesController(ExchangeRateService rateService) {
        this.rateService = rateService;
    }

    @GetMapping
    public Map<String, Object> rates(@RequestParam(defaultValue = "USD") String base) {
        return rateService.getRates(base);
    }
}

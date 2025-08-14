package com.wsk.SEMS.Service;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Service
public class CurrencyConversionService {
    private final Map<String, Map<String, BigDecimal>> conversionRates = new HashMap<>();


    public CurrencyConversionService(){
        Map<String,BigDecimal> usdRates = new HashMap<>();
        usdRates.put("NGN",new BigDecimal("1600.0"));
        usdRates.put("EUR",new BigDecimal("0.85"));
        usdRates.put("GBP",new BigDecimal("0.73"));

        Map<String, BigDecimal> eurRates = new HashMap<>();
        eurRates.put("NGN",new BigDecimal("1882.35"));
        eurRates.put("GBP",new BigDecimal("0.8"));
        eurRates.put("USD",new BigDecimal("1.18"));

        Map<String, BigDecimal> gbpRates = new HashMap<>();
        gbpRates.put("USD", new BigDecimal("1.37"));
        gbpRates.put("EUR", new BigDecimal("1.16"));
        gbpRates.put("NGN", new BigDecimal("2189.04"));

        Map<String, BigDecimal> ngnRates = new HashMap<>();
        ngnRates.put("USD", new BigDecimal("0.000625"));
        ngnRates.put("EUR", new BigDecimal("0.000531"));
        ngnRates.put("GBP", new BigDecimal("0.000457"));



        conversionRates.put("USD", usdRates);
        conversionRates.put("EUR", eurRates);
        conversionRates.put("GBP", gbpRates);
        conversionRates.put("NGN", ngnRates);

    }

    public BigDecimal convert(BigDecimal amount,String fromCurrency,String toCurrency){
            if(fromCurrency.equals(toCurrency)){
                return amount;
            }

            BigDecimal rate = conversionRates.get(fromCurrency).get(toCurrency);
            if(rate == null){
                throw new RuntimeException("Conversion rate not available for " + fromCurrency + " to " + toCurrency);
        }

            return amount.multiply(rate);
    }
}

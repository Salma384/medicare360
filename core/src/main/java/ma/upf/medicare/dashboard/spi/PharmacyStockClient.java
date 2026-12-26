package ma.upf.medicare.dashboard.spi;

import ma.upf.medicare.dashboard.model.StockOutIndicatorDto;

/**
 * REST client contract for retrieving medication stock-outs from pharmacy-service.
 */
public interface PharmacyStockClient {

    StockOutIndicatorDto fetchStockOuts();
}

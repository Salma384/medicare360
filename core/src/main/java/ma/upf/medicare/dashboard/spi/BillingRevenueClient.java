package ma.upf.medicare.dashboard.spi;

import ma.upf.medicare.dashboard.model.DashboardPeriod;
import ma.upf.medicare.dashboard.model.RevenueIndicatorDto;

/**
 * REST client contract for retrieving authorized revenue metrics from billing-service.
 */
public interface BillingRevenueClient {

    RevenueIndicatorDto fetchRevenue(DashboardPeriod period);
}

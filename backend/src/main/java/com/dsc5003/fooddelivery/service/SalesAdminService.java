package com.dsc5003.fooddelivery.service;

import com.dsc5003.fooddelivery.common.BusinessException;
import com.dsc5003.fooddelivery.common.ErrorCode;
import com.dsc5003.fooddelivery.mapper.SalesMapper;
import com.dsc5003.fooddelivery.model.vo.DailySalesRow;
import com.dsc5003.fooddelivery.model.vo.DailySalesVO;
import com.dsc5003.fooddelivery.model.vo.DishSalesRow;
import com.dsc5003.fooddelivery.model.vo.DishSalesVO;
import com.dsc5003.fooddelivery.model.vo.ExplainVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
public class SalesAdminService {

    private final SalesMapper salesMapper;

    public SalesAdminService(SalesMapper salesMapper) {
        this.salesMapper = salesMapper;
    }

    /**
     * Q14: lifetime units and revenue for one dish through the covering index.
     */
    public DishSalesVO dishSales(Long dishId) {
        DishSalesRow row = salesMapper.selectDishSales(dishId);
        if (row == null) {
            return new DishSalesVO(dishId, 0L, BigDecimal.ZERO.setScale(2));
        }
        return new DishSalesVO(dishId,
                row.getUnitsSold() == null ? 0L : row.getUnitsSold(),
                row.getGrossRevenue() == null ? BigDecimal.ZERO.setScale(2) : row.getGrossRevenue());
    }

    /**
     * Q15a (live JOIN) or Q15b (pre-aggregated), with an inclusive date range.
     */
    public List<DailySalesVO> daily(String source, LocalDate fromDate, LocalDate toDate) {
        LocalDate to = toDate == null ? LocalDate.now() : toDate;
        LocalDate from = fromDate == null ? to.minusDays(29) : fromDate;
        if (from.isAfter(to)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "from must be on or before to");
        }
        List<DailySalesRow> rows;
        if ("preagg".equalsIgnoreCase(source)) {
            rows = salesMapper.selectDailyPreagg(from, to.plusDays(1));
        } else if ("live".equalsIgnoreCase(source) || source == null || source.isBlank()) {
            rows = salesMapper.selectDailyLive(from.atStartOfDay(), to.plusDays(1).atStartOfDay());
        } else {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "source must be live or preagg");
        }
        return rows.stream().map(this::toVo).toList();
    }

    public ExplainVO explain(String query, Long userId, Long dishId, LocalDate fromDate, LocalDate toDate) {
        LocalDate to = toDate == null ? LocalDate.now() : toDate;
        LocalDate from = fromDate == null ? to.minusDays(29) : fromDate;
        if (from.isAfter(to)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "from must be on or before to");
        }
        String key = query == null ? "" : query.toLowerCase();
        return switch (key) {
            case "q12" -> new ExplainVO("q12",
                    salesMapper.explainUserStats(userId == null ? 1L : userId));
            case "q14" -> new ExplainVO("q14",
                    salesMapper.explainDishSales(dishId == null ? 1L : dishId));
            case "q15a" -> new ExplainVO("q15a",
                    salesMapper.explainDailyLive(from.atStartOfDay(), to.plusDays(1).atStartOfDay()));
            case "q15b" -> new ExplainVO("q15b",
                    salesMapper.explainDailyPreagg(from, to.plusDays(1)));
            default -> throw new BusinessException(ErrorCode.BAD_REQUEST, "Unknown query: " + query);
        };
    }

    private DailySalesVO toVo(DailySalesRow row) {
        return new DailySalesVO(row.getCategoryId(), row.getDishId(), row.getDishName(),
                row.getTotalOrders() == null ? 0L : row.getTotalOrders(),
                row.getTotalQuantity() == null ? 0L : row.getTotalQuantity(),
                row.getTotalRevenue() == null
                        ? BigDecimal.ZERO.setScale(2)
                        : row.getTotalRevenue().setScale(2, RoundingMode.HALF_UP));
    }
}

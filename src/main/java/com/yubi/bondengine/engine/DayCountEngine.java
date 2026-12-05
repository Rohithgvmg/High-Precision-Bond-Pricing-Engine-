package com.yubi.bondengine.engine;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class DayCountEngine {

    public enum Convention {
        ACT_365,
        ACT_360,
        THIRTY_360
    }

    public static double yearFraction(LocalDate startDate, LocalDate endDate, Convention convention) {
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Start date cannot be after end date.");
        }

        switch (convention) {
            case ACT_365:
                long days365 = ChronoUnit.DAYS.between(startDate, endDate);
                return (double) days365 / 365.0;

            case ACT_360:
                long days360 = ChronoUnit.DAYS.between(startDate, endDate);
                return (double) days360 / 360.0;

            case THIRTY_360:
                int y1 = startDate.getYear();
                int m1 = startDate.getMonthValue();
                int d1 = startDate.getDayOfMonth();

                int y2 = endDate.getYear();
                int m2 = endDate.getMonthValue();
                int d2 = endDate.getDayOfMonth();

                if (d1 == 31) d1 = 30;
                if (d2 == 31 && d1 >= 30) d2 = 30;

                long days = (y2 - y1) * 360L + (m2 - m1) * 30L + (d2 - d1);
                return (double) days / 360.0;

            default:
                throw new IllegalArgumentException("Unsupported day count convention");
        }
    }
}


package dev.oumuv.budlog.summary;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Result;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

@Mapper
public interface SummaryMapper {

    @Select({
            "WITH days AS (SELECT CAST(#{first} AS date) + n AS day FROM generate_series(0, #{days} - 1) n),",
            "feedings AS (SELECT (start_time AT TIME ZONE #{zone})::date AS day,",
            " SUM(amount_ml) FILTER (WHERE feeding_type <> 'BREAST_DIRECT') AS amount,",
            " COUNT(*) FILTER (WHERE feeding_type <> 'BREAST_DIRECT' AND amount_ml > 0) AS bottles,",
            " SUM(GREATEST(0, TRUNC(EXTRACT(EPOCH FROM (end_time - start_time)) / 60)))",
            " FILTER (WHERE feeding_type = 'BREAST_DIRECT') AS minutes",
            " FROM feeding_record WHERE baby_id = #{babyId} AND deleted_at IS NULL",
            " AND start_time >= #{start} AND start_time < #{end} GROUP BY 1),",
            "storage AS (SELECT (stored_at AT TIME ZONE #{zone})::date AS day,",
            " SUM(amount_ml) AS amount, COUNT(*) AS entries FROM milk_storage_record",
            " WHERE baby_id = #{babyId} AND deleted_at IS NULL AND stored_at >= #{start} AND stored_at < #{end} GROUP BY 1),",
            "weights AS (SELECT record_date AS day, weight_kg FROM weight_record",
            " WHERE baby_id = #{babyId} AND deleted_at IS NULL AND record_date >= #{first}",
            " AND record_date < CAST(#{first} AS date) + #{days})",
            "SELECT day AS date, COALESCE(f.amount, 0) AS bottle_amount_ml, COALESCE(f.bottles, 0) AS bottle_count,",
            " COALESCE(f.minutes, 0) AS direct_minutes, COALESCE(s.amount, 0) AS stored_milk_amount_ml,",
            " COALESCE(s.entries, 0) AS storage_count, w.weight_kg FROM days LEFT JOIN feedings f USING(day)",
            " LEFT JOIN storage s USING(day) LEFT JOIN weights w USING(day) ORDER BY day"
    })
    @Results({
            @Result(column = "bottle_amount_ml", property = "bottleAmountMl"),
            @Result(column = "bottle_count", property = "bottleCount"),
            @Result(column = "direct_minutes", property = "directMinutes"),
            @Result(column = "stored_milk_amount_ml", property = "storedMilkAmountMl"),
            @Result(column = "storage_count", property = "storageCount"),
            @Result(column = "weight_kg", property = "weightKg")
    })
    List<TrendDay> selectTrends(@Param("babyId") Long babyId, @Param("first") LocalDate first,
                                @Param("days") int days, @Param("zone") String zone,
                                @Param("start") OffsetDateTime start, @Param("end") OffsetDateTime end);

    // Independent aggregates avoid multiplying counts/amounts through joins.
    // Truncate each direct-feeding duration before summing, matching Duration.toMinutes().
    @Select({
            "SELECT f.feeding_count, f.bottle_amount_ml, f.direct_feeding_minutes,",
            "       m.milk_storage_count, m.stored_milk_amount_ml, d.pee_count, d.poop_count",
            "FROM (SELECT COUNT(*) AS feeding_count,",
            " COALESCE(SUM(CASE WHEN feeding_type <> 'BREAST_DIRECT' THEN amount_ml ELSE 0 END), 0) AS bottle_amount_ml,",
            " COALESCE(SUM(CASE WHEN feeding_type = 'BREAST_DIRECT' AND end_time IS NOT NULL",
            "   THEN GREATEST(0, TRUNC(EXTRACT(EPOCH FROM (end_time - start_time)) / 60))",
            "   ELSE 0 END), 0) AS direct_feeding_minutes",
            " FROM feeding_record WHERE baby_id = #{babyId} AND deleted_at IS NULL",
            " AND start_time >= #{start,jdbcType=TIMESTAMP_WITH_TIMEZONE}",
            " AND start_time < #{end,jdbcType=TIMESTAMP_WITH_TIMEZONE}) f",
            "CROSS JOIN (SELECT COUNT(*) FILTER (WHERE record_type IN ('PEE', 'BOTH')) AS pee_count,",
            " COUNT(*) FILTER (WHERE record_type IN ('POOP', 'BOTH')) AS poop_count",
            " FROM diaper_record WHERE baby_id = #{babyId} AND deleted_at IS NULL",
            " AND record_time >= #{start,jdbcType=TIMESTAMP_WITH_TIMEZONE}",
            " AND record_time < #{end,jdbcType=TIMESTAMP_WITH_TIMEZONE}) d",
            "CROSS JOIN (SELECT COUNT(*) AS milk_storage_count, COALESCE(SUM(amount_ml), 0) AS stored_milk_amount_ml",
            " FROM milk_storage_record WHERE baby_id = #{babyId} AND deleted_at IS NULL",
            " AND stored_at >= #{start,jdbcType=TIMESTAMP_WITH_TIMEZONE}",
            " AND stored_at < #{end,jdbcType=TIMESTAMP_WITH_TIMEZONE}) m"
    })
    @Results({
            @Result(column = "feeding_count", property = "feedingCount"),
            @Result(column = "bottle_amount_ml", property = "bottleAmountMl"),
            @Result(column = "direct_feeding_minutes", property = "directFeedingMinutes"),
            @Result(column = "milk_storage_count", property = "milkStorageCount"),
            @Result(column = "stored_milk_amount_ml", property = "storedMilkAmountMl"),
            @Result(column = "pee_count", property = "peeCount"),
            @Result(column = "poop_count", property = "poopCount")
    })
    SummaryTotals selectCore(@Param("babyId") Long babyId,
                             @Param("start") OffsetDateTime start,
                             @Param("end") OffsetDateTime end);

    @Select({
            "SELECT (SELECT weight_kg FROM weight_record",
            " WHERE baby_id = #{babyId} AND deleted_at IS NULL",
            " AND measured_at >= #{start,jdbcType=TIMESTAMP_WITH_TIMEZONE}",
            " AND measured_at < #{end,jdbcType=TIMESTAMP_WITH_TIMEZONE}",
            " ORDER BY measured_at DESC, id DESC LIMIT 1) AS weight_kg,",
            " (SELECT COUNT(*) FROM event_record WHERE baby_id = #{babyId} AND deleted_at IS NULL",
            " AND occurred_at >= #{start,jdbcType=TIMESTAMP_WITH_TIMEZONE}",
            " AND occurred_at < #{end,jdbcType=TIMESTAMP_WITH_TIMEZONE}) AS event_count"
    })
    @Results({
            @Result(column = "weight_kg", property = "weightKg"),
            @Result(column = "event_count", property = "eventCount")
    })
    SummaryTotals selectExtras(@Param("babyId") Long babyId,
                               @Param("start") OffsetDateTime start,
                               @Param("end") OffsetDateTime end);
}

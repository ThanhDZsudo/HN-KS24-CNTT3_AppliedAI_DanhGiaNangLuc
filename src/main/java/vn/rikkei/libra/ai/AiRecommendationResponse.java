package vn.rikkei.libra.ai;

import java.util.List;

/** Phản hồi trả về cho POST /api/ai/recommendations. */
public record AiRecommendationResponse(String query, List<AiRecommendationItem> items, String model) {
}

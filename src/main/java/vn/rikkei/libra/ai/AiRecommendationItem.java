package vn.rikkei.libra.ai;

/** Một cuốn sách được AI gợi ý sau khi đã đối chiếu với CSDL. */
public record AiRecommendationItem(Long bookId, String title, String author, String reason) {
}

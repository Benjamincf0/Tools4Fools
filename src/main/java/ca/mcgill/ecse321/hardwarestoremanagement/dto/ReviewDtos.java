package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import java.sql.Date;
import java.util.List;

public final class ReviewDtos {
  private ReviewDtos() {}

  /** rating is 1 to 5; comment is optional. */
  public record Request(Integer rating, String comment) {}

  public record Response(int id, int rating, String comment, Date date, String authorUsername) {}

  /** averageRating is 0 when there are no reviews. Reviews are newest first. */
  public record Summary(double averageRating, int count, List<Response> reviews) {}

  /** reason says why canReview is false, and is null otherwise; review is null if the customer has none. */
  public record Mine(boolean canReview, String reason, Response review) {}
}

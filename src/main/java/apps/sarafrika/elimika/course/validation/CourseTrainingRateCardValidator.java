package apps.sarafrika.elimika.course.validation;

import apps.sarafrika.elimika.course.dto.CourseTrainingRateCardDTO;
import apps.sarafrika.elimika.course.util.enums.TrainingRateCell;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * A method is offered when either basis is priced; it may be priced hourly, daily or both, and every
 * priced basis must be above zero and at least the minimum fee. An unpriced basis is simply not offered.
 */
@Component
public class CourseTrainingRateCardValidator {

    public void validateAgainstMinimum(CourseTrainingRateCardDTO rateCard, BigDecimal minimumTrainingFee) {
        if (rateCard == null) {
            throw new IllegalArgumentException("Rate card is required");
        }
        BigDecimal floor = minimumTrainingFee != null ? minimumTrainingFee : BigDecimal.ZERO;

        boolean offersAMethod = false;
        for (TrainingRateCell cell : TrainingRateCell.values()) {
            BigDecimal value = cell.read(rateCard);
            if (value != null) {
                offersAMethod = true;
                validatePricedCell(cell, value, floor);
            }
        }
        if (!offersAMethod) {
            throw new IllegalArgumentException(
                    "At least one training method must be offered, with an hourly or daily rate");
        }
    }

    private void validatePricedCell(TrainingRateCell cell, BigDecimal value, BigDecimal floor) {
        if (value.signum() <= 0) {
            throw new IllegalArgumentException(String.format(
                    "%s must be greater than zero; leave it empty when %s training is not offered on that basis",
                    cell.fieldName(), cell.methodLabel()));
        }
        if (value.compareTo(floor) < 0) {
            throw new IllegalArgumentException(String.format(
                    "%s cannot be less than the minimum training fee of %s",
                    cell.fieldName(), floor.stripTrailingZeros().toPlainString()));
        }
    }
}

package cse.oom.team14.pricing;

/** The seat fee and reservation terms fixed when the quote was calculated. */
public sealed interface PricingQuote permits CalculatedPricingQuote {
    Strategy strategy();

    long seatFeeWon();

    PricingRequest request();

    enum Strategy {
        HOURLY,
        NIGHT_DISCOUNT,
        FLAT_RATE
    }
}

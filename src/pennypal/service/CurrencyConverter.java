package pennypal.service;

import pennypal.model.LivingCostProfile;

/**
 * Converts currency using locally stored reference rates and answers
 * cost-of-living estimates. All rates/estimates come from text files;
 * they are reference values, never live market rates.
 */
public class CurrencyConverter {

    // rate pairs stored in parallel arrays
    private String[] rateBase = new String[100];
    private String[] rateTarget = new String[100];
    private double[] rateValue = new double[100];
    private String[] rateSource = new String[100];
    private String[] rateUpdated = new String[100];
    private String[] rateType = new String[100];
    private int rateCount = 0;

    private LivingCostProfile[] livingCosts = new LivingCostProfile[200];
    private int livingCostCount = 0;

    /** Used by FileManager when loading saved rates. */
    public void addRateDirect(String base, String target, double rate,
                              String source, String updated, String dataType) {
        if (rateCount >= rateBase.length) {
            throw new IllegalStateException("Exchange rate storage is full.");
        }
        rateBase[rateCount] = base;
        rateTarget[rateCount] = target;
        rateValue[rateCount] = rate;
        rateSource[rateCount] = source;
        rateUpdated[rateCount] = updated;
        rateType[rateCount] = dataType;
        rateCount++;
    }

    /** Used by FileManager when loading saved living-cost records. */
    public void addLivingCostDirect(LivingCostProfile profile) {
        if (livingCostCount >= livingCosts.length) {
            throw new IllegalStateException("Living-cost storage is full.");
        }
        livingCosts[livingCostCount] = profile;
        livingCostCount++;
    }

    /** Finds the index of a stored rate pair, or -1 when unsupported. */
    public int findRateIndex(String fromCurrency, String toCurrency) {
        for (int i = 0; i < rateCount; i++) {
            if (rateBase[i].equals(fromCurrency) && rateTarget[i].equals(toCurrency)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Converts whole-cents amount using the stored rate for the pair.
     * Returns null-like sentinel via exception-free contract:
     * returns -1 when the pair is not supported.
     */
    public long convertCents(long amountCents, String fromCurrency, String toCurrency) {
        if (fromCurrency.equals(toCurrency)) {
            return amountCents;
        }
        int idx = findRateIndex(fromCurrency, toCurrency);
        if (idx < 0) {
            return -1;
        }
        double converted = amountCents * rateValue[idx];
        return Math.round(converted);
    }

    /** Metadata string for a rate pair, or a clear message when unsupported. */
    public String getRateMetadata(String fromCurrency, String toCurrency) {
        int idx = findRateIndex(fromCurrency, toCurrency);
        if (idx < 0) {
            return "No stored reference rate for " + fromCurrency + " to " + toCurrency + ".";
        }
        return "Rate 1 " + fromCurrency + " = " + rateValue[idx] + " " + toCurrency
                + " | source: " + rateSource[idx]
                + " | last updated: " + rateUpdated[idx]
                + " | type: " + rateType[idx]
                + " (reference-only, not a live rate)";
    }

    /** Returns the rate number for the pair, or -1 when unsupported. */
    public double getRateValue(String fromCurrency, String toCurrency) {
        int idx = findRateIndex(fromCurrency, toCurrency);
        if (idx < 0) {
            return -1;
        }
        return rateValue[idx];
    }

    /** Living-cost records for one area (case-insensitive match). */
    public LivingCostProfile[] getLivingCostsForArea(String area) {
        if (area == null || area.trim().isEmpty()) {
            return new LivingCostProfile[0];
        }
        String needle = area.trim().toLowerCase();
        int matches = 0;
        for (int i = 0; i < livingCostCount; i++) {
            if (livingCosts[i].getArea().toLowerCase().equals(needle)) {
                matches++;
            }
        }
        LivingCostProfile[] result = new LivingCostProfile[matches];
        int index = 0;
        for (int i = 0; i < livingCostCount; i++) {
            if (livingCosts[i].getArea().toLowerCase().equals(needle)) {
                result[index] = livingCosts[i];
                index++;
            }
        }
        return result;
    }

    /** Monthly total (cents) of all categories for an area; -1 when no data. */
    public long getAreaTotalCents(String area) {
        LivingCostProfile[] rows = getLivingCostsForArea(area);
        if (rows.length == 0) {
            return -1;
        }
        long total = 0;
        for (int i = 0; i < rows.length; i++) {
            total += rows[i].getEstimatedAmountInCents();
        }
        return total;
    }

    /** All distinct areas present in the stored living-cost data. */
    public String[] getAllAreas() {
        String[] temp = new String[livingCostCount];
        int distinct = 0;
        for (int i = 0; i < livingCostCount; i++) {
            String area = livingCosts[i].getArea();
            boolean seen = false;
            for (int j = 0; j < distinct; j++) {
                if (temp[j].equals(area)) {
                    seen = true;
                    break;
                }
            }
            if (!seen) {
                temp[distinct] = area;
                distinct++;
            }
        }
        String[] result = new String[distinct];
        for (int i = 0; i < distinct; i++) {
            result[i] = temp[i];
        }
        return result;
    }
}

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

    public LivingCostProfile[] getLivingCostsArray() {
        return livingCosts;
    }

    public int getLivingCostCount() {
        return livingCostCount;
    }

    /** Returns [base, target, rate, source, updated, type] per stored rate. */
    public String[][] getRatesRaw() {
        String[][] result = new String[rateCount][6];
        for (int i = 0; i < rateCount; i++) {
            result[i][0] = rateBase[i];
            result[i][1] = rateTarget[i];
            result[i][2] = String.valueOf(rateValue[i]);
            result[i][3] = rateSource[i];
            result[i][4] = rateUpdated[i];
            result[i][5] = rateType[i];
        }
        return result;
    }

    /** Adds or updates a living-cost row (matched by area+category). Returns error message or null. */
    public String upsertLivingCost(String university, String city, String area, String category,
                                   long amountCents, String currency, String source,
                                   String lastUpdated, String dataType) {
        if (area == null || area.trim().isEmpty() || category == null || category.trim().isEmpty()) {
            return "Area and category are required.";
        }
        if (amountCents <= 0) {
            return "Amount must be greater than zero.";
        }
        for (int i = 0; i < livingCostCount; i++) {
            if (livingCosts[i].getArea().equalsIgnoreCase(area.trim())
                    && livingCosts[i].getCategory().equalsIgnoreCase(category.trim())) {
                // edit existing row
                livingCosts[i] = new LivingCostProfile(university, city, area.trim(), category.trim(),
                        amountCents, currency, source, lastUpdated, dataType);
                return null;
            }
        }
        if (livingCostCount >= livingCosts.length) {
            return "Living-cost storage is full.";
        }
        addLivingCostDirect(new LivingCostProfile(university, city, area.trim(), category.trim(),
                amountCents, currency, source, lastUpdated, dataType));
        return null;
    }

    /** Deletes all living-cost rows for one area. Returns count removed. */
    public int deleteLivingCostArea(String area) {
        int removed = 0;
        for (int i = 0; i < livingCostCount; i++) {
            if (livingCosts[i].getArea().equalsIgnoreCase(area.trim())) {
                // shift left overwriting this row
                for (int j = i; j < livingCostCount - 1; j++) {
                    livingCosts[j] = livingCosts[j + 1];
                }
                livingCosts[livingCostCount - 1] = null;
                livingCostCount--;
                removed++;
                i--; // recheck this index after the shift
            }
        }
        return removed;
    }

    /** Adds or updates an exchange rate for a currency pair. Returns error message or null. */
    public String upsertRate(String base, String target, double rate, String source,
                             String updated, String dataType) {
        if (base == null || target == null || base.trim().isEmpty() || target.trim().isEmpty()) {
            return "Base and target currencies are required.";
        }
        if (rate <= 0) {
            return "Rate must be greater than zero.";
        }
        for (int i = 0; i < rateCount; i++) {
            if (rateBase[i].equalsIgnoreCase(base.trim()) && rateTarget[i].equalsIgnoreCase(target.trim())) {
                rateValue[i] = rate;
                rateSource[i] = source;
                rateUpdated[i] = updated;
                rateType[i] = dataType;
                return null;
            }
        }
        addRateDirect(base.trim(), target.trim(), rate, source, updated, dataType);
        return null;
    }

    /** Deletes a rate pair. Returns true when removed. */
    public boolean deleteRate(String base, String target) {
        for (int i = 0; i < rateCount; i++) {
            if (rateBase[i].equalsIgnoreCase(base.trim()) && rateTarget[i].equalsIgnoreCase(target.trim())) {
                for (int j = i; j < rateCount - 1; j++) {
                    rateBase[j] = rateBase[j + 1];
                    rateTarget[j] = rateTarget[j + 1];
                    rateValue[j] = rateValue[j + 1];
                    rateSource[j] = rateSource[j + 1];
                    rateUpdated[j] = rateUpdated[j + 1];
                    rateType[j] = rateType[j + 1];
                }
                rateCount--;
                return true;
            }
        }
        return false;
    }

    /** All stored rate pairs as display strings. */
    public String[] getRatePairs() {
        String[] result = new String[rateCount];
        for (int i = 0; i < rateCount; i++) {
            result[i] = rateBase[i] + " -> " + rateTarget[i] + " = " + rateValue[i]
                    + " (" + rateUpdated[i] + ")";
        }
        return result;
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

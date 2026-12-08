package pennypal.model;

/** A stored cost-of-living reference estimate for a university city/area. */
public class LivingCostProfile {

    public static final String TYPE_SAMPLE = "SAMPLE";
    public static final String TYPE_RESEARCHED = "RESEARCHED_REFERENCE";

    private String university;
    private String city;
    private String area;
    private String category;
    private long estimatedAmountInCents;
    private String currency;
    private String source;
    private String lastUpdated;
    private String dataType;

    public LivingCostProfile(String university, String city, String area, String category,
                             long estimatedAmountInCents, String currency,
                             String source, String lastUpdated, String dataType) {
        this.university = university;
        this.city = city;
        this.area = area;
        this.category = category;
        this.estimatedAmountInCents = estimatedAmountInCents;
        this.currency = currency;
        this.source = source;
        this.lastUpdated = lastUpdated;
        this.dataType = dataType;
    }

    public String getUniversity() {
        return university;
    }

    public String getCity() {
        return city;
    }

    public String getArea() {
        return area;
    }

    public String getCategory() {
        return category;
    }

    public long getEstimatedAmountInCents() {
        return estimatedAmountInCents;
    }

    public String getCurrency() {
        return currency;
    }

    public String getSource() {
        return source;
    }

    public String getLastUpdated() {
        return lastUpdated;
    }

    public String getDataType() {
        return dataType;
    }
}

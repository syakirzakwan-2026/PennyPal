package pennypal.model;

/** A shared household group created by a student. */
public class ExpenseGroup {

    private String groupId;
    private String groupName;
    private String createdByUserId;
    private String createdDate;

    public ExpenseGroup(String groupId, String groupName, String createdByUserId, String createdDate) {
        this.groupId = groupId;
        this.groupName = groupName;
        this.createdByUserId = createdByUserId;
        this.createdDate = createdDate;
    }

    public String getGroupId() {
        return groupId;
    }

    public String getGroupName() {
        return groupName;
    }

    public String getCreatedByUserId() {
        return createdByUserId;
    }

    public String getCreatedDate() {
        return createdDate;
    }

    public void setGroupName(String groupName) {
        this.groupName = groupName;
    }
}

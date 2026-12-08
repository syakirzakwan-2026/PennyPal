package pennypal.model;

/** A shared household group created by a student. */
public class ExpenseGroup {

    private String groupId;
    private String groupName;
    private String createdByUserId;
    private String createdDate;
    private String joinCode;
    private String joinPassword;

    public ExpenseGroup(String groupId, String groupName, String createdByUserId, String createdDate) {
        this(groupId, groupName, createdByUserId, createdDate, "", "");
    }

    public ExpenseGroup(String groupId, String groupName, String createdByUserId, String createdDate,
                        String joinCode, String joinPassword) {
        this.groupId = groupId;
        this.groupName = groupName;
        this.createdByUserId = createdByUserId;
        this.createdDate = createdDate;
        this.joinCode = joinCode;
        this.joinPassword = joinPassword;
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

    public String getJoinCode() {
        return joinCode;
    }

    public String getJoinPassword() {
        return joinPassword;
    }

    public void setJoinPassword(String joinPassword) {
        this.joinPassword = joinPassword;
    }
}

package pennypal.service;

import pennypal.model.ExpenseGroup;
import pennypal.model.Student;
import pennypal.model.User;
import pennypal.service.DateUtil;

/**
 * Manages groups and memberships. Memberships are kept in a separate
 * parallel-entry array of groupId|userId pairs, as suggested by the
 * architecture document (avoids collections inside the model).
 */
public class GroupManager {

    private ExpenseGroup[] groups = new ExpenseGroup[100];
    private int groupCount = 0;

    // Membership entries stored as plain arrays (groupIds[i] joined with memberIds[i]).
    private String[] memberGroupIds = new String[500];
    private String[] memberUserIds = new String[500];
    private String[] memberJoinedDates = new String[500];
    private int membershipCount = 0;

    private int nextGroupNumber = 1;

    private UserManager userManager;

    public GroupManager(UserManager userManager) {
        this.userManager = userManager;
    }

    public ExpenseGroup[] getGroupsArray() {
        return groups;
    }

    public int getGroupCount() {
        return groupCount;
    }

    public String[] getMemberGroupIds() {
        return memberGroupIds;
    }

    public String[] getMemberUserIds() {
        return memberUserIds;
    }

    public String[] getMemberJoinedDates() {
        return memberJoinedDates;
    }

    public int getMembershipCount() {
        return membershipCount;
    }

    public int getNextGroupNumber() {
        return nextGroupNumber;
    }

    public void setNextGroupNumber(int number) {
        this.nextGroupNumber = number;
    }

    /** Used by FileManager when loading saved groups. */
    public void addGroupDirect(ExpenseGroup group) {
        if (groupCount >= groups.length) {
            throw new IllegalStateException("Group storage is full.");
        }
        groups[groupCount] = group;
        groupCount++;
    }

    /** Used by FileManager when loading saved memberships. */
    public void addMembershipDirect(String groupId, String userId, String joinedDate) {
        if (membershipCount >= memberGroupIds.length) {
            throw new IllegalStateException("Membership storage is full.");
        }
        memberGroupIds[membershipCount] = groupId;
        memberUserIds[membershipCount] = userId;
        memberJoinedDates[membershipCount] = joinedDate;
        membershipCount++;
    }

    public String generateGroupId() {
        String id = String.format("G%03d", nextGroupNumber);
        nextGroupNumber++;
        return id;
    }

    /** Generates a random 6-character join code (uppercase letters + digits, no ambiguous 0/O/1/I). */
    public String generateJoinCode() {
        String alphabet = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
        StringBuilder sb = new StringBuilder();
        java.util.Random random = new java.util.Random();
        for (int i = 0; i < 6; i++) {
            sb.append(alphabet.charAt(random.nextInt(alphabet.length())));
        }
        return sb.toString();
    }

    public boolean createGroup(String groupName, String creatorUserId, String createdDate) {
        return createGroup(groupName, creatorUserId, createdDate, "");
    }

    /** Creates a group with an auto-generated join code and optional join password. */
    public boolean createGroup(String groupName, String creatorUserId, String createdDate, String joinPassword) {
        if (groupName == null || groupName.trim().isEmpty()) {
            return false;
        }
        if (groupName.contains("|")) {
            return false; // delimiter not allowed in user-entered fields
        }
        if (userManager.findUserById(creatorUserId) == null) {
            return false;
        }
        ExpenseGroup group = new ExpenseGroup(generateGroupId(), groupName.trim(), creatorUserId,
                createdDate, generateJoinCode(), joinPassword == null ? "" : joinPassword.trim());
        addGroupDirect(group);
        // creator automatically becomes the first member
        addMembershipDirect(group.getGroupId(), creatorUserId, createdDate);
        return true;
    }

    /**
     * Join flow: finds the group by join code, validates the optional
     * password, and adds the user as a member. Returns an error message,
     * or null on success.
     */
    public String joinGroupByCode(String joinCode, String joinPassword, String userId) {
        if (joinCode == null || joinCode.trim().isEmpty()) {
            return "Enter the group join code.";
        }
        if (userManager.findUserById(userId) == null) {
            return "Unknown user.";
        }
        ExpenseGroup target = findGroupByJoinCode(joinCode);
        if (target == null) {
            return "No group found with that join code.";
        }
        String required = target.getJoinPassword();
        if (required != null && !required.isEmpty()) {
            if (joinPassword == null || !joinPassword.equals(required)) {
                return "Wrong group password.";
            }
        }
        if (isMember(target.getGroupId(), userId)) {
            return "You are already a member of " + target.getGroupName() + ".";
        }
        addMembershipDirect(target.getGroupId(), userId, DateUtil.today());
        return null;
    }

    public ExpenseGroup findGroupByJoinCode(String joinCode) {
        if (joinCode == null) {
            return null;
        }
        for (int i = 0; i < groupCount; i++) {
            if (groups[i].getJoinCode() != null
                    && groups[i].getJoinCode().equalsIgnoreCase(joinCode.trim())) {
                return groups[i];
            }
        }
        return null;
    }

    public boolean addMember(String groupId, String userId) {
        if (findGroupById(groupId) == null) {
            return false;
        }
        if (userManager.findUserById(userId) == null) {
            return false; // only registered users can be added
        }
        if (isMember(groupId, userId)) {
            return false; // duplicate membership rejected
        }
        addMembershipDirect(groupId, userId, "");
        return true;
    }

    public boolean isMember(String groupId, String userId) {
        for (int i = 0; i < membershipCount; i++) {
            if (memberGroupIds[i].equals(groupId) && memberUserIds[i].equals(userId)) {
                return true;
            }
        }
        return false;
    }

    /** Returns the user IDs of all members of a group, in a result array. */
    public String[] getMemberIds(String groupId) {
        // first count matches
        int matches = 0;
        for (int i = 0; i < membershipCount; i++) {
            if (memberGroupIds[i].equals(groupId)) {
                matches++;
            }
        }
        String[] result = new String[matches];
        int index = 0;
        for (int i = 0; i < membershipCount; i++) {
            if (memberGroupIds[i].equals(groupId)) {
                result[index] = memberUserIds[i];
                index++;
            }
        }
        return result;
    }

    /** Deletes a group and all its memberships. Returns false when the ID is unknown. */
    public boolean deleteGroup(String groupId) {
        int idx = -1;
        for (int i = 0; i < groupCount; i++) {
            if (groups[i].getGroupId().equals(groupId)) {
                idx = i;
                break;
            }
        }
        if (idx < 0) {
            return false;
        }
        for (int j = idx; j < groupCount - 1; j++) {
            groups[j] = groups[j + 1];
        }
        groups[groupCount - 1] = null;
        groupCount--;
        // remove all membership entries of this group (left shift)
        int write = 0;
        for (int read = 0; read < membershipCount; read++) {
            if (memberGroupIds[read].equals(groupId)) {
                continue;
            }
            memberGroupIds[write] = memberGroupIds[read];
            memberUserIds[write] = memberUserIds[read];
            memberJoinedDates[write] = memberJoinedDates[read];
            write++;
        }
        membershipCount = write;
        return true;
    }

    public ExpenseGroup findGroupById(String groupId) {
        for (int i = 0; i < groupCount; i++) {
            if (groups[i].getGroupId().equals(groupId)) {
                return groups[i];
            }
        }
        return null;
    }

    /** Returns all groups the given user belongs to. */
    public ExpenseGroup[] getGroupsForUser(String userId) {
        // count how many groups the user is a member of
        int matches = 0;
        for (int i = 0; i < membershipCount; i++) {
            if (memberUserIds[i].equals(userId) && findGroupById(memberGroupIds[i]) != null) {
                matches++;
            }
        }
        ExpenseGroup[] result = new ExpenseGroup[matches];
        int index = 0;
        for (int i = 0; i < membershipCount; i++) {
            if (memberUserIds[i].equals(userId)) {
                ExpenseGroup g = findGroupById(memberGroupIds[i]);
                if (g != null) {
                    result[index] = g;
                    index++;
                }
            }
        }
        return result;
    }

    /** Lists registered students who are not yet members of the group (for the add-member dropdown). */
    public User[] getNonMembers(String groupId) {
        User[] all = userManager.getUsersArray();
        int total = userManager.getUserCount();
        // count eligible students first
        int matches = 0;
        for (int i = 0; i < total; i++) {
            if (all[i] instanceof Student && !isMember(groupId, all[i].getUserId())) {
                matches++;
            }
        }
        User[] result = new User[matches];
        int index = 0;
        for (int i = 0; i < total; i++) {
            if (all[i] instanceof Student && !isMember(groupId, all[i].getUserId())) {
                result[index] = all[i];
                index++;
            }
        }
        return result;
    }
}

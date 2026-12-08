package pennypal.service;

import pennypal.model.ExpenseGroup;
import pennypal.model.Student;
import pennypal.model.User;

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

    public boolean createGroup(String groupName, String creatorUserId, String createdDate) {
        if (groupName == null || groupName.trim().isEmpty()) {
            return false;
        }
        if (groupName.contains("|")) {
            return false; // delimiter not allowed in user-entered fields
        }
        if (userManager.findUserById(creatorUserId) == null) {
            return false;
        }
        ExpenseGroup group = new ExpenseGroup(generateGroupId(), groupName.trim(), creatorUserId, createdDate);
        addGroupDirect(group);
        // creator automatically becomes the first member
        addMembershipDirect(group.getGroupId(), creatorUserId, createdDate);
        return true;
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

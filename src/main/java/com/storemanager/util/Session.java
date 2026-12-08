package com.storemanager.util;

import com.storemanager.model.Employee;

public final class Session {

    private static Employee currentEmployee;
    private static Runnable onProfileUpdated;

    private Session() {
    }

    public static Employee getCurrentEmployee() {
        return currentEmployee;
    }

    public static void setCurrentEmployee(Employee employee) {
        currentEmployee = employee;
        if (onProfileUpdated != null) {
            onProfileUpdated.run();
        }
    }

    public static void setOnProfileUpdated(Runnable listener) {
        onProfileUpdated = listener;
    }

    public static void clear() {
        currentEmployee = null;
        onProfileUpdated = null;
    }

    public static boolean isLoggedIn() {
        return currentEmployee != null;
    }

    public static boolean isAdmin() {
        return currentEmployee != null && currentEmployee.isAdmin();
    }
}

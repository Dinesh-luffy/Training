package com.timetable.dto;

import java.util.ArrayList;
import java.util.List;

public class ConflictCheckResult {

    private boolean valid;
    private List<String> conflicts = new ArrayList<>();
    private List<String> warnings = new ArrayList<>();

    public ConflictCheckResult() {
    }

    public ConflictCheckResult(boolean valid, List<String> conflicts, List<String> warnings) {
        this.valid = valid;
        this.conflicts = conflicts;
        this.warnings = warnings;
    }

    public boolean isValid() {
        return valid;
    }

    public void setValid(boolean valid) {
        this.valid = valid;
    }

    public List<String> getConflicts() {
        return conflicts;
    }

    public void setConflicts(List<String> conflicts) {
        this.conflicts = conflicts;
    }

    public List<String> getWarnings() {
        return warnings;
    }

    public void setWarnings(List<String> warnings) {
        this.warnings = warnings;
    }
}

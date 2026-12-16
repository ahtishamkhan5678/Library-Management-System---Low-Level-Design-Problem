package com.airtribe.library.service;

import com.airtribe.library.model.BookCopy;
import com.airtribe.library.model.Branch;
import com.airtribe.library.model.CopyStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashMap;
import java.util.Map;

public class BranchService {

    private static final Logger log = LoggerFactory.getLogger(BranchService.class);

    private final Map<String, Branch> branches = new LinkedHashMap<>();
    private final Inventory inventory;

    public BranchService(Inventory inventory) {
        this.inventory = inventory;
    }

    public Branch addBranch(String id, String name) {
        Branch branch = new Branch(id, name);
        if (branches.putIfAbsent(branch.getId(), branch) != null) {
            throw Refusal.because(log, "Branch " + id + " already exists");
        }
        log.info("Branch added: {}", branch);
        return branch;
    }

    /** Moves a copy to another branch. Only an available copy can move. */
    public void transfer(String copyId, String toBranchId) {
        BookCopy copy = inventory.getCopy(copyId);
        Branch from = copy.getBranch();
        Branch to = getBranch(toBranchId);
        if (from == to) {
            throw Refusal.because(log, "Copy " + copyId + " is already at " + to.getName());
        }
        if (copy.getStatus() != CopyStatus.AVAILABLE) {
            throw Refusal.because(log, "Copy " + copyId + " cannot be moved, it is " + copy.getStatus());
        }
        copy.moveTo(to);
        log.info("Copy {} moved from {} to {}", copyId, from.getName(), to.getName());
    }

    public Branch getBranch(String id) {
        Branch branch = branches.get(id);
        if (branch == null) {
            throw Refusal.notFound(log, "branch", id);
        }
        return branch;
    }
}
